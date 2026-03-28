package com.lazydev.remotedesktop.config;

import com.lazydev.util.async.AsyncExecutors;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RemoteDesktopAsyncConfig {
  @Bean("remoteDesktopAutoSetupExecutor")
  public Executor remoteDesktopAutoSetupExecutor(
      @Value("${remote.desktop.auto-setup.async.core-pool-size:2}") int corePoolSize,
      @Value("${remote.desktop.auto-setup.async.max-pool-size:4}") int maxPoolSize,
      @Value("${remote.desktop.auto-setup.async.queue-capacity:32}") int queueCapacity) {
    return AsyncExecutors.newThreadPoolExecutor(
        "remote-setup-", corePoolSize, maxPoolSize, queueCapacity);
  }
}
