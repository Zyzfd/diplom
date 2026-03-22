package com.lazydev.softwareinstall.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.repository.PCGroupRepository;
import com.lazydev.pc.service.PCService;
import com.lazydev.softwareinstall.model.SoftwareInstallJob;
import com.lazydev.softwareinstall.model.SoftwareInstallJobCreateDto;
import com.lazydev.softwareinstall.model.SoftwareInstallJobDto;
import com.lazydev.softwareinstall.model.SoftwareInstallStatus;
import com.lazydev.softwareinstall.model.SoftwareInstallTargetJob;
import com.lazydev.softwareinstall.model.SoftwareInstallTargetJobDto;
import com.lazydev.softwareinstall.model.SoftwarePackage;
import com.lazydev.softwareinstall.model.SoftwarePackageDto;
import com.lazydev.softwareinstall.model.SoftwarePackageType;
import com.lazydev.softwareinstall.repository.SoftwareInstallJobRepository;
import com.lazydev.softwareinstall.repository.SoftwareInstallTargetJobRepository;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
@Log4j2
public class SoftwareInstallJobService {
  private final SoftwareInstallJobRepository softwareInstallJobRepository;
  private final SoftwareInstallTargetJobRepository softwareInstallTargetJobRepository;
  private final SoftwarePackageService softwarePackageService;
  private final PCService pcService;
  private final PCGroupRepository pcGroupRepository;
  private final RestTemplateBuilder restTemplateBuilder;
  private final ObjectMapper objectMapper;
  private final Executor executor;
  private final Set<Long> cancelledJobIds = ConcurrentHashMap.newKeySet();

  public SoftwareInstallJobService(
      SoftwareInstallJobRepository softwareInstallJobRepository,
      SoftwareInstallTargetJobRepository softwareInstallTargetJobRepository,
      SoftwarePackageService softwarePackageService,
      PCService pcService,
      PCGroupRepository pcGroupRepository,
      RestTemplateBuilder restTemplateBuilder,
      ObjectMapper objectMapper,
      @Qualifier("provisioningExecutor") Executor executor) {
    this.softwareInstallJobRepository = softwareInstallJobRepository;
    this.softwareInstallTargetJobRepository = softwareInstallTargetJobRepository;
    this.softwarePackageService = softwarePackageService;
    this.pcService = pcService;
    this.pcGroupRepository = pcGroupRepository;
    this.restTemplateBuilder = restTemplateBuilder;
    this.objectMapper = objectMapper;
    this.executor = executor;
  }

  @Transactional
  public SoftwareInstallJobDto start(SoftwareInstallJobCreateDto request) {
    SoftwarePackage softwarePackage = softwarePackageService.findEntityById(request.getPackageId());
    List<PC> targets = resolveTargetPcs(request);
    if (targets.isEmpty()) {
      throw new IllegalArgumentException("No target PCs were selected");
    }
    if (softwarePackage.getType() == SoftwarePackageType.WINDOWS_ARCHIVE_MSI
        && !StringUtils.hasText(request.getServerUrl())) {
      throw new IllegalArgumentException("serverUrl is required for Windows archive installs");
    }

    SoftwareInstallJob job = new SoftwareInstallJob();
    job.setSoftwarePackage(softwarePackage);
    job.setStatus(SoftwareInstallStatus.PENDING);
    job.setStatusMessage("Queued");
    job.setServerUrl(StringUtils.hasText(request.getServerUrl()) ? request.getServerUrl().trim() : null);
    job.setCreatedAt(new Date());
    job.setExecutionLog("");
    job = softwareInstallJobRepository.save(job);

    List<SoftwareInstallTargetJob> targetJobs = new ArrayList<>();
    for (PC pc : targets) {
      SoftwareInstallTargetJob targetJob = new SoftwareInstallTargetJob();
      targetJob.setJob(job);
      targetJob.setPc(pc);
      targetJob.setStatus(SoftwareInstallStatus.PENDING);
      targetJob.setStatusMessage("Queued");
      targetJob.setExecutionLog("");
      targetJobs.add(targetJob);
    }
    softwareInstallTargetJobRepository.saveAll(targetJobs);

    Long jobId = job.getId();
    scheduleExecution(jobId);
    return findById(jobId);
  }

  @Transactional(readOnly = true)
  public List<SoftwareInstallJobDto> findLastJobs() {
    return softwareInstallJobRepository.findTop50ByOrderByCreatedAtDesc().stream()
        .map(this::toDto)
        .toList();
  }

  @Transactional(readOnly = true)
  public SoftwareInstallJobDto findById(Long id) {
    return toDto(findEntityById(id));
  }

  @Transactional
  public void delete(Long id) {
    delete(id, false);
  }

  @Transactional
  public void delete(Long id, boolean force) {
    SoftwareInstallJob job = findEntityById(id);
    boolean isActive = job.getStatus() == SoftwareInstallStatus.PENDING
        || job.getStatus() == SoftwareInstallStatus.RUNNING;
    if (isActive && !force) {
      throw new SoftwareInstallException(
          "Cannot delete active software install job #" + id + " with status " + job.getStatus());
    }
    if (isActive) {
      cancelledJobIds.add(id);
    }
    softwareInstallJobRepository.delete(job);
  }

  public SoftwareInstallJob findEntityById(Long id) {
    return softwareInstallJobRepository.findById(id)
        .orElseThrow(() -> new SoftwareInstallJobNotFoundException(id));
  }

  void scheduleExecution(Long jobId) {
    Runnable task = () -> execute(jobId);
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(
          new TransactionSynchronization() {
            @Override
            public void afterCommit() {
              executor.execute(task);
            }
          });
      return;
    }
    executor.execute(task);
  }

  public void execute(Long jobId) {
    SoftwareInstallJob job;
    try {
      job = findEntityById(jobId);
    } catch (SoftwareInstallJobNotFoundException e) {
      cancelledJobIds.remove(jobId);
      return;
    }
    StringBuilder logBuilder = new StringBuilder(
        StringUtils.hasText(job.getExecutionLog()) ? job.getExecutionLog() : "");
    try {
      ensureNotCancelled(jobId, "Software install job cancelled before start");
      job.setStatus(SoftwareInstallStatus.RUNNING);
      job.setStatusMessage("Running");
      job.setStartedAt(new Date());
      appendLog(logBuilder, "Software install job started: package=" + job.getSoftwarePackage().getName());
      save(job, logBuilder);

      List<SoftwareInstallTargetJob> targets = softwareInstallTargetJobRepository.findByJobIdOrderById(jobId);
      for (SoftwareInstallTargetJob target : targets) {
        ensureNotCancelled(jobId, "Software install job cancelled during execution");
        executeTarget(job, target, logBuilder);
      }
      ensureNotCancelled(jobId, "Software install job cancelled before finalization");
      updateJobFinalStatus(job, targets, logBuilder);
    } catch (SoftwareInstallJobCancelledException e) {
      log.info("Software install job {} cancelled/deleted", jobId);
    } catch (Exception e) {
      if (!isCancelledOrDeleted(jobId)) {
        job.setStatus(SoftwareInstallStatus.FAILED);
        job.setStatusMessage(cut(e.getMessage(), 512));
        appendLog(logBuilder, "Job failed: " + e.getMessage());
        log.error("Software install job {} failed", jobId, e);
      }
    } finally {
      if (!isCancelledOrDeleted(jobId)) {
        job.setFinishedAt(new Date());
        save(job, logBuilder);
      }
      cancelledJobIds.remove(jobId);
    }
  }

  private void executeTarget(SoftwareInstallJob job, SoftwareInstallTargetJob target,
      StringBuilder jobLogBuilder) {
    ensureNotCancelled(job.getId(), "Software install job cancelled before target execution");
    PC pc = pcService.findById(target.getPc().getId());
    target.setStartedAt(new Date());
    if (!Boolean.TRUE.equals(pc.getAlive())) {
      target.setStatus(SoftwareInstallStatus.SKIPPED);
      target.setStatusMessage("PC is offline");
      target.setFinishedAt(new Date());
      target.setExecutionLog("Skipped because PC is offline");
      saveTarget(job.getId(), target);
      appendLog(jobLogBuilder, "PC " + pc.getName() + " skipped: offline");
      return;
    }

    SoftwarePackageDto softwarePackage = softwarePackageService.toDto(job.getSoftwarePackage());
    try {
      String command = buildInstallCommand(job, pc, softwarePackage);
      String result = executePcCommand(pc, command);
      target.setStatus(SoftwareInstallStatus.SUCCEEDED);
      target.setStatusMessage("Install completed");
      target.setExecutionLog(cut(result, 20000));
      appendLog(jobLogBuilder, "PC " + pc.getName() + " install finished");
    } catch (UnsupportedOperationException e) {
      target.setStatus(SoftwareInstallStatus.SKIPPED);
      target.setStatusMessage(cut(e.getMessage(), 512));
      target.setExecutionLog(cut(e.getMessage(), 20000));
      appendLog(jobLogBuilder, "PC " + pc.getName() + " skipped: " + e.getMessage());
    } catch (Exception e) {
      target.setStatus(SoftwareInstallStatus.FAILED);
      target.setStatusMessage(cut(e.getMessage(), 512));
      target.setExecutionLog(cut(e.getMessage(), 20000));
      appendLog(jobLogBuilder, "PC " + pc.getName() + " failed: " + e.getMessage());
    }
    target.setFinishedAt(new Date());
    saveTarget(job.getId(), target);
  }

  private void updateJobFinalStatus(SoftwareInstallJob job,
      List<SoftwareInstallTargetJob> targets, StringBuilder logBuilder) {
    long succeeded = targets.stream().filter(t -> t.getStatus() == SoftwareInstallStatus.SUCCEEDED).count();
    long failed = targets.stream().filter(t -> t.getStatus() == SoftwareInstallStatus.FAILED).count();
    long skipped = targets.stream().filter(t -> t.getStatus() == SoftwareInstallStatus.SKIPPED).count();

    if (failed > 0 && succeeded > 0) {
      job.setStatus(SoftwareInstallStatus.PARTIAL);
      job.setStatusMessage("Completed with partial success");
    } else if (failed > 0) {
      job.setStatus(SoftwareInstallStatus.FAILED);
      job.setStatusMessage("All target installs failed");
    } else if (succeeded > 0) {
      job.setStatus(SoftwareInstallStatus.SUCCEEDED);
      job.setStatusMessage(skipped > 0 ? "Completed with skipped targets" : "Completed");
    } else {
      job.setStatus(SoftwareInstallStatus.SKIPPED);
      job.setStatusMessage("No compatible online targets");
    }
    appendLog(logBuilder,
        "Summary: succeeded=" + succeeded + ", failed=" + failed + ", skipped=" + skipped);
  }

  private String buildInstallCommand(SoftwareInstallJob job, PC pc, SoftwarePackageDto softwarePackage)
      throws Exception {
    return switch (softwarePackage.getType()) {
    case WINDOWS_ARCHIVE_MSI -> buildWindowsArchiveCommand(job, pc, softwarePackage);
    case WINDOWS_WINGET -> buildWingetCommand(pc, softwarePackage);
    case LINUX_REPOSITORY -> buildLinuxRepositoryCommand(pc, softwarePackage);
    };
  }

  private String buildWindowsArchiveCommand(SoftwareInstallJob job, PC pc,
      SoftwarePackageDto softwarePackage) throws Exception {
    if (!pc.getOs().toLowerCase().contains("windows")) {
      throw new UnsupportedOperationException("Package is only supported on Windows PCs");
    }
    if (!StringUtils.hasText(softwarePackage.getSelectedMsiPath())) {
      throw new IllegalArgumentException("Windows archive package is not configured");
    }
    String downloadUrl = softwarePackageService.buildArchiveDownloadUrl(softwarePackage.getId(),
        job.getServerUrl());
    Map<String, Object> payload = Map.of(
        "archiveUrl", downloadUrl,
        "msiPath", softwarePackage.getSelectedMsiPath(),
        "mstPaths", softwarePackage.getSelectedMstPaths(),
        "properties", softwarePackage.getInstallProperties(),
        "additionalArgs",
        StringUtils.hasText(softwarePackage.getAdditionalArgs()) ? softwarePackage.getAdditionalArgs() : "");
    return buildInternalCommand("__software_install_windows_archive__", payload);
  }

  private String buildWingetCommand(PC pc, SoftwarePackageDto softwarePackage) throws Exception {
    if (!pc.getOs().toLowerCase().contains("windows")) {
      throw new UnsupportedOperationException("Winget packages are only supported on Windows PCs");
    }
    Map<String, Object> payload = Map.of(
        "packageId", softwarePackage.getWingetPackageId(),
        "version", Objects.toString(softwarePackage.getWingetVersion(), ""),
        "source", Objects.toString(softwarePackage.getWingetSource(), ""),
        "overrideArgs", Objects.toString(softwarePackage.getWingetOverrideArgs(), ""));
    return buildInternalCommand("__software_install_winget__", payload);
  }

  private String buildLinuxRepositoryCommand(PC pc, SoftwarePackageDto softwarePackage)
      throws Exception {
    String osName = pc.getOs().toLowerCase();
    String manager;
    List<String> packages;
    if (osName.contains("debian") || osName.contains("mint")) {
      manager = "apt";
      packages = softwarePackage.getDebianPackages();
    } else if (osName.contains("arch")) {
      manager = "pacman";
      packages = softwarePackage.getArchPackages();
    } else if (osName.contains("calculate")) {
      manager = "emerge";
      packages = softwarePackage.getCalculatePackages();
    } else {
      throw new UnsupportedOperationException("Unsupported Linux distribution: " + pc.getOs());
    }
    if (packages == null || packages.isEmpty()) {
      throw new UnsupportedOperationException(
          "Package does not define repository packages for " + pc.getOs());
    }
    return buildInternalCommand("__software_install_linux_packages__",
        Map.of("manager", manager, "packages", packages));
  }

  private String buildInternalCommand(String prefix, Map<String, Object> payload)
      throws Exception {
    String json = objectMapper.writeValueAsString(payload);
    String encoded = Base64.getUrlEncoder().withoutPadding()
        .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    return prefix + " " + encoded;
  }

  private String executePcCommand(PC pc, String command) {
    RestTemplate restTemplate = restTemplateBuilder.build();
    String url = "http://" + pc.getIp() + ":9876/command?cmd={command}";
    try {
      String responseBody = restTemplate.getForObject(url, String.class, command);
      return extractResultText(responseBody);
    } catch (RestClientException e) {
      throw new IllegalStateException("Failed to execute command on PC " + pc.getName()
          + ": " + e.getMessage(), e);
    }
  }

  String extractResultText(String responseBody) {
    if (!StringUtils.hasText(responseBody)) {
      return responseBody;
    }
    try {
      JsonNode root = objectMapper.readTree(responseBody);
      JsonNode resultNode = root.get("result");
      if (resultNode == null || resultNode.isNull()) {
        return responseBody;
      }
      return resultNode.isTextual() ? resultNode.asText() : resultNode.toString();
    } catch (Exception ignored) {
      return responseBody;
    }
  }

  @Transactional(readOnly = true)
  protected List<PC> resolveTargetPcs(SoftwareInstallJobCreateDto request) {
    Set<Long> targetIds = new LinkedHashSet<>();
    if (request.getPcIds() != null) {
      targetIds.addAll(request.getPcIds());
    }
    if (request.getPcGroupIds() != null) {
      for (Long groupId : request.getPcGroupIds()) {
        PCGroup group = pcGroupRepository.findById(groupId)
            .orElseThrow(() -> new IllegalArgumentException("PC group not found: " + groupId));
        if (group.getPcs() != null) {
          group.getPcs().forEach(pc -> targetIds.add(pc.getId()));
        }
      }
    }
    return targetIds.stream().map(pcService::findById).toList();
  }

  @Transactional(readOnly = true)
  public SoftwareInstallJobDto toDto(SoftwareInstallJob job) {
    SoftwarePackageDto softwarePackage = softwarePackageService.toDto(job.getSoftwarePackage());
    List<SoftwareInstallTargetJobDto> targetDtos = softwareInstallTargetJobRepository
        .findByJobIdOrderById(job.getId()).stream()
        .map(target -> new SoftwareInstallTargetJobDto(
            target.getId(),
            target.getPc().getId(),
            target.getPc().getName(),
            target.getPc().getIp(),
            target.getPc().getOs(),
            target.getStatus(),
            target.getStatusMessage(),
            target.getStartedAt(),
            target.getFinishedAt(),
            target.getExecutionLog()))
        .toList();
    return new SoftwareInstallJobDto(
        job.getId(),
        softwarePackage.getId(),
        softwarePackage.getName(),
        softwarePackage.getType(),
        job.getStatus(),
        job.getStatusMessage(),
        job.getServerUrl(),
        job.getCreatedAt(),
        job.getStartedAt(),
        job.getFinishedAt(),
        job.getExecutionLog(),
        targetDtos);
  }

  private void appendLog(StringBuilder logBuilder, String line) {
    if (logBuilder.length() > 0) {
      logBuilder.append('\n');
    }
    logBuilder.append('[').append(new Date()).append("] ").append(line);
  }

  @Transactional
  protected void save(SoftwareInstallJob job, StringBuilder logBuilder) {
    if (isCancelledOrDeleted(job.getId())) {
      return;
    }
    job.setExecutionLog(cut(logBuilder.toString(), 100000));
    softwareInstallJobRepository.save(job);
  }

  @Transactional
  protected void saveTarget(Long jobId, SoftwareInstallTargetJob target) {
    if (isCancelledOrDeleted(jobId)) {
      return;
    }
    softwareInstallTargetJobRepository.save(target);
  }

  private void ensureNotCancelled(Long jobId, String message) {
    if (isCancelledOrDeleted(jobId)) {
      throw new SoftwareInstallJobCancelledException(message);
    }
  }

  private boolean jobExists(Long jobId) {
    return jobId != null && softwareInstallJobRepository.existsById(jobId);
  }

  private boolean isCancelledOrDeleted(Long jobId) {
    if (jobId == null) {
      return false;
    }
    return cancelledJobIds.contains(jobId) || !jobExists(jobId);
  }

  String sanitizeForStorage(String value) {
    if (value == null) {
      return null;
    }
    return value.replace("\u0000", "");
  }

  private String cut(String value, int maxLength) {
    String sanitizedValue = sanitizeForStorage(value);
    if (!StringUtils.hasText(sanitizedValue) || sanitizedValue.length() <= maxLength) {
      return sanitizedValue;
    }
    return sanitizedValue.substring(0, maxLength);
  }
}
