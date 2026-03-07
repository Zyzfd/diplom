package com.lazydev.provisioning.controller;

import com.lazydev.provisioning.model.ProvisioningCredentialCreateDto;
import com.lazydev.provisioning.model.ProvisioningCredentialDto;
import com.lazydev.provisioning.service.ProvisioningCredentialService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/provisioning/credentials")
@RequiredArgsConstructor
@Log4j2
public class ProvisioningCredentialController {
  private final ProvisioningCredentialService provisioningCredentialService;

  @GetMapping("/")
  public List<ProvisioningCredentialDto> findAll() {
    return provisioningCredentialService.findAll();
  }

  @PostMapping("/")
  public ProvisioningCredentialDto create(
      @RequestBody @Valid ProvisioningCredentialCreateDto request) {
    ProvisioningCredentialDto created = provisioningCredentialService.create(request);
    log.debug("Created provisioning credential with id {}", created.getId());
    return created;
  }

  @PatchMapping("/{id}/enabled")
  public ProvisioningCredentialDto setEnabled(@PathVariable Long id,
      @RequestParam Boolean enabled) {
    ProvisioningCredentialDto updated = provisioningCredentialService
        .setEnabled(id, enabled);
    log.debug("Set provisioning credential [{}] enabled={}", id, enabled);
    return updated;
  }
}
