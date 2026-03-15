package com.lazydev.pc.service;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCClientUpdateStatusDto;
import com.lazydev.provisioning.model.ProvisioningTargetOs;
import com.lazydev.provisioning.service.ProvisioningJobService;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class ClientUpdateService {
  private final PCService pcService;
  private final ProvisioningJobService provisioningJobService;
  private final RestTemplateBuilder restTemplateBuilder;

  public PCClientUpdateStatusDto getStatus(Long pcId) {
    PC pc = pcService.findById(pcId);
    ProvisioningTargetOs targetOs = resolveTargetOs(pc.getOs());
    ProvisioningJobService.LatestClientRelease latestRelease = provisioningJobService
        .resolveLatestClientRelease(targetOs);
    String currentVersion = provisioningJobService.normalizeClientVersion(pc.getClientVersion());
    String latestVersion = provisioningJobService.normalizeClientVersion(latestRelease.version());
    boolean updateAvailable = !StringUtils.hasText(currentVersion)
        || !Objects.equals(currentVersion, latestVersion);
    return new PCClientUpdateStatusDto(
        pc.getId(),
        currentVersion,
        latestVersion,
        updateAvailable,
        latestRelease.downloadUrl(),
        null);
  }

  public PCClientUpdateStatusDto triggerUpdate(Long pcId) {
    PC pc = pcService.findById(pcId);
    PCClientUpdateStatusDto status = getStatus(pcId);
    if (!Boolean.TRUE.equals(status.getUpdateAvailable())) {
      status.setMessage("ClientMachine is already up to date");
      return status;
    }
    if (!StringUtils.hasText(status.getDownloadUrl())) {
      throw new ClientUpdateException("Latest ClientMachine download URL is empty");
    }

    String command = buildInternalUpdateCommand(status.getDownloadUrl());
    String url = "http://" + pc.getIp() + ":9876/command?cmd={command}";
    RestTemplate restTemplate = restTemplateBuilder.build();
    try {
      String response = restTemplate.getForObject(url, String.class, command);
      status.setMessage(response);
    } catch (RestClientResponseException e) {
      String body = StringUtils.hasText(e.getResponseBodyAsString())
          ? e.getResponseBodyAsString()
          : e.getStatusText();
      throw new ClientUpdateException(
          "Client update trigger failed: HTTP " + e.getRawStatusCode() + " " + body, e);
    } catch (RestClientException e) {
      throw new ClientUpdateException("Client update trigger failed: " + e.getMessage(), e);
    }
    return status;
  }

  private ProvisioningTargetOs resolveTargetOs(String osName) {
    if (StringUtils.hasText(osName) && osName.toLowerCase().contains("windows")) {
      return ProvisioningTargetOs.WINDOWS;
    }
    return ProvisioningTargetOs.LINUX;
  }

  private String buildInternalUpdateCommand(String downloadUrl) {
    String encodedUrl = Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(downloadUrl.getBytes(StandardCharsets.UTF_8));
    return "__client_self_update__ " + encodedUrl;
  }
}
