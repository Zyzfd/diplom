package com.lazydev.healthcheck;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegisterDto;
import com.lazydev.pc.service.PCClientRequestService;
import com.lazydev.pc.service.PCService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;

@RequiredArgsConstructor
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
        System.err.println(
            "Unexpected HTTP status: " + responseEntity.getStatusCode());
        pcService.unregister(pc.getId());
      }
    } catch (HttpClientErrorException e) {
      if (e.getStatusCode().is4xxClientError()) {
        System.err.println(
            "Client error: " + e.getStatusCode() + " - " + e.getStatusText());
        System.err.println("Response Body: " + e.getResponseBodyAsString());
      } else {
        System.err.println("Unexpected HTTP status: " + e.getStatusCode());
      }
      pcService.unregister(pc.getId());
    } catch (Exception e) {
      System.err.println("An error occurred: " + e.getMessage());
      pcService.unregister(pc.getId());
    }
  }
}
