package io.portfolio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/edit")
class PortfolioEditController {
    private static final String EDIT_SESSION = "portfolio-editor";
    private final PortfolioStore store;
    private final String editPassword;

    PortfolioEditController(PortfolioStore store,
                            @Value("${portfolio-edit.password:}") String editPassword) {
        this.store = store;
        this.editPassword = editPassword;
    }

    @PostMapping("/login")
    ResponseEntity<?> login(@RequestBody LoginRequest login, HttpServletRequest request) {
        if (editPassword.isBlank()) {
            return error(HttpStatus.SERVICE_UNAVAILABLE, "application.yml에 편집 비밀번호를 설정해 주세요.");
        }
        if (login.password() == null || !MessageDigest.isEqual(
                editPassword.getBytes(StandardCharsets.UTF_8),
                login.password().getBytes(StandardCharsets.UTF_8))) {
            return error(HttpStatus.UNAUTHORIZED, "비밀번호가 올바르지 않습니다.");
        }
        request.getSession(true).setAttribute(EDIT_SESSION, true);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/content")
    ResponseEntity<?> content(HttpSession session) throws IOException {
        if (!authenticated(session)) return error(HttpStatus.UNAUTHORIZED, "비밀번호 확인이 필요합니다.");
        return ResponseEntity.ok(store.read());
    }

    @PutMapping("/content")
    ResponseEntity<?> save(@RequestBody Portfolio portfolio, HttpSession session) throws IOException {
        if (!authenticated(session)) return error(HttpStatus.UNAUTHORIZED, "비밀번호 확인이 필요합니다.");
        if (portfolio == null || portfolio.name() == null || portfolio.name().isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "이름을 입력해 주세요.");
        }
        if (hasText(portfolio.githubUsername()) && portfolio.githubUrl() == null) {
            return error(HttpStatus.BAD_REQUEST, "GitHub 사용자명 형식을 확인해 주세요.");
        }
        if (portfolio.projects().stream().anyMatch(p -> hasText(p.repository()) && p.githubUrl() == null)) {
            return error(HttpStatus.BAD_REQUEST, "저장소는 소유자/저장소 형식으로 입력해 주세요.");
        }
        store.save(portfolio);
        return ResponseEntity.noContent().build();
    }

    private static boolean authenticated(HttpSession session) {
        return Boolean.TRUE.equals(session.getAttribute(EDIT_SESSION));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    record LoginRequest(String password) {}
}
