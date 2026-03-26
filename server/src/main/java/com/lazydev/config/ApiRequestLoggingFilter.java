package com.lazydev.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
@Log4j2
public class ApiRequestLoggingFilter extends OncePerRequestFilter {

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String uri = request.getRequestURI();
    return uri.startsWith("/actuator") || "/favicon.ico".equals(uri);
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain)
      throws ServletException, IOException {
    long startedAtNanos = System.nanoTime();
    String method = request.getMethod();
    String uri = request.getRequestURI();
    String remoteAddress = resolveRemoteAddress(request);

    try {
      filterChain.doFilter(request, response);
    } finally {
      long durationMs = (System.nanoTime() - startedAtNanos) / 1_000_000L;
      int status = response.getStatus();
      String message = String.format(
          "HTTP %s %s -> %d, duration=%dms, remote=%s%s",
          method,
          uri,
          status,
          durationMs,
          remoteAddress,
          request.isAsyncStarted() ? ", async=true" : "");
      if (status >= 500) {
        log.error(message);
      } else if (status >= 400) {
        log.warn(message);
      } else {
        log.info(message);
      }
    }
  }

  private String resolveRemoteAddress(HttpServletRequest request) {
    String forwardedFor = request.getHeader("X-Forwarded-For");
    if (StringUtils.hasText(forwardedFor)) {
      return forwardedFor.split(",")[0].trim();
    }
    return request.getRemoteAddr();
  }
}
