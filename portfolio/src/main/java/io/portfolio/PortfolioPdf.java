package io.portfolio;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.stream.Collectors;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
class PortfolioPdf {
    private final Resource fontResource;

    PortfolioPdf(@Value("${portfolio-pdf.font:classpath:/fonts/GothicA1-Regular.ttf}") Resource fontResource) {
        this.fontResource = fontResource;
    }

    byte[] create(Portfolio portfolio) throws IOException {
        try (PDDocument document = new PDDocument();
             InputStream fontData = fontResource.getInputStream();
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            document.getDocumentInformation().setTitle(portfolio.name() + " · Portfolio");
            PDType0Font font = PDType0Font.load(document, fontData);

            try (PageWriter writer = new PageWriter(document, font)) {
                writer.write(portfolio.name(), 26);
                writer.write(portfolio.introduction(), 13);
                writer.write(join(portfolio.email(), portfolio.githubUrl()), 10);
                writer.write(join(portfolio.skillsSummary(),
                        portfolio.certificateSummary()), 10);

                if (!portfolio.careers().isEmpty()) {
                    writer.heading("경력");
                    for (Portfolio.Career career : portfolio.careers()) {
                        writer.entry(career.title(), join(career.organization(), career.period()), career.description());
                    }
                }
                if (!portfolio.projects().isEmpty()) {
                    writer.heading("프로젝트");
                    for (Portfolio.Project project : portfolio.projects()) {
                        writer.entry(project.title(), project.description(),
                                String.join(", ", project.skills()), project.githubUrl());
                    }
                }
                if (!portfolio.certificates().isEmpty()) {
                    writer.heading("자격증");
                    for (Portfolio.Certificate certificate : portfolio.certificates()) {
                        writer.entry(certificate.name(), join(certificate.issuer(), certificate.acquired()));
                    }
                }
                if (!portfolio.education().isEmpty()) {
                    writer.heading("학력");
                    for (Portfolio.Education item : portfolio.education()) {
                        writer.entry(item.displayProgram(), join(item.school(), item.period()));
                    }
                }
            }

            document.save(bytes);
            return bytes.toByteArray();
        }
    }

    private static String join(String... values) {
        return Arrays.stream(values)
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(" · "));
    }

    private static final class PageWriter implements AutoCloseable {
        private static final float MARGIN = 48;
        private static final float LINE_WIDTH = PDRectangle.A4.getWidth() - 2 * MARGIN;
        private final PDDocument document;
        private final PDType0Font font;
        private PDPageContentStream stream;
        private float y;

        PageWriter(PDDocument document, PDType0Font font) throws IOException {
            this.document = document;
            this.font = font;
            newPage();
        }

        void heading(String label) throws IOException {
            ensureSpace(60);
            y -= 12;
            write(label, 17);
        }

        void entry(String title, String... details) throws IOException {
            ensureSpace(36);
            write(title, 13);
            for (String detail : details) {
                write(detail, 10);
            }
            y -= 6;
        }

        void write(String value, int size) throws IOException {
            if (value == null || value.isBlank()) {
                return;
            }
            for (String paragraph : value.strip().split("\\R")) {
                StringBuilder line = new StringBuilder();
                float width = 0;
                for (int offset = 0; offset < paragraph.length();) {
                    int codePoint = paragraph.codePointAt(offset);
                    offset += Character.charCount(codePoint);
                    String character = Character.isWhitespace(codePoint) ? " " : Character.toString(codePoint);
                    float charWidth;
                    try {
                        charWidth = font.getStringWidth(character) * size / 1000;
                    } catch (IllegalArgumentException unsupportedGlyph) {
                        character = "?";
                        charWidth = font.getStringWidth(character) * size / 1000;
                    }
                    if (width + charWidth > LINE_WIDTH && !line.isEmpty()) {
                        draw(line.toString().stripTrailing(), size);
                        line.setLength(0);
                        width = 0;
                    }
                    if (!line.isEmpty() || !character.isBlank()) {
                        line.append(character);
                        width += charWidth;
                    }
                }
                draw(line.toString(), size);
            }
        }

        private void draw(String line, int size) throws IOException {
            ensureSpace(size + 5);
            y -= size;
            stream.beginText();
            stream.setNonStrokingColor(0.07f, 0.17f, 0.28f);
            stream.setFont(font, size);
            stream.newLineAtOffset(MARGIN, y);
            stream.showText(line);
            stream.endText();
            y -= 5;
        }

        private void ensureSpace(float height) throws IOException {
            if (y - height < MARGIN) {
                newPage();
            }
        }

        private void newPage() throws IOException {
            if (stream != null) {
                stream.close();
            }
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            stream = new PDPageContentStream(document, page);
            y = page.getMediaBox().getHeight() - MARGIN;
        }

        @Override
        public void close() throws IOException {
            stream.close();
        }
    }
}

