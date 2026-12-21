import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.PathIterator;
import java.io.IOException;
import java.nio.file.Path;
import java.text.AttributedString;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.fasterxml.jackson.databind.node.ObjectNode;

/** Lay out local type as SVG paths for Roq OG Card, independent of the build host's fonts. */
final class ArticleCards {
    private static final FontRenderContext CONTEXT = new FontRenderContext(null, true, true);
    private static final int MARGIN = 64;
    private static final int MEASURE = 1200 - 2 * MARGIN;
    private final Font newsreader;
    private final Font franklin;
    private final String masthead;
    private final String news;

    ArticleCards() throws IOException, FontFormatException {
        newsreader = font("newsreader-normal");
        franklin = font("libre-franklin").deriveFont(28f);
        var name = new TextLayout("The Main Thread", newsreader.deriveFont(59f), CONTEXT);
        masthead = path(name, 146, 99);
        news = path(new TextLayout("News", font("newsreader-italic").deriveFont(59f), CONTEXT),
                160 + name.getAdvance(), 99);
    }

    private static Font font(String name) throws IOException, FontFormatException {
        return Font.createFont(Font.TRUETYPE_FONT, Path.of("newsroom/fonts", name + ".ttf").toFile());
    }

    void apply(ObjectNode data, String topic, String edition) {
        var date = new TextLayout(edition, franklin, CONTEXT);
        // Roq exposes two custom front matter fields to its build-time SVG template.
        data.put("kicker", masthead + headline(data.get("title").asText())
                + path(date, 1200 - MARGIN - date.getAdvance(), 585));
        data.put("eyebrow", news + path(new TextLayout(topic, franklin, CONTEXT), MARGIN, 585));
    }

    // Use tenths of a pixel to keep the generated front matter compact.
    private static String path(TextLayout line, float x, float y) {
        var outline = line.getOutline(AffineTransform.getTranslateInstance(x, y));
        var result = new StringBuilder();
        var points = new float[6];
        for (var it = outline.getPathIterator(null); !it.isDone(); it.next()) {
            int type = it.currentSegment(points);
            result.append("MLQCZ".charAt(type));
            int count = switch (type) {
                case PathIterator.SEG_CLOSE -> 0;
                case PathIterator.SEG_QUADTO -> 4;
                case PathIterator.SEG_CUBICTO -> 6;
                default -> 2;
            };
            for (int i = 0; i < count; i++) {
                if (i > 0) {
                    result.append(' ');
                }
                result.append(Math.round(points[i] * 10));
            }
        }
        return result.toString();
    }

    private String headline(String title) {
        for (int size = 94; size >= 32; size -= 2) {
            var text = new AttributedString(title);
            text.addAttribute(TextAttribute.FONT, newsreader.deriveFont((float) size));
            // Keep identifiers intact unless a single word exceeds a whole line at the minimum size.
            var lines = wrap(text, MEASURE, size > 32);
            int leading = Math.round(size * 1.06f);
            if (lines.isEmpty() || lines.size() * leading > 332) {
                continue;
            }
            // Balance the lines at the narrowest measure that retains the same line count.
            int low = MEASURE / 2;
            int high = MEASURE;
            while (high - low > 4) {
                int mid = (low + high) / 2;
                var candidate = wrap(text, mid, true);
                if (candidate.isEmpty() || candidate.size() > lines.size()) {
                    low = mid;
                } else {
                    high = mid;
                    lines = candidate;
                }
            }
            double top = lines.getFirst().getBounds().getMinY();
            double bottom = (lines.size() - 1) * leading + lines.getLast().getBounds().getMaxY();
            float y = (float) (314 - (top + bottom) / 2);
            var paths = new StringBuilder();
            for (var line : lines) {
                paths.append(path(line, MARGIN, y));
                y += leading;
            }
            return paths.toString();
        }
        throw new IllegalArgumentException("Headline does not fit the article card");
    }

    private static List<TextLayout> wrap(AttributedString text, int width, boolean wholeWords) {
        var chars = text.getIterator();
        var breaks = new LineBreakMeasurer(chars, BreakIterator.getLineInstance(Locale.ENGLISH), CONTEXT);
        var lines = new ArrayList<TextLayout>();
        while (breaks.getPosition() < chars.getEndIndex()) {
            var line = breaks.nextLayout(width, chars.getEndIndex(), wholeWords);
            if (line == null) {
                return List.of();
            }
            lines.add(line);
        }
        return lines;
    }
}
