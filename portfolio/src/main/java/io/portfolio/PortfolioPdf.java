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
    private static final Color INK = Color.decode("#20242a");
    private static final Color MUTED = Color.decode("#515962");
    private static final Color ACCENT = Color.decode("#304c66");
    private static final Color RULE = Color.decode("#bfcbd6");
    private static final float WIDTH = PDRectangle.A4.getWidth();
    private static final float HEIGHT = PDRectangle.A4.getHeight();
    private static final float MARGIN = 48;
    private static final float BOTTOM = 44;
    private final Resource fontResource;

    PortfolioPdf(@Value("${portfolio-pdf.font:classpath:/fonts/GothicA1-Regular.ttf}") Resource fontResource) {
        this.fontResource = fontResource;
    }

    byte[] create(Portfolio portfolio) throws IOException {
        try (PDDocument document = new PDDocument();
             InputStream fontData = fontResource.getInputStream();
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            document.getDocumentInformation().setTitle(join(portfolio.name(), "Potpolio"));
            PDType0Font font = PDType0Font.load(document, fontData);
            Layout layout = new Layout(document, font, portfolio);
            layout.addPage();

            try (Column main = layout.column(MARGIN, WIDTH - 2 * MARGIN)) {
                if (layout.longIntroduction) {
                    main.heading("소개");
                    main.entry(body(portfolio.introduction()));
                }
                if (!portfolio.projects().isEmpty()) {
                    main.heading("프로젝트", true, 15, 0);
                    for (Portfolio.Project project : portfolio.projects()) {
                        main.project(projectTitle(project.title()),
                                accent(Boolean.TRUE.equals(project.teamProject()) ? "팀 프로젝트" : ""),
                                body(project.description()), projectSkillSummary(project),
                                link("GitHub", project.githubUrl()), link("배포 URL", project.liveUrl()));
                    }
                }
                if (!portfolio.careers().isEmpty()) {
                    main.heading("경력", true, 10, 12);
                    main.tableRow(accent("기관"), accent("직무"), accent("재직 기간"));
                    for (Portfolio.Career career : portfolio.careers()) {
                        main.tableRow(title(career.organization()), body(career.title()), body(career.period()));
                        if (hasText(career.description())) main.entry(body(career.description()));
                    }
                }
                if (!portfolio.education().isEmpty()) {
                    main.heading("학력", true);
                    float[] educationColumns = {0, .19f, .45f, .73f};
                    main.tableRow(educationColumns, accent("학위"), accent("전공 · 과정"),
                            accent("교육기관"), accent("재학 기간"));
                    for (Portfolio.Education item : portfolio.education()) {
                        String major = hasText(item.major()) || hasText(item.degree()) ? item.major() : item.program();
                        main.tableRow(educationColumns, title(item.degree()), body(major),
                                body(item.school()), body(item.period()));
                    }
                }
                if (!portfolio.activities().isEmpty()) {
                    main.heading("대외활동");
                    for (Portfolio.Activity activity : portfolio.activities()) {
                        main.entry(title(activity.title()), accent(join(activity.organization(), activity.period())),
                                body(activity.description()));
                    }
                }

                var skills = portfolio.skillLabels();
                if (!skills.isEmpty()) {
                    main.headingFromSecondPage("기술 스택");
                    for (var category : SkillLabel.Category.values()) {
                        var group = skills.stream().filter(skill -> skill.category() == category).toList();
                        if (!group.isEmpty()) main.skillGroup(category, group);
                    }
                }
                if (!portfolio.certificates().isEmpty() || hasText(portfolio.certificateSummary())) {
                    main.heading("자격증", true);
                    if (hasText(portfolio.certificateSummary())) main.entry(body(portfolio.certificateSummary()));
                    main.tableRow(accent("자격증"), accent("발급기관"), accent("취득일"));
                    for (Portfolio.Certificate item : portfolio.certificates()) {
                        main.tableRow(body(item.name()), body(item.issuer()), body(item.acquired()));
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

    private static List<SkillLabel> projectSkillSummary(Portfolio.Project project) {
        var labels = SkillLabel.fromNames(project.skills());
        var core = new ArrayList<SkillLabel>();
        for (var category : SkillLabel.Category.values()) {
            if (category == SkillLabel.Category.TOOLING) continue;
            labels.stream().filter(skill -> skill.category() == category)
                    .sorted(java.util.Comparator.comparing((SkillLabel skill) -> "h2".equalsIgnoreCase(skill.name()))
                            .thenComparingInt(skill -> project.skills().indexOf(skill.name())))
                    .limit(category == SkillLabel.Category.BACKEND ? 2 : 1)
                    .forEach(core::add);
        }
        if (core.isEmpty()) labels.stream().limit(3).forEach(core::add);
        return core;
    }

    private record Text(String value, float size, float leading, Color color, boolean bold, String uri) {}
    private record Line(Text style, String value, float offset, float advance, Color background) {
        Line(Text style, String value, float offset, float advance) { this(style, value, offset, advance, null); }
        Line(Text style, String value) { this(style, value, 0, style.leading()); }
    }

    private static Text projectTitle(String value) { return new Text(value, 14, 20, INK, true, null); }
    private static Text title(String value) { return new Text(value, 12, 17, INK, true, null); }
    private static Text body(String value) { return new Text(value, 10.5f, 16, INK, false, null); }
    private static Text accent(String value) { return new Text(value, 9.5f, 15, MUTED, false, null); }
    private static Text link(String label, String uri) {
        return new Text(hasText(uri) ? label + "  " + uri : "", 9, 14, ACCENT, false, uri);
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

        Column column(float x, float width) throws IOException {
            return new Column(this, x, width);
        }

        PDPage addPage() throws IOException {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            pages.add(page);
            int number = pages.size();
            try (var stream = new PDPageContentStream(document, page)) {
                if (number == 1) {
                    float width = WIDTH - 2 * MARGIN;
                    Text name = new Text(firstText(portfolio.name(), "Potpolio"), 28, 34, INK, true, null);
                    var nameLines = limited(wrap(name, width), 2);
                    Text intro = new Text(portfolio.introduction(), 11, 17, INK, false, null);
                    var introLines = wrap(intro, width);
                    longIntroduction = introLines.size() > 2;
                    drawLines(stream, page, MARGIN, HEIGHT - 47, nameLines);
                    float top = HEIGHT - 47 - nameLines.size() * name.leading() - 5;
                    if (!longIntroduction && !introLines.isEmpty()) {
                        drawLines(stream, page, MARGIN, top, introLines);
                        top -= introLines.size() * intro.leading() + 4;
                    }
                    Text contact = new Text(portfolio.email(), 9.5f, 15, MUTED, false, null);
                    var contacts = wrap(contact, width);
                    drawLines(stream, page, MARGIN, top, contacts);
                    top -= contacts.size() * contact.leading();
                    if (portfolio.githubUrl() != null) {
                        drawLines(stream, page, MARGIN, top, wrap(link("GitHub", portfolio.githubUrl()), width));
                        top -= 15;
                    }
                    rule(stream, MARGIN, WIDTH - MARGIN, top - 6);
                    firstTop = top - 23;
                } else {
                    Text name = new Text(firstText(portfolio.name(), "Potpolio"), 10, 15, MUTED, false, null);
                    drawLines(stream, page, MARGIN, HEIGHT - 33, limited(wrap(name, WIDTH - 2 * MARGIN), 1));
                    rule(stream, MARGIN, WIDTH - MARGIN, HEIGHT - 52);
                }
                rule(stream, MARGIN, WIDTH - MARGIN, 34);
                drawLines(stream, page, WIDTH - MARGIN - 13, 29, List.of(new Line(
                        new Text("", 8, 12, MUTED, false, null), String.valueOf(number))));
            }
            return page;
        }

        private static List<Line> limited(List<Line> lines, int limit) {
            if (lines.size() <= limit) return lines;
            return lines.subList(0, limit);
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
                    if (line.background() != null) {
                        stream.setNonStrokingColor(line.background());
                        float badgeWidth = font.getStringWidth(line.value()) * style.size() / 1000 + 12;
                        stream.addRect(x + line.offset() - 6, baseline - 3, badgeWidth, style.size() + 7);
                        stream.fill();
                    }
                    stream.saveGraphicsState();
                    stream.setNonStrokingColor(style.color());
                    if (style.bold()) {
                        stream.setStrokingColor(style.color());
                        stream.setLineWidth(.16f);
                        stream.setRenderingMode(RenderingMode.FILL_STROKE);
                    }
                    stream.beginText();
                    stream.setFont(font, style.size());
                    stream.newLineAtOffset(x + line.offset(), baseline);
                    stream.showText(line.value());
                    stream.endText();
                    stream.restoreGraphicsState();
                    if (style.uri() != null) {
                        PDAnnotationLink annotation = new PDAnnotationLink();
                        PDBorderStyleDictionary border = new PDBorderStyleDictionary();
                        border.setWidth(0);
                        annotation.setBorderStyle(border);
                        float length = font.getStringWidth(line.value()) * style.size() / 1000;
                        annotation.setRectangle(new PDRectangle(x + line.offset(), baseline - 2, length, style.size() + 4));
                        PDActionURI action = new PDActionURI();
                        action.setURI(style.uri());
                        annotation.setAction(action);
                        page.getAnnotations().add(annotation);
                    }
                }
                top -= line.advance();
            }
        }
    }

    private static final class Column implements AutoCloseable {
        private final Layout layout;
        private final float x;
        private final float width;
        private PDPageContentStream stream;
        private PDPage page;
        private int index = -1;
        private float y;
        private float top;

        Column(Layout layout, float x, float width) throws IOException {
            this.layout = layout;
            this.x = x;
            this.width = width;
            nextPage();
        }

        private static final float HEADING_HEIGHT = 36;
        private static final float ENTRY_GAP = 10;
        private static final Color SECTION_BACKGROUND = Color.decode("#e3ebf2");
        private final List<List<Line>> entries = new ArrayList<>();
        private String section;
        private boolean separateEntries;
        private float entryGap = ENTRY_GAP;

        void heading(String label) throws IOException {
            heading(label, false);
        }

        void heading(String label, boolean separateEntries) throws IOException {
            heading(label, separateEntries, ENTRY_GAP, 0);
        }

        void heading(String label, boolean separateEntries, float entryGap, float spaceBefore) throws IOException {
            finishSection();
            if (y < top) y -= spaceBefore;
            section = label;
            this.separateEntries = separateEntries;
            this.entryGap = entryGap;
        }

        void entry(Text... fields) throws IOException {
            List<Line> lines = new ArrayList<>();
            for (Text field : fields) lines.addAll(layout.wrap(field, width - 16));
            if (!lines.isEmpty()) entries.add(lines);
        }

        void skillGroup(SkillLabel.Category category, List<SkillLabel> skills) throws IOException {
            List<Line> lines = new ArrayList<>();
            Text label = title(category.label());
            lines.add(new Line(label, label.value(), 0, 0));
            lines.addAll(skillCards(skills, (width - 16) * .28f));
            entries.add(lines);
        }

        private List<Line> skillCards(List<SkillLabel> skills, float start) throws IOException {
            List<Line> lines = new ArrayList<>();
            float available = width - 16 - start;
            float used = 0;
            for (SkillLabel skill : skills) {
                Text style = new Text(skill.name(), 9.5f, 18, INK, false, null);
                Color tint = switch (skill.category()) {
                    case LANGUAGE -> Color.decode("#e4edff");
                    case BACKEND -> Color.decode("#def3eb");
                    case FRONTEND -> Color.decode("#eee5fa");
                    case DATABASE -> Color.decode("#f8edd5");
                    case TOOLING -> Color.decode("#f7e4eb");
                };
                for (Line part : layout.wrap(style, available - 12)) {
                    float badgeWidth = layout.font.getStringWidth(part.value()) * style.size() / 1000 + 12;
                    if (used > 0 && used + badgeWidth > available) {
                        endBadgeRow(lines);
                        used = 0;
                    }
                    lines.add(new Line(style, part.value(), start + used + 6, 0, tint));
                    used += badgeWidth + 5;
                }
            }
            if (!lines.isEmpty()) endBadgeRow(lines);
            return lines;
        }

        private static void endBadgeRow(List<Line> lines) {
            int index = lines.size() - 1;
            Line last = lines.get(index);
            lines.set(index, new Line(last.style(), last.value(), last.offset(), last.style().leading(), last.background()));
        }

        void tableRow(Text name, Text institution, Text date) throws IOException {
            tableRow(new float[]{0, .43f, .73f}, name, institution, date);
        }

        void headingFromSecondPage(String label) throws IOException {
            heading(label, true);
            if (index == 0 && y < top) nextPage();
        }

        void project(Text title, Text team, Text description, List<SkillLabel> stack, Text source, Text demo) throws IOException {
            List<Line> lines = new ArrayList<>();
            for (Text field : List.of(title, team, description)) {
                lines.addAll(layout.wrap(field, width - 16));
            }
            lines.addAll(skillCards(stack, 0));
            if (hasText(source.value()) && hasText(demo.value())) {
                lines.addAll(tableLines(new float[]{0, .52f}, source, demo));
            } else {
                lines.addAll(layout.wrap(hasText(source.value()) ? source : demo, width - 16));
            }
            if (!lines.isEmpty()) entries.add(lines);
        }

        void tableRow(float[] columnStarts, Text... fields) throws IOException {
            List<Line> row = tableLines(columnStarts, fields);
            if (!row.isEmpty()) entries.add(row);
        }

        private List<Line> tableLines(float[] columnStarts, Text... fields) throws IOException {
            float usable = width - 16;
            List<List<Line>> cells = new ArrayList<>();
            for (int cell = 0; cell < fields.length; cell++) {
                boolean lastColumn = cell + 1 == fields.length;
                float end = lastColumn ? 1 : columnStarts[cell + 1];
                float cellWidth = usable * (end - columnStarts[cell]) - (lastColumn ? 0 : 12);
                cells.add(layout.wrap(fields[cell], cellWidth));
            }
            List<Line> row = new ArrayList<>();
            int count = cells.stream().mapToInt(List::size).max().orElse(0);
            for (int line = 0; line < count; line++) {
                float leading = 0;
                int last = -1;
                for (int cell = 0; cell < cells.size(); cell++) {
                    if (line >= cells.get(cell).size()) continue;
                    Line part = cells.get(cell).get(line);
                    row.add(new Line(part.style(), part.value(), usable * columnStarts[cell], 0));
                    leading = Math.max(leading, part.advance());
                    last = row.size() - 1;
                }
                Line part = row.get(last);
                row.set(last, new Line(part.style(), part.value(), part.offset(), leading));
            }
            return row;
        }

        private void finishSection() throws IOException {
            if (entries.isEmpty()) return;
            float sectionHeight = HEADING_HEIGHT;
            for (var entry : entries) sectionHeight += height(entry) + entryGap;

            float fullPage = HEIGHT - 68 - BOTTOM;
            float firstEntry = Math.min(height(entries.get(0)), 48);
            if ((sectionHeight <= fullPage && sectionHeight > y - BOTTOM && y < top)
                    || y - BOTTOM < HEADING_HEIGHT + firstEntry) {
                nextPage();
            }
            drawHeading(section);

            for (int index = 0; index < entries.size(); index++) {
                var entry = entries.get(index);
                float entryHeight = height(entry);
                if (entryHeight <= fullPage - HEADING_HEIGHT && entryHeight > y - BOTTOM) {
                    continueSection();
                }
                for (int start = 0; start < entry.size();) {
                    int end = start;
                    float used = 0;
                    while (end < entry.size() && used + entry.get(end).advance() <= y - BOTTOM) {
                        used += entry.get(end).advance();
                        end++;
                    }
                    if (end > start) {
                        layout.drawLines(stream, page, x + 8, y, entry.subList(start, end));
                        y -= used;
                        start = end;
                    }
                    if (start < entry.size()) continueSection();
                }
                if (separateEntries && index + 1 < entries.size()
                        && height(entries.get(index + 1)) <= y - entryGap - BOTTOM) {
                    rule(stream, x + 8, x + width - 8, y - entryGap / 2);
                }
                y -= entryGap;
            }
            entries.clear();
        }

        private void drawHeading(String label) throws IOException {
            stream.setNonStrokingColor(SECTION_BACKGROUND);
            stream.addRect(x, y - 27, width, 27);
            stream.fill();
            stream.setNonStrokingColor(ACCENT);
            stream.addRect(x, y - 27, 2, 27);
            stream.fill();
            layout.drawLines(stream, page, x + 9, y - 5, List.of(new Line(
                    new Text(label, 14, 20, INK, true, null), label)));
            y -= HEADING_HEIGHT;
        }

        private void continueSection() throws IOException {
            nextPage();
            drawHeading(section + " (계속)");
        }

        private static float height(List<Line> lines) {
            float total = 0;
            for (Line line : lines) total += line.advance();
            return total;
        }

        private void nextPage() throws IOException {
            if (stream != null) stream.close();
            index++;
            page = index < layout.pages.size() ? layout.pages.get(index) : layout.addPage();
            stream = new PDPageContentStream(layout.document, page, AppendMode.APPEND, true, true);
            top = index == 0 ? layout.firstTop : HEIGHT - 68;
            y = top;
        }

        @Override
        public void close() throws IOException {
            try {
                finishSection();
            } finally {
                stream.close();
            }
        }
    }

    private static void rule(PDPageContentStream stream, float x, float right, float y) throws IOException {
        stream.setStrokingColor(RULE);
        stream.setLineWidth(.7f);
        stream.moveTo(x, y);
        stream.lineTo(right, y);
        stream.stroke();
    }
}

