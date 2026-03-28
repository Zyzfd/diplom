package com.lazydev.pc.config;

import com.lazydev.util.async.AsyncExecutors;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WakeOnLanAsyncConfig {
  @Bean("wakeOnLanAutoSetupExecutor")
  public Executor wakeOnLanAutoSetupExecutor(
      @Value("${wol.auto-setup.async.core-pool-size:1}") int corePoolSize,
      @Value("${wol.auto-setup.async.max-pool-size:2}") int maxPoolSize,
      @Value("${wol.auto-setup.async.queue-capacity:16}") int queueCapacity) {
    return AsyncExecutors.newThreadPoolExecutor(
        "wol-setup-", corePoolSize, maxPoolSize, queueCapacity);
  }
}
