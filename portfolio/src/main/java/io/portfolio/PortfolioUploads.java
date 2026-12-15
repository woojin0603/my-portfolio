package io.portfolio;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
class PortfolioUploads {
    private static final Path DIRECTORY = Path.of("data", "uploads");
    private static final Map<String, String> TYPES = Map.of(
            "png", "image/png", "jpg", "image/jpeg", "pdf", "application/pdf",
            "md", "text/plain;charset=UTF-8", "txt", "text/plain;charset=UTF-8");
    private final PortfolioEditController editor;

    PortfolioUploads(PortfolioEditController editor) {
        this.editor = editor;
    }

    @PostMapping(path = "/edit/upload", headers = "X-Portfolio-Edit=true")
    Map<String, String> upload(@RequestParam("file") MultipartFile file,
                               @RequestParam("kind") String kind,
                               HttpServletRequest request) throws IOException {
        if (!editor.authenticated(request.getSession(false))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (file.isEmpty() || file.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        String name = file.getOriginalFilename();
        String extension = name == null || !name.contains(".") ? ""
                : name.substring(name.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT);
        if ("jpeg".equals(extension)) extension = "jpg";
        if (!TYPES.containsKey(extension) || ("photo".equals(kind) && !extension.matches("png|jpg"))) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        byte[] bytes = file.getBytes();
        String prefix = new String(bytes, 0, Math.min(bytes.length, 8), StandardCharsets.ISO_8859_1);
        boolean valid = switch (extension) {
            case "png" -> prefix.startsWith("\u0089PNG\r\n\u001a\n");
            case "jpg" -> prefix.startsWith("\u00ff\u00d8\u00ff");
            case "pdf" -> prefix.startsWith("%PDF-");
            default -> !new String(bytes, StandardCharsets.UTF_8).contains("\u0000");
        };
        if (!valid) throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        String id = UUID.randomUUID() + "." + extension;
        Files.createDirectories(DIRECTORY);
        Files.write(DIRECTORY.resolve(id), bytes, java.nio.file.StandardOpenOption.CREATE_NEW);
        return Map.of("path", "/media/" + id);
    }

    @GetMapping("/media/{id}")
    ResponseEntity<FileSystemResource> media(@PathVariable("id") String id) {
        if (!id.matches("[0-9a-f-]{36}\\.(png|jpg|pdf|md|txt)")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Path path = DIRECTORY.resolve(id);
        if (!Files.isRegularFile(path)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(TYPES.get(id.substring(id.lastIndexOf('.') + 1))))
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(path));
    }

    record Overview(boolean available, boolean image, String text, java.util.List<String> pages) {}

    static Overview overview(String url) {
        if (url == null || !url.matches("/media/[0-9a-f-]{36}\\.(png|jpg|pdf|md|txt)")) {
            return new Overview(false, false, null, java.util.List.of());
        }
        Path path = DIRECTORY.resolve(url.substring("/media/".length()));
        if (!Files.isRegularFile(path)) return new Overview(false, false, null, java.util.List.of());
        try {
            if (url.endsWith(".pdf")) {
                try (var pdf = Loader.loadPDF(path.toFile())) {
                    var pages = IntStream.rangeClosed(1, Math.min(12, pdf.getNumberOfPages()))
                            .mapToObj(number -> "/media/previews/" + url.substring("/media/".length(), url.length() - 4) + "-page-" + number + ".png").toList();
                    return new Overview(true, false, null, pages);
                }
            }
            if (url.endsWith(".md") || url.endsWith(".txt")) {
                return new Overview(true, false, Files.readString(path), java.util.List.of());
            }
            return new Overview(true, true, null, java.util.List.of());
        } catch (IOException ex) {
            return new Overview(true, false, null, java.util.List.of());
        }
    }

    @GetMapping(path = "/media/previews/{id}-page-{number}.png", produces = MediaType.IMAGE_PNG_VALUE)
    byte[] preview(@PathVariable("id") String id, @PathVariable("number") int number) throws IOException {
        if (!id.matches("[0-9a-f-]{36}") || number < 1 || number > 12) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Path path = DIRECTORY.resolve(id + ".pdf");
        if (!Files.isRegularFile(path)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        try (var pdf = Loader.loadPDF(path.toFile())) {
            if (number > pdf.getNumberOfPages()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            var box = pdf.getPage(number - 1).getCropBox();
            float scale = Math.min(2, 1680 / Math.max(box.getWidth(), box.getHeight()));
            var image = new PDFRenderer(pdf).renderImage(number - 1, scale);
            var bytes = new ByteArrayOutputStream();
            ImageIO.write(image, "png", bytes);
            return bytes.toByteArray();
        }
    }
}
