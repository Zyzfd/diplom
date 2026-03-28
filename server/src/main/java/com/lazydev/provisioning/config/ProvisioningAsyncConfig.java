package com.lazydev.provisioning.config;

import com.lazydev.util.async.AsyncExecutors;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync
public class ProvisioningAsyncConfig {
  @Bean(name = "provisioningExecutor")
  public Executor provisioningExecutor(
      @Value("${provisioning.async.core-pool-size:4}") int corePoolSize,
      @Value("${provisioning.async.max-pool-size:8}") int maxPoolSize,
      @Value("${provisioning.async.queue-capacity:100}") int queueCapacity) {
    return AsyncExecutors.newThreadPoolExecutor(
        "prov-", corePoolSize, maxPoolSize, queueCapacity);
  }
}
