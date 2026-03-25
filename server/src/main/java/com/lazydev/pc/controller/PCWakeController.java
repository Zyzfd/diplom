package com.lazydev.pc.controller;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCUpdateDto;
import com.lazydev.pc.model.PCWolAutoSetupResultDto;
import com.lazydev.pc.model.PCWolDto;
import com.lazydev.pc.service.PCService;
import com.lazydev.pc.service.WakeOnLanAutoSetupService;
import com.lazydev.pc.service.WakeOnLanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/pc")
@RestController
@RequiredArgsConstructor
@Log4j2
public class PCWakeController {
  private final PCService pcService;
  private final WakeOnLanService wakeOnLanService;
  private final WakeOnLanAutoSetupService wakeOnLanAutoSetupService;

  @PostMapping("/{pcId}/wake")
  public void wake(@PathVariable Long pcId) {
    PC pc = pcService.findById(pcId);
    wakeOnLanService.wake(pc.getMac(), pc.getBroadcastIp(), pc.getWolPort(), pc.getIp());
    log.debug("Sent WOL packet candidates to PC {} via preferred {}:{} and fallback ip {}", pcId,
        pc.getBroadcastIp(), pc.getWolPort(), pc.getIp());
  }

  @PutMapping("/{pcId}/wol")
  public PC updateWol(@PathVariable Long pcId, @RequestBody @Valid PCWolDto dto) {
    log.debug("Update WOL settings for PC: {}", pcId);
    return pcService.updateWolSettings(pcId, dto.getBroadcastIp(), dto.getWolPort());
  }

  @PostMapping("/{pcId}/wol/auto-setup")
  public PCWolAutoSetupResultDto autoSetupWol(@PathVariable Long pcId,
      @RequestBody @Valid PCWolDto dto) {
    log.debug("Automatic WOL setup requested for PC: {}", pcId);
    return wakeOnLanAutoSetupService.autoConfigure(pcId, dto);
  }

  @PutMapping("/{pcId}")
  public PC updatePc(@PathVariable Long pcId, @RequestBody @Valid PCUpdateDto dto) {
    log.debug("Update PC metadata: {}", pcId);
    return pcService.updateMetadata(pcId, dto.getName(), dto.getPcGroupId(), dto.getPcGroupName());
  }

  @DeleteMapping("/{pcId}")
  public void deletePc(@PathVariable Long pcId) {
    pcService.deletePC(pcId);
    log.debug("Deleted PC: {}", pcId);
  }

  @DeleteMapping("/groups/{groupId}")
  public void deleteGroup(@PathVariable Long groupId) {
    pcService.deleteGroup(groupId);
    log.debug("Deleted PC group: {}", groupId);
  }
}
