package com.lazydev.pc.controller;

import com.lazydev.pc.model.PCClientUpdateStatusDto;
import com.lazydev.pc.service.ClientUpdateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/pc")
@RestController
@RequiredArgsConstructor
@Log4j2
public class PCClientUpdateController {
  private final ClientUpdateService clientUpdateService;

  @GetMapping("/{pcId}/client-update")
  public PCClientUpdateStatusDto getStatus(@PathVariable Long pcId) {
    log.debug("Get client update status for PC {}", pcId);
    return clientUpdateService.getStatus(pcId);
  }

  @PostMapping("/{pcId}/client-update")
  public PCClientUpdateStatusDto triggerUpdate(@PathVariable Long pcId) {
    log.debug("Trigger client update for PC {}", pcId);
    return clientUpdateService.triggerUpdate(pcId);
  }
}
