package com.lazydev.healthcheck;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.service.PCClientRequestService;
import com.lazydev.pc.service.PCService;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Log4j2
public class Healthcheck {
  private final PCService pcService;
  private final PCClientRequestService pcClientRequestService;
  @Qualifier("healthcheckExecutor")
  private final Executor healthcheckExecutor;
  private final AtomicBoolean running = new AtomicBoolean(false);

  @Scheduled(fixedRateString = "${healthcheck.fixed-rate-ms:900000}")
  public void doHealthchecks() {
    if (!running.compareAndSet(false, true)) {
      log.warn("Skip healthcheck round because previous round is still running");
      return;
    }
    try {
      List<PC> pcs = pcService.findAllPCs();
      CompletableFuture<?>[] tasks = pcs.stream()
          .map(pc -> CompletableFuture.runAsync(() -> {
            log.debug("Send healthcheck for PC: {}", pc);
            new HealthckeckRunnable(pc, pcService, pcClientRequestService).run();
          }, healthcheckExecutor))
          .toArray(CompletableFuture[]::new);
      CompletableFuture.allOf(tasks).join();
    } finally {
      running.set(false);
    }
  }
}
