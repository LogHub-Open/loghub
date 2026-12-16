package io.loghub.loghub_api.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.loghub.loghub_api.entity.UserEntity;
import io.loghub.loghub_api.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Login do admin por sessão (cookie JSESSIONID, HttpOnly + SameSite=Lax). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public static final String USER_ATTRIBUTE = "loghub.user";

    static final int MAX_FAILURES = 10;
    static final long WINDOW_SECONDS = 15 * 60;

    // Hash qualquer para gastar o mesmo tempo do BCrypt quando o usuário não existe.
    private static final String DUMMY_HASH = new BCryptPasswordEncoder().encode("dummy");

    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    // ponytail: rate limit em memória por IP (remoteAddr), janela fixa. Atrás de proxy reverso
    // todos chegam com o IP do proxy; aí configure server.forward-headers-strategy.
    private final Map<String, Failures> failures = new ConcurrentHashMap<>();

    private record Failures(int count, Instant windowStart) {}

    public record LoginRequest(String username, String password) {}

    public AuthController(UserRepository users) {
        this.users = users;
    }

    @SecurityRequirements // aberto
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody LoginRequest body, HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        Instant now = Instant.now();
        Failures f = failures.get(ip);
        if (f != null && f.windowStart().plusSeconds(WINDOW_SECONDS).isBefore(now)) {
            failures.remove(ip);
            f = null;
        }
        if (f != null && f.count() >= MAX_FAILURES) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Too Many Requests", "message", "Too many failed logins, try again later"));
        }

        UserEntity user = body.username() == null ? null : users.findByUsername(body.username()).orElse(null);
        String password = body.password() == null ? "" : body.password();
        boolean ok = encoder.matches(password, user == null ? DUMMY_HASH : user.getPasswordHash()) && user != null;
        if (!ok) {
            if (failures.size() > 10_000) {
                failures.values().removeIf(x -> x.windowStart().plusSeconds(WINDOW_SECONDS).isBefore(now));
            }
            failures.merge(ip, new Failures(1, now), (a, b) -> new Failures(a.count() + 1, a.windowStart()));
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized", "message", "Invalid username or password"));
        }

        failures.remove(ip);
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate(); // nova sessão a cada login: evita fixação de sessão
        }
        request.getSession(true).setAttribute(USER_ATTRIBUTE, user.getUsername());
        return ResponseEntity.ok(Map.of("username", user.getUsername()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public Map<String, Object> me(HttpSession session) {
        return Map.of("username", session.getAttribute(USER_ATTRIBUTE));
    }
}
