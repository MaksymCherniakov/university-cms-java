package com.university_cms.config;

import com.university_cms.service.user.CurrentUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * While a user has only a one-time password (rule 15, US-11), the only pages that they can open are the page for
 * setting the password, logout and the static files. Everything else redirects to the page for setting the password.
 */
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    public static final String PASSWORD_PATH = "/password";

    private static final List<String> ALLOWED_PREFIXES =
            List.of(PASSWORD_PATH, "/logout", "/css/", "/js/", "/webjars/", "/error");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (mustChangePassword() && !isAllowed(request)) {
            response.sendRedirect(request.getContextPath() + PASSWORD_PATH);
            return;
        }

        chain.doFilter(request, response);

    }

    private static boolean mustChangePassword() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                && authentication.getPrincipal() instanceof CurrentUser currentUser
                && currentUser.isPasswordChangeRequired();

    }

    private static boolean isAllowed(HttpServletRequest request) {

        String path = request.getRequestURI().substring(request.getContextPath().length());

        return ALLOWED_PREFIXES.stream().anyMatch(path::startsWith);

    }

}
