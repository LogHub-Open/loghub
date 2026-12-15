package io.loghub.loghub_api.filter;

import io.loghub.loghub_api.controller.AuthController;
import io.loghub.loghub_api.entity.ApplicationEntity;
import io.loghub.loghub_api.service.ApplicationService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * POST /api/logs: só a chave da aplicação (X-API-KEY). POST /api/auth/login: aberto.
 * Resto de /api/**: só a sessão do admin. UI estática e /health ficam fora.
 */
@Component
public class AuthFilter extends OncePerRequestFilter {

    public static final String APPLICATION_ATTRIBUTE = "loghub.application";
    private static final String API_KEY_HEADER = "X-API-KEY";

    private final ApplicationService applications;

    public AuthFilter(ApplicationService applications) {
        this.applications = applications;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();

        if (uri.equals("/api/logs") && request.getMethod().equals("POST")) {
            String key = request.getHeader(API_KEY_HEADER);
            if (key == null || key.isBlank()) {
                unauthorized(response, "Missing API Key", "Header X-API-KEY is required");
                return;
            }
            Optional<ApplicationEntity> app = applications.findActiveByKey(key);
            if (app.isEmpty()) {
                unauthorized(response, "Invalid API Key", "The provided API Key is not valid");
                return;
            }
            request.setAttribute(APPLICATION_ATTRIBUTE, app.get().getName());
            chain.doFilter(request, response);
            return;
        }

        if (uri.equals("/api/auth/login")) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(AuthController.USER_ATTRIBUTE) == null) {
            unauthorized(response, "Unauthorized", "Login required");
            return;
        }
        chain.doFilter(request, response);
    }

    private static void unauthorized(HttpServletResponse response, String error, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\": \"" + error + "\", \"message\": \"" + message + "\"}");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }
}
