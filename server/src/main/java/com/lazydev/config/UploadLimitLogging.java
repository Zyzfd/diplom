package com.lazydev.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
@Log4j2
@RequiredArgsConstructor
public class UploadLimitLogging {
  private final Environment environment;

  @EventListener(ApplicationReadyEvent.class)
  public void logEffectiveUploadLimits() {
    log.info(
        "Upload limits configured: software.install.max-upload-size={}, multipart.max-file-size={}, multipart.max-request-size={}, tomcat.max-http-form-post-size={}, tomcat.max-swallow-size={}",
        environment.getProperty("software.install.max-upload-size"),
        environment.getProperty("spring.servlet.multipart.max-file-size"),
        environment.getProperty("spring.servlet.multipart.max-request-size"),
        environment.getProperty("server.tomcat.max-http-form-post-size"),
        environment.getProperty("server.tomcat.max-swallow-size"));
  }
}
