package ru.ssau.todo.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.ssau.todo.repository.UserRepository;
import ru.ssau.todo.service.TokenService;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class JwtFilter extends OncePerRequestFilter {

    private static Logger log = LoggerFactory.getLogger(JwtFilter.class);

    private TokenService tokenService;
    private UserRepository userRepository;

    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/users/register"
    );

    public JwtFilter(TokenService tokenService, UserRepository userRepository) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Map<String, Object> payload = tokenService.verifyToken(token);
                Long userId = extractUserId(payload);
                if (userId == null) {
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }

                String username = userRepository.findById(userId)
                        .map(u -> u.getUsername())
                        .orElse(null);
                if (username == null) {
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }

                List<String> roles = extractRoles(payload);
                if (roles == null) {
                    roles = Collections.emptyList();
                }

                List<SimpleGrantedAuthority> authorities = roles.stream()
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toList());

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(username, null, authorities);

                SecurityContextHolder.getContext().setAuthentication(authentication);

            } catch (Exception e) {
                log.warn("Invalid JWT token: {}", e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return PUBLIC_PATHS.contains(path);
    }

    private Long extractUserId(Map<String, Object> payload) {
        Object userIdObj = payload.get("userId");
        if (userIdObj == null) {
            return null;
        }
        if (userIdObj instanceof Number) {
            return ((Number) userIdObj).longValue();
        }
        try {
            return Long.valueOf(userIdObj.toString());
        } catch (NumberFormatException e) {
            log.warn("userId cannot be parsed to Long: {}", userIdObj);
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> extractRoles(Map<String, Object> payload) {
        Object rolesObj = payload.get("roles");
        if (rolesObj instanceof List) {
            List<?> rawList = (List<?>) rolesObj;
            if (rawList.stream().allMatch(item -> item instanceof String)) {
                return (List<String>) rawList;
            }
            log.warn("Roles list contains non-string elements");
        }
        return null;
    }
}
