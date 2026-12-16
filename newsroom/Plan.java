//JAVA 25

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

/** Resolve the clock once, before fetching any feeds or installing an editor. */
public record Plan(String id, Instant until) {
    private static final Map<String, ZoneId> ZONES = Map.of(
            "berlin", ZoneId.of("Europe/Berlin"), "pacific", ZoneId.of("America/Los_Angeles"));

    static Plan slot(String id) {
        if (!id.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}-(berlin|pacific)")) {
            throw new IllegalArgumentException("Expected YYYY-MM-DD-berlin or YYYY-MM-DD-pacific");
        }
        LocalDate date = LocalDate.parse(id.substring(0, 10));
        String region = id.substring(11);
        return new Plan(id, date.atTime(7, region.equals("berlin") ? 13 : 17).atZone(ZONES.get(region)).toInstant());
    }

    static Plan latest(Instant now) {
        Plan latest = null;
        for (var entry : ZONES.entrySet()) {
            var day = now.atZone(entry.getValue()).toLocalDate();
            Plan plan = slot(day + "-" + entry.getKey());
            if (plan.until.isAfter(now)) {
                plan = slot(day.minusDays(1) + "-" + entry.getKey());
            }
            if (latest == null || plan.until.isAfter(latest.until)) {
                latest = plan;
            }
        }
        return latest;
    }

    static Plan resolve(String requested, Instant now) {
        Plan plan = requested.isEmpty() ? latest(now) : slot(requested);
        if (plan.until.isAfter(now)) {
            throw new IllegalArgumentException("Future edition");
        }
        return plan;
    }

    Plan previous() {
        return latest(until.minusNanos(1));
    }

    static void report(String variable, String text) throws IOException {
        String file = System.getenv(variable);
        if (file != null && !file.isBlank()) {
            Files.writeString(Path.of(file), text + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
    }

    static void output(String key, Object value) throws IOException {
        report("GITHUB_OUTPUT", key + "=" + value);
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            throw new IllegalArgumentException("Usage: jbang newsroom/Plan.java [YYYY-MM-DD-berlin|YYYY-MM-DD-pacific]");
        }
        Plan plan = resolve(args.length == 0 ? "" : args[0], Instant.now());
        boolean collect = !Files.exists(Path.of("editions", plan.id));
        output("edition", plan.id);
        output("collect", collect);
        String status = plan.id + (collect ? " closes at " + plan.until : " already generated");
        report("GITHUB_STEP_SUMMARY", status);
        System.out.println(status);
    }
}
