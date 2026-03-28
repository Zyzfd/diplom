package com.lazydev.softwareinstall.controller;

import com.lazydev.softwareinstall.model.SoftwareInstallJobCreateDto;
import com.lazydev.softwareinstall.model.SoftwareInstallJobDto;
import com.lazydev.softwareinstall.model.SoftwareInstallJobPageDto;
import com.lazydev.softwareinstall.service.SoftwareInstallJobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/software-install/jobs")
@RequiredArgsConstructor
@Log4j2
public class SoftwareInstallJobController {
  private final SoftwareInstallJobService softwareInstallJobService;

  @PostMapping
  public SoftwareInstallJobDto start(@Valid @RequestBody SoftwareInstallJobCreateDto request) {
    log.debug("Start software install job for package {}", request.getPackageId());
    return softwareInstallJobService.start(request);
  }

  @DeleteMapping("/{jobId}")
  public void delete(@PathVariable Long jobId,
      @RequestParam(defaultValue = "false") boolean force) {
    softwareInstallJobService.delete(jobId, force);
    if (force) {
      log.debug("Deleted software install job {} with force", jobId);
      return;
    }
    log.debug("Deleted software install job {}", jobId);
  }

  @GetMapping
  public SoftwareInstallJobPageDto findJobs(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    return softwareInstallJobService.findJobsPage(page, size);
  }

  @GetMapping("/{jobId}")
  public SoftwareInstallJobDto findById(@PathVariable Long jobId) {
    return softwareInstallJobService.findById(jobId);
  }
}
