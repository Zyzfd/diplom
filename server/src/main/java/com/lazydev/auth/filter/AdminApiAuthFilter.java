package com.lazydev.auth.filter;

import com.lazydev.auth.model.AuthenticatedUser;
import com.lazydev.auth.service.AuthTokenService;
import com.lazydev.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@Log4j2
public class AdminApiAuthFilter extends OncePerRequestFilter {
  public static final String AUTHENTICATED_USER_ATTRIBUTE = "authenticatedUser";
  private static final Pattern ARCHIVE_DOWNLOAD_PATH = Pattern
      .compile("^/software-packages/[^/]+/archive/?$");

  private final AuthTokenService authTokenService;
  private final UserRepository userRepository;

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    if (isAnonymousAllowed(request)) {
      filterChain.doFilter(request, response);
      return;
    }

    String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
      writeUnauthorized(response, "Authentication required");
      return;
    }

    try {
      AuthenticatedUser authenticatedUser = authTokenService
          .verifyToken(authorization.substring("Bearer ".length()).trim());
      request.setAttribute(AUTHENTICATED_USER_ATTRIBUTE, authenticatedUser);
      filterChain.doFilter(request, response);
    } catch (IllegalArgumentException e) {
      log.warn("Rejected request due to invalid auth token: method={}, uri={}",
          request.getMethod(), request.getRequestURI());
      writeUnauthorized(response, "Invalid or expired authentication token");
    }
  }

  private boolean isAnonymousAllowed(HttpServletRequest request) {
    String uri = request.getRequestURI();
    String method = request.getMethod();
    if (HttpMethod.OPTIONS.matches(method)) {
      return true;
    }
    if (!StringUtils.hasText(uri)) {
      return false;
    }
    if (uri.startsWith("/actuator")
        || uri.startsWith("/v3/api-docs")
        || uri.startsWith("/swagger-ui")
        || "/swagger-ui.html".equals(uri)
        || "/favicon.ico".equals(uri)
        || "/error".equals(uri)) {
      return true;
    }
    if (uri.startsWith("/registration")) {
      return true;
    }
    if (HttpMethod.POST.matches(method) && "/user/login".equals(uri)) {
      return true;
    }
    if (HttpMethod.POST.matches(method) && "/user/create".equals(uri)
        && userRepository.count() == 0) {
      return true;
    }
    return HttpMethod.GET.matches(method) && ARCHIVE_DOWNLOAD_PATH.matcher(uri).matches();
  }

  private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    response.setContentType(MediaType.TEXT_PLAIN_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.getWriter().write(message);
  }
}
