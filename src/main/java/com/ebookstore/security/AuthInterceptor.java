package com.ebookstore.security;

import com.ebookstore.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Requires a valid bearer token on every /api request except auth and public catalogue reads. */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    public static final String USER_ID_ATTR = "userId";

    private final TokenService tokens;

    public AuthInterceptor(TokenService tokens) {
        this.tokens = tokens;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if (HttpMethod.OPTIONS.matches(req.getMethod())) return true;
        String path = req.getRequestURI();
        boolean isGet = HttpMethod.GET.matches(req.getMethod());
        boolean isPublic = path.startsWith("/api/auth/")
                || (isGet && (path.startsWith("/api/products") || path.equals("/api/categories")
                              || path.equals("/api/brands")));
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            req.setAttribute(USER_ID_ATTR, tokens.verify(header.substring(7).trim()));
        } else if (!isPublic) {
            throw ApiException.unauthorized("Authentication required");
        }
        return true;
    }
}
