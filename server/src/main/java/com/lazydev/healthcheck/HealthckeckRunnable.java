package com.lazydev.healthcheck;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegisterDto;
import com.lazydev.pc.service.PCClientRequestService;
import com.lazydev.pc.service.PCService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;

@RequiredArgsConstructor
@Log4j2
public class HealthckeckRunnable implements Runnable {
  private final PC pc;
  private final PCService pcService;
  private final PCClientRequestService pcClientRequestService;

  public void run() {
    try {
      ResponseEntity<PCRegisterDto> responseEntity = pcClientRequestService.fetchHealth(pc);

      if (responseEntity.getStatusCode().is2xxSuccessful()) {
        PCRegisterDto pcRegisterDto = responseEntity.getBody();
        pcService.register(pcRegisterDto);
      } else {
        log.warn("Unexpected healthcheck status: pcId={}, status={}",
            pc.getId(), responseEntity.getStatusCode());
        pcService.unregister(pc.getId());
      }
    } catch (HttpClientErrorException e) {
      if (e.getStatusCode().is4xxClientError()) {
        log.warn("Healthcheck client error: pcId={}, status={}, body={}",
            pc.getId(), e.getStatusCode(), e.getResponseBodyAsString());
      } else {
        log.warn("Unexpected healthcheck HTTP status: pcId={}, status={}",
            pc.getId(), e.getStatusCode());
      }
      pcService.unregister(pc.getId());
    } catch (Exception e) {
      log.warn("Healthcheck failed: pcId={}", pc.getId(), e);
      pcService.unregister(pc.getId());
    }
  }
}
