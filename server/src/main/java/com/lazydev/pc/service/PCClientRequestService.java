package com.lazydev.pc.service;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCClientCommandRequest;
import com.lazydev.pc.model.PCRegisterDto;
import com.lazydev.provisioning.model.ProvisioningJobStatus;
import com.lazydev.provisioning.repository.ProvisioningJobRepository;
import com.lazydev.provisioning.repository.ProvisioningJobSshUpdateInfo;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
@Log4j2
public class PCClientRequestService {
  private static final int LEGACY_GET_COMMAND_URI_LIMIT = 7900;

  private final RestTemplateBuilder restTemplateBuilder;
  private final ProvisioningJobRepository provisioningJobRepository;
  private final PCService pcService;

  public String executeCommand(PC pc, String command, Long userId) {
    return executeWithFallback(pc,
        port -> restTemplate -> executeCommand(restTemplate, pc, port, command, userId));
  }

  public ResponseEntity<PCRegisterDto> fetchHealth(PC pc) {
    return executeWithFallback(pc,
        port -> restTemplate -> restTemplate.getForEntity(
            PCClientEndpointResolver.buildHealthUri(pc, port),
            PCRegisterDto.class));
  }

  List<Integer> resolveCandidatePorts(PC pc) {
    Set<Integer> ports = new LinkedHashSet<>();
    addCandidatePort(ports, PCClientEndpointResolver.resolveClientPort(pc));

    ProvisioningJobSshUpdateInfo provisioningJob = resolveProvisioningJob(pc);
    if (provisioningJob != null) {
      addCandidatePort(ports, provisioningJob.machinePort());
    }

    addCandidatePort(ports, PCClientEndpointResolver.DEFAULT_CLIENT_PORT);
    return List.copyOf(ports);
  }

  protected RestTemplate createRestTemplate() {
    return restTemplateBuilder.build();
  }

  protected String executeCommand(RestTemplate restTemplate, PC pc, int port, String command,
      Long userId) {
    URI commandEndpoint = PCClientEndpointResolver.buildCommandEndpointUri(pc, port);
    try {
      return restTemplate.postForObject(commandEndpoint,
          new PCClientCommandRequest(command, userId), String.class);
    } catch (HttpClientErrorException e) {
      if (supportsLegacyGetFallback(e)) {
        URI legacyUri = PCClientEndpointResolver.buildCommandUri(pc, port, command, userId);
        if (legacyUri.toString().length() > LEGACY_GET_COMMAND_URI_LIMIT) {
          throw new IllegalStateException(
              "ClientMachine on PC " + pc.getId()
                  + " does not support POST /command and the legacy GET command is too long. "
                  + "Update ClientMachine on the target PC.");
        }
        log.info("Falling back to legacy GET /command: pcId={}, name={}, ip={}, port={}",
            pc.getId(), pc.getName(), pc.getIp(), port);
        return restTemplate.getForObject(legacyUri, String.class);
      }
      throw e;
    }
  }

  private <T> T executeWithFallback(PC pc, Function<Integer, ClientCall<T>> callFactory) {
    RestTemplate restTemplate = createRestTemplate();
    ResourceAccessException lastConnectionError = null;
    for (Integer port : resolveCandidatePorts(pc)) {
      try {
        T result = callFactory.apply(port).execute(restTemplate);
        rememberResolvedClientPort(pc, port);
        return result;
      } catch (ResourceAccessException e) {
        lastConnectionError = e;
        log.warn("PC client endpoint unavailable: pcId={}, name={}, ip={}, port={}",
            pc.getId(), pc.getName(), pc.getIp(), port, e);
      }
    }
    if (lastConnectionError != null) {
      throw lastConnectionError;
    }
    throw new IllegalStateException("No candidate client ports available for PC " + pc.getId());
  }

  private void rememberResolvedClientPort(PC pc, Integer port) {
    if (pc == null || pc.getId() == null || port == null) {
      return;
    }
    if (pc.getClientPort() != null && pc.getClientPort().equals(port)) {
      return;
    }
    pc.setClientPort(port);
    pcService.updateClientPort(pc.getId(), port);
  }

  private ProvisioningJobSshUpdateInfo resolveProvisioningJob(PC pc) {
    if (StringUtils.hasText(pc.getIp())) {
      ProvisioningJobSshUpdateInfo matched = findLatestSucceeded(
          provisioningJobRepository.findSshUpdateInfoByTargetHostOrderByCreatedAtDesc(pc.getIp()));
      if (matched != null) {
        return matched;
      }
    }
    if (StringUtils.hasText(pc.getName())) {
      return findLatestSucceeded(
          provisioningJobRepository.findSshUpdateInfoByPcNameIgnoreCaseOrderByCreatedAtDesc(
              pc.getName()));
    }
    return null;
  }

  private ProvisioningJobSshUpdateInfo findLatestSucceeded(List<ProvisioningJobSshUpdateInfo> jobs) {
    if (jobs == null) {
      return null;
    }
    return jobs.stream()
        .filter(job -> job.status() == ProvisioningJobStatus.SUCCEEDED)
        .findFirst()
        .orElse(null);
  }

  private void addCandidatePort(Set<Integer> ports, Integer port) {
    if (port == null || port < 1 || port > 65535) {
      return;
    }
    ports.add(port);
  }

  private boolean supportsLegacyGetFallback(HttpClientErrorException exception) {
    HttpStatus statusCode = HttpStatus.resolve(exception.getStatusCode().value());
    return statusCode == HttpStatus.METHOD_NOT_ALLOWED || statusCode == HttpStatus.NOT_FOUND;
  }

  @FunctionalInterface
  interface ClientCall<T> {
    T execute(RestTemplate restTemplate);
  }
}
