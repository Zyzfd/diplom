package com.lazydev.pc.controller;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCWolDto;
import com.lazydev.pc.service.PCService;
import com.lazydev.pc.service.WakeOnLanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
@RequestMapping("/pc")
@RestController
@RequiredArgsConstructor
@Log4j2
public class PCWakeController {
  private final PCService pcService;
  private final WakeOnLanService wakeOnLanService;

  @PostMapping("/{pcId}/wake")
  public void wake(@PathVariable Long pcId) {
    PC pc = pcService.findById(pcId);
    String broadcastIp = pc.getBroadcastIp() != null ? pc.getBroadcastIp() : "255.255.255.255";
    Integer wolPort = pc.getWolPort() != null ? pc.getWolPort() : 9;
    wakeOnLanService.wake(pc.getMac(), broadcastIp, wolPort);
    log.debug("Sent WOL packet to PC {} via {}:{}", pcId, broadcastIp, wolPort);
  }

  @PutMapping("/{pcId}/wol")
  public PC updateWol(@PathVariable Long pcId, @RequestBody @Valid PCWolDto dto) {
    log.debug("Update WOL settings for PC: {}", pcId);
    return pcService.updateWolSettings(pcId, dto.getBroadcastIp(), dto.getWolPort());
  }

  @DeleteMapping("/{pcId}")
  public void deletePc(@PathVariable Long pcId) {
    pcService.deletePC(pcId);
    log.debug("Deleted PC: {}", pcId);
  }
}
