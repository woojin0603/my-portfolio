package io.portfolio;

import java.io.IOException;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Controller
class AdminController {
    private static final int MAX_CONTENT_BYTES = 128 * 1024;
    private final PortfolioStore store;
    private final JsonMapper json;
    private final boolean loginEnabled;

    AdminController(PortfolioStore store, JsonMapper json,
                    AdminSecurity.Administrator administrator) {
        this.store = store;
        this.json = json;
        this.loginEnabled = administrator.account().isPresent();
    }

    @GetMapping("/login")
    String login(Model model) {
        model.addAttribute("enabled", loginEnabled);
        return "login";
    }

    @GetMapping("/admin")
    String editor() {
        return "admin";
    }

    @GetMapping(path = "/admin/content", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    Portfolio read() throws IOException {
        return store.read();
    }

    @PutMapping(path = "/admin/content", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<?> save(HttpServletRequest request) throws IOException {
        byte[] content = request.getInputStream().readNBytes(MAX_CONTENT_BYTES + 1);
        if (content.length > MAX_CONTENT_BYTES) {
            return error(HttpStatus.CONTENT_TOO_LARGE, "내용이 너무 길어요. 일부 항목을 줄여 주세요.");
        }

        Portfolio portfolio;
        try {
            portfolio = json.readValue(content, Portfolio.class);
        } catch (JacksonException invalidContent) {
            return error(HttpStatus.BAD_REQUEST, "입력 내용을 확인해 주세요.");
        }

        if (portfolio == null || portfolio.name() == null || portfolio.name().isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "이름을 입력해 주세요.");
        }
        if (hasText(portfolio.githubUsername()) && portfolio.githubUrl() == null) {
            return error(HttpStatus.BAD_REQUEST, "GitHub 프로필에는 사용자명만 입력해 주세요.");
        }
        if (portfolio.projects().stream().anyMatch(project -> hasText(project.repository()) && project.githubUrl() == null)) {
            return error(HttpStatus.BAD_REQUEST, "저장소는 소유자/저장소 형식으로 입력해 주세요.");
        }
        if (hasText(portfolio.photo()) && !portfolio.photo().matches("/images/[A-Za-z0-9_-]+\\.(?i:png|jpe?g|webp|avif)")) {
            return error(HttpStatus.BAD_REQUEST, "사진 경로는 /images/profile.jpg 형식으로 입력해 주세요.");
        }

        store.save(portfolio);
        return ResponseEntity.noContent().build();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}

