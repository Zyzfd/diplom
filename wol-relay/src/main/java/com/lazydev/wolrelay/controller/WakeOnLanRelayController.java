package com.lazydev.wolrelay.controller;

import com.lazydev.wolrelay.model.WakeOnLanRelayRequest;
import com.lazydev.wolrelay.model.WakeOnLanRelayResponse;
import com.lazydev.wolrelay.service.WakeOnLanSender;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/relay")
@RequiredArgsConstructor
@Log4j2
public class WakeOnLanRelayController {

  private final WakeOnLanSender wakeOnLanSender;

  @PostMapping("/wake")
  public WakeOnLanRelayResponse wake(@RequestBody @Valid WakeOnLanRelayRequest request) {
    log.info("WOL relay request received: mac={}, preferredAddress={}, preferredPort={}, fallbackIp={}",
        request.macAddress(), request.preferredAddress(), request.preferredPort(),
        request.fallbackIp());
    WakeOnLanRelayResponse response = wakeOnLanSender.wake(request.macAddress(),
        request.preferredAddress(), request.preferredPort(), request.fallbackIp());
    log.info("WOL relay request completed: mac={}, sentPackets={}, targetCount={}",
        request.macAddress(), response.sentPackets(), response.targets().size());
    return response;
  }
}
