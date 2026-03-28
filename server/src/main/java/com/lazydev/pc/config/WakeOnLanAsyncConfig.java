package com.lazydev.pc.config;

import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class WakeOnLanAsyncConfig {
  @Bean("wakeOnLanAutoSetupExecutor")
  public Executor wakeOnLanAutoSetupExecutor(
      @Value("${wol.auto-setup.async.core-pool-size:1}") int corePoolSize,
      @Value("${wol.auto-setup.async.max-pool-size:2}") int maxPoolSize,
      @Value("${wol.auto-setup.async.queue-capacity:16}") int queueCapacity) {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setThreadNamePrefix("wol-setup-");
    executor.setCorePoolSize(corePoolSize);
    executor.setMaxPoolSize(maxPoolSize);
    executor.setQueueCapacity(queueCapacity);
    executor.initialize();
    return executor;
  }
}
