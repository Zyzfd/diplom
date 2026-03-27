package com.lazydev.healthcheck;

import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class HealthcheckAsyncConfig {
  @Bean("healthcheckExecutor")
  public Executor healthcheckExecutor(
      @Value("${healthcheck.async.pool-size:8}") int poolSize) {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setThreadNamePrefix("healthcheck-");
    executor.setCorePoolSize(poolSize);
    executor.setMaxPoolSize(poolSize);
    executor.setQueueCapacity(Math.max(poolSize * 4, 16));
    executor.initialize();
    return executor;
  }
}
