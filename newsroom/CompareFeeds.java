//JAVA 25
//SOURCES Newsroom.java

import java.io.IOException;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.hc.client5.http.impl.InMemoryDnsResolver;

/** Manual, first-response comparison. Never use a second client as a retry during collection. */
public class CompareFeeds {
    private static final String CONTROL = "www.jvm-weekly.com";

    static final class Sample {
        int status;
        String media = "-";
        boolean challenge;
        String result = "no response";

        void headers(int code, String type, String mitigation) {
            status = code;
            String mime = type.split(";", 2)[0].strip().toLowerCase(Locale.ROOT);
            if (mime.matches("[a-z0-9.+-]{1,32}/[a-z0-9.+-]{1,60}")) media = mime;
            challenge = "challenge".equalsIgnoreCase(mitigation);
            result = challenge ? "challenge page" : code / 100 == 3 ? "redirect" : "HTTP error";
        }

        String javaGet(URI url, InetAddress address) throws IOException {
            var resolver = new InMemoryDnsResolver();
            resolver.add(url.getHost(), address);
            try (var client = Fetch.client(resolver)) {
                return Fetch.download(url.toString(), Fetch.FEED, request -> {
                    if (status != 0) throw new IOException("First response only");
                    var response = client.executeOpen(null, request, null);
                    var type = response.getFirstHeader("Content-Type");
                    var mitigation = response.getFirstHeader("cf-mitigated");
                    headers(response.getCode(), type == null ? "" : type.getValue(),
                            mitigation == null ? "" : mitigation.getValue());
                    return response;
                }).body();
            } catch (IOException e) {
                if (status == 0 || status == 200) throw e;
                return null;
            }
        }

        String curlGet(URI url, InetAddress address) throws IOException, InterruptedException {
            String ip = address.getHostAddress();
            if (address instanceof Inet6Address) ip = "[" + ip + "]";
            var output = Files.createTempFile("feed-comparison-", ".body");
            try {
                var command = new ProcessBuilder("curl", "--disable", "--silent", "--globoff", "--noproxy", "*",
                        "--proto", "=https", "--http1.1", "--max-time", "15", "--max-filesize",
                        Integer.toString(Fetch.FEED.limit()), "--resolve", url.getHost() + ":443:" + ip,
                        "--user-agent", Fetch.USER_AGENT, "--header", "Accept: " + Fetch.FEED.accept(),
                        "--header", "Accept-Encoding: identity", "--header", "Connection: close",
                        "--output", output.toString(), "--write-out",
                        "%{response_code}\n%{content_type}\n%header{cf-mitigated}\n%header{content-encoding}\n",
                        url.toString());
                command.environment().clear();
                var process = command.redirectError(ProcessBuilder.Redirect.DISCARD).start();
                try (var stream = process.getInputStream()) {
                    byte[] metadata = stream.readNBytes(4097);
                    if (metadata.length > 4096 || process.waitFor() != 0) throw new IOException("curl request failed");
                    var fields = new String(metadata, StandardCharsets.UTF_8).split("\n", -1);
                    if (fields.length != 5 || !fields[0].matches("[1-5][0-9]{2}")) throw new IOException("curl metadata");
                    headers(Integer.parseInt(fields[0]), fields[1], fields[2]);
                    if (status != 200) return null;
                    if ((!fields[3].isEmpty() && !"identity".equalsIgnoreCase(fields[3]))
                            || Files.size(output) > Fetch.FEED.limit()) throw new IOException("Invalid body");
                    return Files.readString(output);
                } finally {
                    if (process.isAlive()) process.destroyForcibly();
                }
            } finally {
                Files.deleteIfExists(output);
            }
        }

        void parse(String body, ObjectNode source, Instant until) {
            if (challenge || status != 200) return;
            try {
                int count = Feeds.parseFeed(body, source, Instant.MIN, until).items().size();
                result = count == 0 ? "no usable entries" : count + " eligible";
            } catch (IOException | RuntimeException e) {
                result = "invalid feed";
            }
        }
    }

    private static void report(String row) throws IOException {
        System.out.println(row);
        Plan.report("GITHUB_STEP_SUMMARY", row);
    }

    public static void main(String[] args) throws Exception {
        var sources = Feeds.sources().stream().filter(s -> s.path("kind").asText().equals("substack"))
                .filter(s -> {
                    String host = Fetch.publicUrl(s.get("url").asText()).getHost();
                    return host.equals(CONTROL) || host.endsWith(".substack.com");
                }).toList();
        if (sources.size() < 2 || sources.stream().noneMatch(s -> s.get("url").asText().equals("https://" + CONTROL + "/feed"))) {
            throw new IllegalStateException("Expected JVM Weekly and at least one native Substack feed");
        }
        report("| Feed host | Client | HTTP | Media type | Result | Request ms |");
        report("| --- | --- | --- | --- | --- | ---: |");
        Instant until = Instant.now();
        boolean complete = true;
        int pair = 0;
        for (var source : sources) {
            URI url = Fetch.publicUrl(source.get("url").asText());
            InetAddress address;
            try {
                address = Fetch.checked(InetAddress.getAllByName(url.getHost()))[0];
            } catch (IOException e) {
                report("| " + url.getHost() + " | both | - | - | DNS failure | - |");
                complete = false;
                continue;
            }
            // Alternate the first client so the same one does not always make the second request.
            var order = pair++ % 2 == 0 ? List.of("Java", "curl") : List.of("curl", "Java");
            for (String client : order) {
                var sample = new Sample();
                long start = System.nanoTime();
                String body = null;
                try {
                    body = client.equals("Java") ? sample.javaGet(url, address) : sample.curlGet(url, address);
                } catch (IOException e) {
                    sample.result = "request failed";
                    complete = false;
                }
                long ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
                if (body != null) sample.parse(body, source, until);
                report("| %s | %s | %d | %s | %s | %d |".formatted(url.getHost(), client,
                        sample.status, sample.media, sample.result, ms));
            }
        }
        if (!complete) throw new IOException("Incomplete client comparison");
    }
}
