package com.lazydev.config;

import jakarta.servlet.MultipartConfigElement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.MultipartConfigFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;

@Configuration
public class MultipartUploadConfig {
  private final DataSize maxUploadSize;

  public MultipartUploadConfig(
      @Value("${software.install.max-upload-size:1024MB}") DataSize maxUploadSize) {
    this.maxUploadSize = maxUploadSize;
  }

  @Bean
  public MultipartConfigElement multipartConfigElement() {
    MultipartConfigFactory factory = new MultipartConfigFactory();
    factory.setMaxFileSize(maxUploadSize);
    factory.setMaxRequestSize(maxUploadSize);
    return factory.createMultipartConfig();
  }
}
