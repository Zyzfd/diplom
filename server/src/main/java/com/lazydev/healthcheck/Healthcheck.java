package com.lazydev.healthcheck;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.service.PCClientRequestService;
import com.lazydev.pc.service.PCService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Log4j2
public class Healthcheck {
  private final PCService pcService;
  private final PCClientRequestService pcClientRequestService;

  @Scheduled(fixedRateString = "${healthcheck.fixed-rate-ms:900000}")
  public void doHealthchecks() {
    List<PC> pcs = pcService.findAllPCs();

    pcs.forEach(pc -> {
      HealthckeckRunnable healthckeckRunnable = new HealthckeckRunnable(pc,
          pcService,
          pcClientRequestService);
      Thread thread = new Thread(healthckeckRunnable);
      log.debug("Send healthcheck for PC: {}", pc);
      thread.start();
    });
  }
}
