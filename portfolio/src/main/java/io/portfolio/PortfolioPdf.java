package io.portfolio;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PDPageContentStream.AppendMode;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
class PortfolioPdf {
    private static final Color NAVY = Color.decode("#13293d");
    private static final Color INK = Color.decode("#192b3e");
    private static final Color MUTED = Color.decode("#526475");
    private static final Color ACCENT = Color.decode("#116e6a");
    private static final Color LIGHT_TEXT = Color.decode("#e2ecf5");
    private static final Color MINT = Color.decode("#93e6d7");
    private static final Color RULE = Color.decode("#dce6e9");
    private static final Color PANEL = Color.decode("#f3f8f8");
    private static final float WIDTH = PDRectangle.A4.getWidth();
    private static final float HEIGHT = PDRectangle.A4.getHeight();
    private static final float MARGIN = 40;
    private static final float BOTTOM = 44;
    private static final float MAIN_WIDTH = 306;
    private static final float SIDEBAR_X = MARGIN + MAIN_WIDTH + 21;
    private final Resource fontResource;

    PortfolioPdf(@Value("${portfolio-pdf.font:classpath:/fonts/GothicA1-Regular.ttf}") Resource fontResource) {
        this.fontResource = fontResource;
    }

    byte[] create(Portfolio portfolio) throws IOException {
        try (PDDocument document = new PDDocument();
             InputStream fontData = fontResource.getInputStream();
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            document.getDocumentInformation().setTitle(join(portfolio.name(), "Portfolio"));
            PDType0Font font = PDType0Font.load(document, fontData);
            Layout layout = new Layout(document, font, portfolio);
            layout.addPage();

            try (Column main = layout.column(MARGIN, MAIN_WIDTH, false)) {
                if (layout.longIntroduction) {
                    main.heading("소개");
                    main.entry(false, body(portfolio.introduction()));
                }
                if (!portfolio.projects().isEmpty()) {
                    main.heading("프로젝트");
                    for (Portfolio.Project project : portfolio.projects()) {
                        main.entry(true, title(project.title()), accent(Boolean.TRUE.equals(project.teamProject()) ? "팀 프로젝트" : ""),
                                body(project.description()), accent(String.join(" · ", project.skills())),
                                link("GitHub 저장소", project.githubUrl()), link("배포 사이트", project.liveUrl()));
                    }
                }
                if (!portfolio.careers().isEmpty()) {
                    main.heading("경력");
                    for (Portfolio.Career career : portfolio.careers()) {
                        main.entry(false, title(firstText(career.organization(), career.title())),
                                accent(join(hasText(career.organization()) ? career.title() : "", career.period())),
                                body(career.description()));
                    }
                }
                if (!portfolio.activities().isEmpty()) {
                    main.heading("대외활동");
                    for (Portfolio.Activity activity : portfolio.activities()) {
                        main.entry(false, title(activity.title()), accent(join(activity.organization(), activity.period())),
                                body(activity.description()));
                    }
                }
            }
            try (Column side = layout.column(SIDEBAR_X + 13, WIDTH - MARGIN - SIDEBAR_X - 26, true)) {
                var skills = portfolio.skillLabels();
                if (!skills.isEmpty()) {
                    side.heading("기술 스택");
                    for (var category : SkillLabel.Category.values()) {
                        String names = skills.stream().filter(skill -> skill.category() == category)
                                .map(SkillLabel::name).collect(Collectors.joining(" · "));
                        if (hasText(names)) side.entry(false, accent(category.label()), body(names));
                    }
                }
                if (!portfolio.certificates().isEmpty() || hasText(portfolio.certificateSummary())) {
                    side.heading("자격증");
                    if (hasText(portfolio.certificateSummary())) side.entry(false, body(portfolio.certificateSummary()));
                    for (Portfolio.Certificate item : portfolio.certificates()) {
                        side.entry(false, title(item.name()), body(join(item.issuer(), item.acquired())));
                    }
                }
                if (!portfolio.education().isEmpty()) {
                    side.heading("학력");
                    for (Portfolio.Education item : portfolio.education()) {
                        side.entry(false, title(item.displayProgram()), body(join(item.school(), item.period())));
                    }
                }
            }

            document.save(bytes);
            return bytes.toByteArray();
        }
    }

    private static boolean hasText(String value) { return value != null && !value.isBlank(); }

    private static String firstText(String first, String second) { return hasText(first) ? first : second; }

    private static String join(String... values) {
        return Arrays.stream(values).filter(PortfolioPdf::hasText).collect(Collectors.joining(" · "));
    }

    private record Text(String value, float size, float leading, Color color, boolean bold, String uri) {}
    private record Line(Text style, String value) {}

    private static Text title(String value) { return new Text(value, 11.5f, 18, INK, true, null); }
    private static Text body(String value) { return new Text(value, 9.5f, 15, MUTED, false, null); }
    private static Text accent(String value) { return new Text(value, 9, 14, ACCENT, true, null); }
    private static Text link(String label, String uri) {
        return new Text(hasText(uri) ? label : "", 9, 14, ACCENT, false, uri);
    }

    private static final class Layout {
        private final PDDocument document;
        private final PDType0Font font;
        private final Portfolio portfolio;
        private final List<PDPage> pages = new ArrayList<>();
        private boolean longIntroduction;
        private float firstTop;

        Layout(PDDocument document, PDType0Font font, Portfolio portfolio) {
            this.document = document;
            this.font = font;
            this.portfolio = portfolio;
        }

        Column column(float x, float width, boolean side) throws IOException {
            return new Column(this, x, width, side);
        }

        PDPage addPage() throws IOException {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            pages.add(page);
            int number = pages.size();
            try (var stream = new PDPageContentStream(document, page)) {
                if (number == 1) {
                    Text name = new Text(portfolio.name(), 27, 34, Color.WHITE, true, null);
                    var nameLines = limited(wrap(name, WIDTH - 2 * MARGIN), 2, name);
                    if (nameLines.isEmpty()) nameLines = List.of(new Line(name, "Portfolio"));
                    Text intro = new Text(portfolio.introduction(), 11, 17, LIGHT_TEXT, false, null);
                    var introLines = wrap(intro, WIDTH - 2 * MARGIN);
                    longIntroduction = introLines.size() > 2;
                    var headerIntro = limited(introLines, 2, intro);
                    Text contact = new Text(portfolio.email(), 9, 14, LIGHT_TEXT, false, null);
                    var contactLines = wrap(contact, WIDTH - 2 * MARGIN);
                    float top = HEIGHT - 57;
                    float headerHeight = 57 + nameLines.size() * name.leading() + 8
                            + headerIntro.size() * intro.leading() + 8 + contactLines.size() * contact.leading()
                            + (portfolio.githubUrl() == null ? 0 : 15) + 21;
                    fill(stream, 0, HEIGHT - headerHeight, WIDTH, headerHeight, NAVY);
                    fill(stream, MARGIN, HEIGHT - 28, 25, 3, MINT);
                    drawLines(stream, page, MARGIN, HEIGHT - 36, List.of(new Line(
                            new Text("Portfolio", 9, 12, MINT, true, null), "PORTFOLIO")));
                    drawLines(stream, page, MARGIN, top, nameLines);
                    top -= nameLines.size() * name.leading() + 8;
                    drawLines(stream, page, MARGIN, top, headerIntro);
                    top -= headerIntro.size() * intro.leading() + 8;
                    drawLines(stream, page, MARGIN, top, contactLines);
                    top -= contactLines.size() * contact.leading();
                    if (portfolio.githubUrl() != null) {
                        drawLines(stream, page, MARGIN, top, List.of(new Line(
                                new Text("GitHub", 9, 14, MINT, true, portfolio.githubUrl()), "GitHub")));
                    }
                    firstTop = HEIGHT - headerHeight - 21;
                } else {
                    drawLines(stream, page, MARGIN, HEIGHT - 31, List.of(new Line(
                            new Text("Portfolio", 11, 16, ACCENT, true, null), "Portfolio")));
                    rule(stream, MARGIN, WIDTH - MARGIN, HEIGHT - 52);
                }
                rule(stream, MARGIN, WIDTH - MARGIN, 34);
                drawLines(stream, page, WIDTH - MARGIN - 13, 29, List.of(new Line(
                        new Text("", 8, 12, MUTED, false, null), String.valueOf(number))));
            }
            return page;
        }

        private static List<Line> limited(List<Line> lines, int limit, Text style) {
            if (lines.size() <= limit) return lines;
            return List.of(lines.get(0), new Line(style, lines.get(1).value() + " …"));
        }

        List<Line> wrap(Text style, float width) throws IOException {
            List<Line> result = new ArrayList<>();
            if (!hasText(style.value())) return result;
            for (String paragraph : style.value().strip().split("\\R")) {
                StringBuilder line = new StringBuilder();
                float current = 0;
                for (int offset = 0; offset < paragraph.length();) {
                    int codePoint = paragraph.codePointAt(offset);
                    offset += Character.charCount(codePoint);
                    String glyph = Character.isWhitespace(codePoint) ? " " : Character.toString(codePoint);
                    float glyphWidth;
                    try {
                        glyphWidth = font.getStringWidth(glyph) * style.size() / 1000;
                    } catch (IllegalArgumentException unsupportedGlyph) {
                        glyph = "?";
                        glyphWidth = font.getStringWidth(glyph) * style.size() / 1000;
                    }
                    if (current + glyphWidth > width && !line.isEmpty()) {
                        int breakAt = line.lastIndexOf(" ");
                        if (breakAt > 0 && glyphWidth < width
                                && font.getStringWidth(line.substring(breakAt + 1)) * style.size() / 1000 + glyphWidth <= width) {
                            result.add(new Line(style, line.substring(0, breakAt).stripTrailing()));
                            line.delete(0, breakAt + 1);
                            current = font.getStringWidth(line.toString()) * style.size() / 1000;
                        } else {
                            result.add(new Line(style, line.toString().stripTrailing()));
                            line.setLength(0);
                            current = 0;
                        }
                    }
                    if (!line.isEmpty() || !glyph.isBlank()) {
                        line.append(glyph);
                        current += glyphWidth;
                    }
                }
                result.add(new Line(style, line.toString().stripTrailing()));
            }
            return result;
        }

        void drawLines(PDPageContentStream stream, PDPage page, float x, float top, List<Line> lines) throws IOException {
            for (Line line : lines) {
                Text style = line.style();
                float baseline = top - style.size();
                if (!line.value().isEmpty()) {
                    stream.saveGraphicsState();
                    stream.setNonStrokingColor(style.color());
                    if (style.bold()) {
                        stream.setStrokingColor(style.color());
                        stream.setLineWidth(.16f);
                        stream.setRenderingMode(RenderingMode.FILL_STROKE);
                    }
                    stream.beginText();
                    stream.setFont(font, style.size());
                    stream.newLineAtOffset(x, baseline);
                    stream.showText(line.value());
                    stream.endText();
                    stream.restoreGraphicsState();
                    if (style.uri() != null) {
                        PDAnnotationLink annotation = new PDAnnotationLink();
                        PDBorderStyleDictionary border = new PDBorderStyleDictionary();
                        border.setWidth(0);
                        annotation.setBorderStyle(border);
                        float length = font.getStringWidth(line.value()) * style.size() / 1000;
                        annotation.setRectangle(new PDRectangle(x, baseline - 2, length, style.size() + 4));
                        PDActionURI action = new PDActionURI();
                        action.setURI(style.uri());
                        annotation.setAction(action);
                        page.getAnnotations().add(annotation);
                    }
                }
                top -= style.leading();
            }
        }
    }

    private static final class Column implements AutoCloseable {
        private final Layout layout;
        private final float x;
        private final float width;
        private final boolean side;
        private PDPageContentStream stream;
        private PDPage page;
        private int index = -1;
        private float y;
        private float top;

        Column(Layout layout, float x, float width, boolean side) throws IOException {
            this.layout = layout;
            this.x = x;
            this.width = width;
            this.side = side;
            nextPage();
        }

        void heading(String label) throws IOException {
            if (y - BOTTOM < 68) nextPage();
            layout.drawLines(stream, page, x, y, List.of(new Line(
                    new Text(label, 12, 19, ACCENT, true, null), label)));
            y -= 22;
            rule(stream, x, x + width, y);
            y -= 10;
        }

        void entry(boolean card, Text... fields) throws IOException {
            float inset = card ? 12 : 0;
            List<Line> lines = new ArrayList<>();
            for (Text field : fields) lines.addAll(layout.wrap(field, width - 2 * inset));
            if (lines.isEmpty()) return;
            float padding = card ? 9 : 0;
            float height = 2 * padding;
            for (Line line : lines) height += line.style().leading();
            if (height <= top - BOTTOM && height > y - BOTTOM && y - BOTTOM < 58) nextPage();

            for (int start = 0; start < lines.size();) {
                int end = start;
                float used = 2 * padding;
                while (end < lines.size() && used + lines.get(end).style().leading() <= y - BOTTOM) {
                    used += lines.get(end).style().leading();
                    end++;
                }
                if (end == start) {
                    nextPage();
                    continue;
                }
                if (card) {
                    fill(stream, x, y - used, width, used, Color.WHITE);
                    stream.setStrokingColor(RULE);
                    stream.setLineWidth(.7f);
                    stream.addRect(x, y - used, width, used);
                    stream.stroke();
                }
                layout.drawLines(stream, page, x + inset, y - padding, lines.subList(start, end));
                y -= used + (card ? 9 : 10);
                start = end;
                if (start < lines.size()) nextPage();
            }
        }

        private void nextPage() throws IOException {
            if (stream != null) stream.close();
            index++;
            page = index < layout.pages.size() ? layout.pages.get(index) : layout.addPage();
            stream = new PDPageContentStream(layout.document, page, AppendMode.APPEND, true, true);
            top = index == 0 ? layout.firstTop : HEIGHT - 68;
            if (side) fill(stream, SIDEBAR_X, BOTTOM, WIDTH - MARGIN - SIDEBAR_X, top - BOTTOM + 3, PANEL);
            y = top - (side ? 11 : 0);
        }

        @Override
        public void close() throws IOException { stream.close(); }
    }

    private static void fill(PDPageContentStream stream, float x, float y, float width, float height, Color color)
            throws IOException {
        stream.setNonStrokingColor(color);
        stream.addRect(x, y, width, height);
        stream.fill();
    }

    private static void rule(PDPageContentStream stream, float x, float right, float y) throws IOException {
        stream.setStrokingColor(RULE);
        stream.setLineWidth(.7f);
        stream.moveTo(x, y);
        stream.lineTo(right, y);
        stream.stroke();
    }
}

