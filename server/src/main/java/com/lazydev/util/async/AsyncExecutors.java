package com.lazydev.util.async;

import java.util.concurrent.Executor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

public final class AsyncExecutors {
  private AsyncExecutors() {
  }

  public static Executor newThreadPoolExecutor(
      String threadNamePrefix,
      int corePoolSize,
      int maxPoolSize,
      int queueCapacity) {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setThreadNamePrefix(threadNamePrefix);
    executor.setCorePoolSize(corePoolSize);
    executor.setMaxPoolSize(maxPoolSize);
    executor.setQueueCapacity(queueCapacity);
    executor.initialize();
    return executor;
  }
}
