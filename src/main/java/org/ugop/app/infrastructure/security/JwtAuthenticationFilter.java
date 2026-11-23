package org.ugop.app.infrastructure.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.ugop.app.infrastructure.persistence.UserEntity;
import org.ugop.app.infrastructure.persistence.UserRepository;

import java.io.IOException;
import java.util.List;

@RequiredArgsConstructor
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final ObjectProvider<JwtService> jwtServiceProvider;
    private final ObjectProvider<UserRepository> userRepositoryProvider;
    private final ObjectProvider<AuthenticationEntryPoint> authenticationEntryPointProvider;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authorizationHeader) || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String token = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
            if (!StringUtils.hasText(token)) {
                throw new BadCredentialsException("Bearer token is empty.");
            }

            JwtService jwtService = jwtServiceProvider.getIfAvailable();
            UserRepository userRepository = userRepositoryProvider.getIfAvailable();
            if (jwtService == null || userRepository == null) {
                throw new BadCredentialsException("JWT authentication is not configured.");
            }

            String email = jwtService.extractUsername(token);
            UserEntity user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new BadCredentialsException("Bearer token is invalid."));
            if (!user.isEnabled()) {
                throw new DisabledException("Account is disabled.");
            }

            var authentication = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                    email,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
            );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException | IllegalArgumentException | AuthenticationException exception) {
            SecurityContextHolder.clearContext();
            authenticationEntryPointProvider.getIfAvailable(
                            () -> new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                    .commence(
                    request,
                    response,
                    new BadCredentialsException("Bearer token is invalid.", exception)
            );
            return;
        }

        filterChain.doFilter(request, response);
    }
}
