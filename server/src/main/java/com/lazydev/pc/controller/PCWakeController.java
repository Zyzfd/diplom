package com.lazydev.pc.controller;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCWolAutoSetupJobDto;
import com.lazydev.pc.model.PCUpdateDto;
import com.lazydev.pc.model.PCWolDto;
import com.lazydev.pc.service.PCService;
import com.lazydev.pc.service.WakeOnLanAutoSetupJobService;
import com.lazydev.pc.service.WakeOnLanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/pc")
@RestController
@RequiredArgsConstructor
@Log4j2
public class PCWakeController {
  private final PCService pcService;
  private final WakeOnLanService wakeOnLanService;
  private final WakeOnLanAutoSetupJobService wakeOnLanAutoSetupJobService;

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
  @ResponseStatus(HttpStatus.ACCEPTED)
  public PCWolAutoSetupJobDto autoSetupWol(@PathVariable Long pcId,
      @RequestBody @Valid PCWolDto dto) {
    log.debug("Automatic WOL setup requested for PC: {}", pcId);
    return wakeOnLanAutoSetupJobService.start(pcId, dto);
  }

  @GetMapping("/{pcId}/wol/auto-setup/{jobId}")
  public PCWolAutoSetupJobDto getAutoSetupWol(@PathVariable Long pcId,
      @PathVariable String jobId) {
    log.debug("Get Wake-on-LAN auto setup job for PC: {}, jobId={}", pcId, jobId);
    return wakeOnLanAutoSetupJobService.get(pcId, jobId);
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
