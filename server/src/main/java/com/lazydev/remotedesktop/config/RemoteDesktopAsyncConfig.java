package com.lazydev.remotedesktop.config;

import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class RemoteDesktopAsyncConfig {
  @Bean("remoteDesktopAutoSetupExecutor")
  public Executor remoteDesktopAutoSetupExecutor(
      @Value("${remote.desktop.auto-setup.async.core-pool-size:2}") int corePoolSize,
      @Value("${remote.desktop.auto-setup.async.max-pool-size:4}") int maxPoolSize,
      @Value("${remote.desktop.auto-setup.async.queue-capacity:32}") int queueCapacity) {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setThreadNamePrefix("remote-setup-");
    executor.setCorePoolSize(corePoolSize);
    executor.setMaxPoolSize(maxPoolSize);
    executor.setQueueCapacity(queueCapacity);
    executor.initialize();
    return executor;
  }
}
