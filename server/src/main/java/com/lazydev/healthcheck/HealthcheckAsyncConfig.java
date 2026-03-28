package com.lazydev.healthcheck;

import com.lazydev.util.async.AsyncExecutors;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HealthcheckAsyncConfig {
  @Bean("healthcheckExecutor")
  public Executor healthcheckExecutor(
      @Value("${healthcheck.async.pool-size:8}") int poolSize) {
    return AsyncExecutors.newThreadPoolExecutor(
        "healthcheck-", poolSize, poolSize, Math.max(poolSize * 4, 16));
  }
}
