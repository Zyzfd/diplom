package com.lazydev.remotedesktop.controller;

import com.lazydev.remotedesktop.model.RemoteDesktopLaunchDto;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupRequestDto;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupJobDto;
import com.lazydev.remotedesktop.model.RemoteDesktopSettingsDto;
import com.lazydev.remotedesktop.model.RemoteDesktopSettingsUpdateDto;
import com.lazydev.remotedesktop.service.RemoteDesktopAutoSetupJobService;
import com.lazydev.remotedesktop.service.RemoteDesktopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pc")
@RequiredArgsConstructor
@Log4j2
public class RemoteDesktopController {
  private final RemoteDesktopService remoteDesktopService;
  private final RemoteDesktopAutoSetupJobService remoteDesktopAutoSetupJobService;

  @GetMapping("/{pcId}/remote-desktop")
  public RemoteDesktopSettingsDto getSettings(@PathVariable Long pcId) {
    log.debug("Get remote desktop settings for PC: {}", pcId);
    return remoteDesktopService.getSettings(pcId);
  }

  @PutMapping("/{pcId}/remote-desktop")
  public RemoteDesktopSettingsDto updateSettings(@PathVariable Long pcId,
      @RequestBody @Valid RemoteDesktopSettingsUpdateDto request) {
    log.debug("Update remote desktop settings for PC: {}", pcId);
    return remoteDesktopService.updateSettings(pcId, request);
  }

  @PostMapping("/{pcId}/remote-desktop/session")
  public RemoteDesktopLaunchDto createLaunch(@PathVariable Long pcId) {
    log.debug("Create remote desktop launch for PC: {}", pcId);
    return remoteDesktopService.createLaunch(pcId);
  }

  @PostMapping("/{pcId}/remote-desktop/auto-setup")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public RemoteDesktopAutoSetupJobDto autoSetup(@PathVariable Long pcId,
      @RequestBody @Valid RemoteDesktopAutoSetupRequestDto request) {
    log.debug("Queue remote desktop auto setup for PC: {}", pcId);
    return remoteDesktopAutoSetupJobService.start(pcId, request);
  }

  @GetMapping("/{pcId}/remote-desktop/auto-setup/{jobId}")
  public RemoteDesktopAutoSetupJobDto getAutoSetupJob(@PathVariable Long pcId,
      @PathVariable String jobId) {
    log.debug("Get remote desktop auto setup job for PC: {}, jobId={}", pcId, jobId);
    return remoteDesktopAutoSetupJobService.get(pcId, jobId);
  }
}
