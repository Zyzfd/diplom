package com.lazydev.provisioning.config;

import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
public class ProvisioningAsyncConfig {
  @Bean(name = "provisioningExecutor")
  public Executor provisioningExecutor(
      @Value("${provisioning.async.core-pool-size:4}") int corePoolSize,
      @Value("${provisioning.async.max-pool-size:8}") int maxPoolSize,
      @Value("${provisioning.async.queue-capacity:100}") int queueCapacity) {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(corePoolSize);
    executor.setMaxPoolSize(maxPoolSize);
    executor.setQueueCapacity(queueCapacity);
    executor.setThreadNamePrefix("prov-");
    executor.initialize();
    return executor;
  }
}
