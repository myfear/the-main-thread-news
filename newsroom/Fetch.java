import java.io.IOException;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.util.Timeout;

/** Public HTTPS only. Validate addresses at the point where the client opens its socket. */
final class Fetch {
    static final String USER_AGENT = "MainThreadNews/1.0 (RSS reader; +https://github.com/myfear/the-main-thread-news)";
    record Resource(int limit, String accept) {}
    static final Resource FEED = new Resource(12_000_000,
            "application/rss+xml, application/atom+xml, application/xml;q=0.9, text/xml;q=0.8, */*;q=0.1");
    static final Resource DISCOVERY = new Resource(12_000_000, "application/json");
    static final Resource ARTICLE = new Resource(3_000_000, "text/html, application/xhtml+xml");
    private static final Set<Integer> REDIRECTS = Set.of(301, 302, 303, 307, 308);
    private static final Pattern BLOCKED = Pattern.compile(
            "(^|\\.)(localhost|local|internal|home\\.arpa|onion|reddit\\.com|redd\\.it)$");
    private static final Pattern NUMERIC = Pattern.compile("(?:0x[0-9a-f]+|[0-9]+)(?:\\.(?:0x[0-9a-f]+|[0-9]+))*");

    record Page(URI url, String type, String body) {}

    static final class ChallengePage extends IOException {
        final boolean direct;

        ChallengePage(URI url, int redirects) {
            super("HTTP 403 on " + url.getHost() + " after " + redirects + " redirects (challenge page)");
            direct = redirects == 0;
        }
    }

    @FunctionalInterface
    interface Downloader {
        Page get(String url, Resource resource) throws IOException;
    }

    @FunctionalInterface
    interface Request {
        ClassicHttpResponse open(HttpGet request) throws IOException;
    }

    private record Network(byte[] bytes, int bits) {
        static Network parse(String cidr) {
            var fields = cidr.split("/");
            return new Network(InetAddress.ofLiteral(fields[0]).getAddress(), Integer.parseInt(fields[1]));
        }

        boolean contains(byte[] address) {
            int whole = bits / 8;
            int extra = bits % 8;
            return bytes.length == address.length && Arrays.equals(bytes, 0, whole, address, 0, whole)
                    && (extra == 0 || ((bytes[whole] ^ address[whole]) & (0xff << (8 - extra))) == 0);
        }
    }

    // Exclude the special-use ranges even where InetAddress considers them routable.
    private static final Network[] NON_PUBLIC = Arrays.stream(("""
            0.0.0.0/8 10.0.0.0/8 100.64.0.0/10 127.0.0.0/8 169.254.0.0/16 172.16.0.0/12
            192.0.0.0/24 192.0.2.0/24 192.31.196.0/24 192.52.193.0/24 192.88.99.0/24
            192.168.0.0/16 192.175.48.0/24 198.18.0.0/15 198.51.100.0/24 203.0.113.0/24 224.0.0.0/3
            2001::/23 2001:db8::/32 2002::/16 2620:4f:8000::/48 3fff::/20
            """).strip().split("\\s+")).map(Network::parse).toArray(Network[]::new);

    static boolean publicAddress(InetAddress address) {
        byte[] bytes = address.getAddress();
        if (address instanceof Inet6Address && (bytes[0] & 0xe0) != 0x20) return false;
        return Arrays.stream(NON_PUBLIC).noneMatch(network -> network.contains(bytes));
    }

    static URI publicUrl(String raw) {
        return publicUrl(raw, null);
    }

    static URI publicUrl(String raw, URI base) {
        if (raw == null || raw.isBlank() || raw.length() > 2048) throw new IllegalArgumentException("Invalid URL");
        URI url = URI.create(raw.strip());
        if (base != null) url = base.resolve(url);
        if (!"https".equalsIgnoreCase(url.getScheme()) || url.getHost() == null || url.getRawUserInfo() != null
                || (url.getPort() != -1 && url.getPort() != 443)) {
            throw new IllegalArgumentException("Expected public HTTPS without credentials or custom port");
        }
        String host = url.getHost().toLowerCase(Locale.ROOT).replaceFirst("\\.$", "");
        if (host.startsWith("[") || NUMERIC.matcher(host).matches()) {
            InetAddress ip = InetAddress.ofLiteral(host);
            // Reject mapped IPv6 and ambiguous short, octal and hexadecimal IPv4 spellings.
            if (!publicAddress(ip) || (!(ip instanceof Inet6Address) && !host.equals(ip.getHostAddress()))) {
                throw new IllegalArgumentException("Expected a public HTTPS address");
            }
        } else if (!host.contains(".") || BLOCKED.matcher(host).find()) {
            throw new IllegalArgumentException("Expected a public HTTPS host");
        }
        String path = url.getRawPath().isEmpty() ? "/" : url.getRawPath();
        String query = url.getRawQuery() == null ? "" : "?" + url.getRawQuery();
        URI cleaned = URI.create("https://" + host + path + query);
        String ascii = cleaned.toASCIIString();
        if (ascii.length() > 2048) throw new IllegalArgumentException("URL too long");
        return URI.create(ascii);
    }

    static InetAddress[] checked(InetAddress[] answers) throws UnknownHostException {
        if (answers.length == 0 || !Arrays.stream(answers).allMatch(Fetch::publicAddress)) {
            throw new UnknownHostException("Host resolves to a non-public address");
        }
        return answers;
    }

    private static final DnsResolver DNS = new DnsResolver() {
        public InetAddress[] resolve(String host) throws UnknownHostException {
            return checked(InetAddress.getAllByName(host));
        }

        public String resolveCanonicalHostname(String host) {
            return host;
        }
    };

    static CloseableHttpClient client(DnsResolver resolver) {
        var timeout = Timeout.ofSeconds(15);
        var config = ConnectionConfig.custom().setConnectTimeout(timeout).setSocketTimeout(timeout).build();
        var pool = PoolingHttpClientConnectionManagerBuilder.create()
                .setDefaultConnectionConfig(config).setDnsResolver(resolver).build();
        return HttpClients.custom().setConnectionManager(pool)
                .disableRedirectHandling().disableAutomaticRetries().disableCookieManagement().disableContentCompression()
                .setUserAgent(USER_AGENT).build();
    }

    static Page download(String raw, Resource resource) throws IOException {
        return download(raw, resource, true);
    }

    static Page download(String raw, Resource resource, boolean redirects) throws IOException {
        try (var client = client(DNS)) {
            return download(raw, resource, request -> client.executeOpen(null, request, null), redirects);
        }
    }

    static Page download(String raw, Resource resource, Request request) throws IOException {
        return download(raw, resource, request, true);
    }

    static Page download(String raw, Resource resource, Request request, boolean redirects) throws IOException {
        URI url = publicUrl(raw);
        int limit = resource.limit();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        // Keep one wall-clock budget across redirects and slow, incremental responses.
        try (var timer = Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().factory())) {
            for (int hop = 0; hop <= 4; hop++) {
                var get = new HttpGet(url);
                get.setHeader("Accept", resource.accept());
                get.setHeader("Accept-Encoding", "identity");
                get.setHeader("Connection", "close");
                long left = deadline - System.nanoTime();
                if (left <= 0) throw new IOException("Download timed out");
                var alarm = timer.schedule(get::cancel, left, TimeUnit.NANOSECONDS);
                try (var response = request.open(get)) {
                    try {
                        if (REDIRECTS.contains(response.getCode())) {
                            if (!redirects) throw new IOException("Unexpected redirect");
                            var location = response.getFirstHeader("Location");
                            if (location == null) throw new IOException("Missing redirect location");
                            url = publicUrl(location.getValue(), url);
                            continue;
                        }
                        if (response.getCode() == 403) {
                            // Never log a challenge page, redirect URL, or raw response headers.
                            var mitigation = response.getFirstHeader("cf-mitigated");
                            if (mitigation != null && "challenge".equalsIgnoreCase(mitigation.getValue())) {
                                throw new ChallengePage(url, hop);
                            }
                            throw new IOException("HTTP 403 on " + url.getHost() + " after " + hop + " redirects");
                        }
                        if (response.getCode() != 200) throw new IOException("HTTP " + response.getCode());
                        var entity = response.getEntity();
                        if (entity == null) throw new IOException("Empty response");
                        if (entity.getContentEncoding() != null && !"identity".equalsIgnoreCase(entity.getContentEncoding())) {
                            throw new IOException("Unsupported content encoding");
                        }
                        if (entity.getContentLength() > limit) throw new IOException("Response too large");
                        byte[] bytes = entity.getContent().readNBytes(limit + 1);
                        if (bytes.length > limit) throw new IOException("Response too large");
                        String type = entity.getContentType() == null ? "" : entity.getContentType().split(";", 2)[0];
                        return new Page(url, type.strip().toLowerCase(Locale.ROOT), new String(bytes, StandardCharsets.UTF_8));
                    } finally {
                        // Closing an unconsumed entity normally drains its entire body, defeating the limit.
                        get.cancel();
                    }
                } finally {
                    alarm.cancel(false);
                }
            }
        }
        throw new IOException("Too many redirects");
    }
}
