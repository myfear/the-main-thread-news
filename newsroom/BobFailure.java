import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.JsonNode;

/** Only fixed labels and numeric process/HTTP status codes may cross the Bob process boundary. */
final class BobFailure extends IllegalArgumentException {
    private static final Pattern HTTP = Pattern.compile(
            "(?i)\\b(?:http(?:/\\d(?:\\.\\d)?)?|status(?:[ _-]?code)?)\\b[\"' :=\\t]{0,8}([45]\\d\\d)\\b");

    // Permanent failures win even if the same diagnostic mentions a transient symptom.
    private enum Reason {
        AUTH(false, "authentication", "unauthorized|authentication[ _-](?:failed|required|error|timed out)"
                + "|(?:invalid|expired|revoked)(?: or expired)?[ _-]api[ _-]?key|session expired|api key is required"),
        ACCESS(false, "access denied", "forbidden|permission denied|team[ _-]?id"),
        QUOTA(false, "quota or balance", "insufficient|quota|out of bobcoins|payment required"
                + "|budget (?:allowance|(?:has been )?exceeded)"),
        LIMIT(false, "cost or turn limit", "max[ _-](?:cost|turns)|cost limit|turn limit|maximum of \\d+ turns"),
        CONFIG(false, "configuration", "unknown option|missing required|invalid argument|request too large"),
        RATE(true, "rate limited", "rate[ _-]?limit|too many requests"),
        SERVER(true, "service unavailable", "service unavailable|bad gateway|internal server error|model overloaded"
                + "|backend service is experiencing issues"),
        TIMEOUT(true, "request timeout", "timeout|timed out|etimedout|und_err_(?:connect|headers|body)_timeout"),
        NETWORK(true, "network interruption", "econnreset|eai_again|socket hang up|connection reset|und_err_socket"
                + "|unable to connect to bob's backend service");

        final boolean retryable;
        final String label;
        final Pattern pattern;

        Reason(boolean retryable, String label, String pattern) {
            this.retryable = retryable;
            this.label = label;
            this.pattern = Pattern.compile("(?i)(?<![a-z0-9])(?:" + pattern + ")(?![a-z0-9])");
        }
    }

    final boolean retryable;

    BobFailure(String message) {
        this(message, false);
    }

    private BobFailure(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    // Never use the draft, echoed prompt, request IDs, response headers or stats as retry signals.
    private static String fields(JsonNode node) {
        return String.join("\n", node.path("type").asText(""), node.path("message").asText(""),
                node.path("error").asText(""), "status " + node.path("code").asText(""),
                "status " + node.path("status").asText(""), "status " + node.path("statusCode").asText(""),
                "status " + node.path("status_code").asText(""));
    }

    static BobFailure classify(int exit, JsonNode result, boolean empty, String error) {
        boolean failed = result != null && ("error".equals(result.path("type").asText())
                || "error".equals(result.path("status").asText()) || "failed".equals(result.path("status").asText())
                || result.hasNonNull("error"));
        String shape = empty ? "empty" : result == null ? "invalid JSON" : failed ? "error" : "unexpected result";
        String context = "exit " + exit + ", stdout " + shape + ", stderr " + (error.isBlank() ? "empty" : "present");
        if (!failed && (!empty || exit == 0)) {
            return new BobFailure(context);
        }
        if (failed && ("success".equals(result.path("status").asText()) || result.hasNonNull("last_message"))) {
            return new BobFailure(context + ", conflicting result");
        }
        if (failed && result.has("stats")) {
            var stats = result.path("stats");
            if (stats.path("session_costs").asDouble(Double.NaN) != 0 || stats.path("tool_calls").asDouble(Double.NaN) != 0) {
                return new BobFailure(context + ", cannot verify zero cost and tool calls");
            }
        }
        String diagnostic = failed ? fields(result) + "\n" + fields(result.path("error")) + "\n" + error : error;
        var matches = HTTP.matcher(diagnostic);
        int status = 0;
        while (matches.find()) {
            int code = Integer.parseInt(matches.group(1));
            if (status != 0 && code != status) {
                return new BobFailure(context + ", conflicting HTTP statuses");
            }
            status = code;
        }
        if (status != 0) {
            context += ", HTTP " + status;
        }
        for (var reason : Reason.values()) {
            if ((!reason.retryable || status == 0) && reason.pattern.matcher(diagnostic).find()) {
                return new BobFailure(context + ", " + reason.label, reason.retryable);
            }
        }
        Reason reason = switch (status) {
            case 401 -> Reason.AUTH;
            case 402 -> Reason.QUOTA;
            case 403 -> Reason.ACCESS;
            case 408, 504 -> Reason.TIMEOUT;
            case 429 -> Reason.RATE;
            case 500, 502, 503 -> Reason.SERVER;
            default -> null;
        };
        return reason == null ? new BobFailure(context + ", unclassified")
                : new BobFailure(context + ", " + reason.label, reason.retryable);
    }
}
