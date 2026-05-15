package com.cloneai.common.security;

import com.cloneai.apikey.ApiKeyRateLimiter;
import com.cloneai.apikey.ApiKeyService;
import com.cloneai.common.exception.ApiException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class PublicApiKeyFilter extends OncePerRequestFilter {

    private final ApiKeyService apiKeyService;
    private final ApiKeyRateLimiter apiKeyRateLimiter;

    public PublicApiKeyFilter(ApiKeyService apiKeyService, ApiKeyRateLimiter apiKeyRateLimiter) {
        this.apiKeyService = apiKeyService;
        this.apiKeyRateLimiter = apiKeyRateLimiter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        try {
            String rawKey = request.getHeader("X-API-KEY");
            BotApiPrincipal principal = apiKeyService.authenticate(rawKey);
            apiKeyRateLimiter.check(principal.apiKeyId(), apiKeyService.requireRateLimit(principal.apiKeyId()));

            var authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_API_CLIENT"))
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (ApiException exception) {
            response.sendError(exception.getStatus().value(), exception.getMessage());
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod());
    }
}
