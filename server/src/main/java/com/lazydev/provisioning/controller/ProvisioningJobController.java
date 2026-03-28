package com.lazydev.provisioning.controller;

import com.lazydev.provisioning.model.ProvisioningJobCreateDto;
import com.lazydev.provisioning.model.ProvisioningJobDto;
import com.lazydev.provisioning.model.ProvisioningJobPageDto;
import com.lazydev.provisioning.service.ProvisioningJobService;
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
@RequestMapping("/provisioning/jobs")
@RequiredArgsConstructor
@Log4j2
public class ProvisioningJobController {
  private final ProvisioningJobService provisioningJobService;

  @GetMapping("/")
  public ProvisioningJobPageDto findJobs(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "5") int size) {
    return provisioningJobService.findJobsPage(page, size);
  }

  @GetMapping("/{id}")
  public ProvisioningJobDto findById(@PathVariable Long id) {
    return provisioningJobService.findById(id);
  }

  @PostMapping("/")
  public ProvisioningJobDto start(@RequestBody @Valid ProvisioningJobCreateDto request) {
    ProvisioningJobDto job = provisioningJobService.start(request);
    log.debug("Started provisioning job {}", job.getId());
    return job;
  }

  @DeleteMapping("/{id}")
  public void delete(@PathVariable Long id,
      @RequestParam(defaultValue = "false") boolean force) {
    provisioningJobService.delete(id, force);
    if (force) {
      log.debug("Deleted provisioning job {} with force", id);
      return;
    }
    log.debug("Deleted provisioning job {}", id);
  }
}
