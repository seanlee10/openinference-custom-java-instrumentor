package com.example.openinference.autoconfigure;

import com.example.openinference.core.TraceContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Clears {@link TraceContext} after every HTTP request so per-request
 * attributes (session.id, user.id, ...) never leak across requests on
 * pooled servlet threads. Registered automatically in servlet apps.
 *
 * Populate the context in your own filter/interceptor that runs after
 * authentication, e.g.:
 *
 * <pre>{@code
 * TraceContext.userId(principal.getName());
 * TraceContext.sessionId(request.getSession().getId());
 * }</pre>
 */
public class TraceContextCleanupFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            filterChain.doFilter(request, response);
        } finally {
            TraceContext.clear();
        }
    }
}
