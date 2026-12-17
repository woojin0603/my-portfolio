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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.ModelAndView;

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

    @GetMapping("/login")
    ModelAndView loginPage(HttpServletRequest request) {
        return new ModelAndView(authenticated(request.getSession(false)) ? "redirect:/edit" : "portfolio-edit-login");
    }

    @PostMapping(path = "/login", consumes = "application/x-www-form-urlencoded")
    ModelAndView submitPassword(@RequestParam("password") String password, HttpServletRequest request) {
        ResponseEntity<?> result = login(new LoginRequest(password), request);
        if (result.getStatusCode().is2xxSuccessful()) return new ModelAndView("redirect:/edit");
        return new ModelAndView("portfolio-edit-login", Map.of("error",
                editingEnabled() ? "비밀번호가 올바르지 않습니다." : "편집 비밀번호를 먼저 설정해 주세요."));
    }

    @PostMapping(path = "/login", consumes = "application/json")
    ResponseEntity<?> login(@RequestBody LoginRequest login, HttpServletRequest request) {
        if (!editingEnabled()) {
            return error(HttpStatus.SERVICE_UNAVAILABLE, "기본값과 다른 편집 비밀번호를 설정해 주세요.");
        }
        if (login.password() == null || !MessageDigest.isEqual(
                editPassword.getBytes(StandardCharsets.UTF_8),
                login.password().getBytes(StandardCharsets.UTF_8))) {
            return error(HttpStatus.UNAUTHORIZED, "비밀번호가 올바르지 않습니다.");
        }
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setMaxInactiveInterval(15 * 60);
        session.setAttribute(EDIT_SESSION, true);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    ModelAndView editor(HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        if (!authenticated(request.getSession(false))) return new ModelAndView("redirect:/");
        return new ModelAndView("portfolio-editor");
    }

    @GetMapping("/content")
    ResponseEntity<?> content(HttpSession session) throws IOException {
        if (!authenticated(session)) return error(HttpStatus.UNAUTHORIZED, "비밀번호 확인이 필요합니다.");
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(store.read());
    }

    @PutMapping(path = "/content", headers = "X-Portfolio-Edit=true", consumes = "application/json")
    ResponseEntity<?> save(@RequestBody Portfolio portfolio, HttpSession session) throws IOException {
        if (!authenticated(session)) return error(HttpStatus.UNAUTHORIZED, "비밀번호 확인이 필요합니다.");
        if (portfolio == null || portfolio.name() == null || portfolio.name().isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "이름을 입력해 주세요.");
        }
        if (hasText(portfolio.githubUsername()) && portfolio.githubUrl() == null) {
            return error(HttpStatus.BAD_REQUEST, "GitHub 사용자명 또는 프로필 주소를 입력해 주세요.");
        }
        if (portfolio.projects().stream().anyMatch(p -> hasText(p.repository()) && p.githubUrl() == null)) {
            return error(HttpStatus.BAD_REQUEST, "올바른 GitHub 저장소 링크를 입력해 주세요.");
        }
        if (portfolio.projects().stream().anyMatch(p -> hasText(p.deploymentUrl()) && p.liveUrl() == null)) {
            return error(HttpStatus.BAD_REQUEST, "배포 주소는 https:// 또는 http://로 시작하는 웹 주소를 입력해 주세요.");
        }
        if (portfolio.projects().stream().flatMap(project -> project.troubleshootingCases().stream())
                .anyMatch(entry -> !entry.complete())) {
            return error(HttpStatus.BAD_REQUEST, "트러블슈팅 사례의 제목, 문제, 해결을 모두 입력해 주세요.");
        }
        store.save(portfolio);
        return ResponseEntity.noContent().build();
    }

    boolean authenticated(HttpSession session) {
        return editingEnabled() && session != null && Boolean.TRUE.equals(session.getAttribute(EDIT_SESSION));
    }

    private boolean editingEnabled() {
        return !editPassword.isBlank() && !"change-this-password".equals(editPassword);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    record LoginRequest(String password) {}
}
