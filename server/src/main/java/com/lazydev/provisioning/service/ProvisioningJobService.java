package com.lazydev.provisioning.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.provisioning.model.ProvisioningCredential;
import com.lazydev.provisioning.model.ProvisioningJob;
import com.lazydev.provisioning.model.ProvisioningJobCreateDto;
import com.lazydev.provisioning.model.ProvisioningJobDto;
import com.lazydev.provisioning.model.ProvisioningJobStatus;
import com.lazydev.provisioning.model.ProvisioningTargetOs;
import com.lazydev.provisioning.repository.ProvisioningJobNotFoundException;
import com.lazydev.provisioning.repository.ProvisioningJobRepository;
import com.lazydev.util.validation.ValidatorUtil;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Log4j2
public class ProvisioningJobService {
  private static final String DEFAULT_SERVICE_NAME = "ClientMachine";
  private static final String DEFAULT_LINUX_CONFIG_PATH = "/etc/remote-administration/conf.json";
  private static final String DEFAULT_WINDOWS_CONFIG_PATH = "C:\\ProgramData\\remote-administration\\conf.json";
  private static final String DEFAULT_LINUX_INSTALL_PATH = "/opt/clientmachine/clientmachine";
  private static final String DEFAULT_WINDOWS_INSTALL_PATH = "C:\\ProgramData\\ClientMachine\\ClientMachine.exe";

  private final ProvisioningJobRepository provisioningJobRepository;
  private final ProvisioningCredentialService provisioningCredentialService;
  private final EnrollmentTokenService enrollmentTokenService;
  @Qualifier("provisioningExecutor")
  private final Executor provisioningExecutor;
  private final SshRemoteExecutor sshRemoteExecutor;
  private final ValidatorUtil validatorUtil;
  private final ObjectMapper objectMapper;

  public ProvisioningJobDto start(ProvisioningJobCreateDto request) {
    ProvisioningCredential credential = provisioningCredentialService
        .findEntityById(request.getCredentialId());

    Date now = new Date();
    ProvisioningJob job = new ProvisioningJob();
    job.setTargetHost(request.getTargetHost().trim());
    job.setTargetPort(defaultPort(request.getTargetPort()));
    job.setTargetOs(request.getTargetOs());
    job.setStatus(ProvisioningJobStatus.PENDING);
    job.setStatusMessage("Queued");
    job.setExecutionLog("");
    job.setCreatedAt(now);
    job.setStartedAt(null);
    job.setFinishedAt(null);
    job.setServerUrl(request.getServerUrl().trim());
    job.setPcGroup(request.getPcGroup().trim());
    job.setAdapter(request.getAdapter().trim());
    job.setPcName(StringUtils.hasText(request.getPcName()) ? request.getPcName().trim() : null);
    job.setMachinePort(request.getMachinePort() == null ? 9876 : request.getMachinePort());
    job.setClientDownloadUrl(request.getClientDownloadUrl().trim());
    job.setServiceName(resolveServiceName(request.getServiceName()));
    job.setClientInstallPath(resolveInstallPath(request));
    job.setConfigPath(resolveConfigPath(request));
    job.setUseSudo(Boolean.TRUE.equals(request.getUseSudo()));
    job.setCredential(credential);

    validatorUtil.validate(job);
    job = provisioningJobRepository.save(job);

    Long jobId = job.getId();
    String sudoPassword = request.getSudoPassword();
    provisioningExecutor.execute(() -> executeProvisioning(jobId, sudoPassword));
    return toDto(job);
  }

  @Transactional(readOnly = true)
  public ProvisioningJobDto findById(Long id) {
    return toDto(findEntityById(id));
  }

  @Transactional(readOnly = true)
  public List<ProvisioningJobDto> findLastJobs() {
    return provisioningJobRepository.findTop50ByOrderByCreatedAtDesc().stream()
        .map(this::toDto)
        .toList();
  }

  @Transactional
  public void delete(Long id) {
    ProvisioningJob job = findEntityById(id);
    if (job.getStatus() == ProvisioningJobStatus.PENDING
        || job.getStatus() == ProvisioningJobStatus.RUNNING) {
      throw new ProvisioningException(
          "Cannot delete active provisioning job #" + id + " with status " + job.getStatus());
    }
    enrollmentTokenService.deleteByProvisioningJobId(job.getId());
    provisioningJobRepository.delete(job);
  }

  public ProvisioningJob findEntityById(Long id) {
    return provisioningJobRepository.findById(id)
        .orElseThrow(() -> new ProvisioningJobNotFoundException(id));
  }

  public void executeProvisioning(Long jobId, String sudoPassword) {
    ProvisioningJob job = findEntityById(jobId);
    StringBuilder logBuilder = new StringBuilder(
        StringUtils.hasText(job.getExecutionLog()) ? job.getExecutionLog() : "");

    try {
      job.setStatus(ProvisioningJobStatus.RUNNING);
      job.setStatusMessage("Running");
      job.setStartedAt(new Date());
      appendLog(logBuilder, "Provisioning started for host " + job.getTargetHost());
      saveLog(job, logBuilder);

      ProvisioningCredential credential = provisioningCredentialService
          .findEntityById(job.getCredential().getId());
      String privateKey = provisioningCredentialService.decryptSecret(credential);
      if (!StringUtils.hasText(privateKey)) {
        throw new ProvisioningException("Provisioning credential private key is empty");
      }

      EnrollmentTokenService.IssuedEnrollmentToken issuedToken = enrollmentTokenService
          .issueSingleUseForGroup(job.getPcGroup(), job.getId());
      job.setEnrollmentTokenId(issuedToken.id());
      job.setEnrollmentTokenExpiresAt(issuedToken.expiresAt());
      appendLog(logBuilder,
          "Issued enrollment token id=" + issuedToken.id() + ", expiresAt=" + issuedToken.expiresAt());
      saveLog(job, logBuilder);
      String groupTransportValue = enrollmentTokenService
          .withTransportPrefix(issuedToken.rawToken());

      if (job.getTargetOs() == ProvisioningTargetOs.LINUX) {
        executeLinuxProvisioning(job, credential, privateKey, groupTransportValue, sudoPassword,
            logBuilder);
      } else if (job.getTargetOs() == ProvisioningTargetOs.WINDOWS) {
        executeWindowsProvisioning(job, credential, privateKey, groupTransportValue, logBuilder);
      } else {
        throw new ProvisioningException("Unsupported target OS: " + job.getTargetOs());
      }

      job.setStatus(ProvisioningJobStatus.SUCCEEDED);
      job.setStatusMessage("Provisioning completed");
      appendLog(logBuilder, "Provisioning finished successfully");
    } catch (Exception e) {
      job.setStatus(ProvisioningJobStatus.FAILED);
      String message = StringUtils.hasText(e.getMessage())
          ? e.getMessage()
          : "Unknown provisioning error";
      job.setStatusMessage(cut(message, 512));
      appendLog(logBuilder, "Provisioning failed: " + message);
      log.error("Provisioning job {} failed", jobId, e);
    } finally {
      job.setFinishedAt(new Date());
      saveLog(job, logBuilder);
    }
  }

  private void executeLinuxProvisioning(ProvisioningJob job,
      ProvisioningCredential credential, String privateKey, String groupTransportValue,
      String sudoPassword,
      StringBuilder logBuilder)
      throws Exception {
    String configJson = buildClientConfigJson(job, groupTransportValue);
    String encodedConfig = Base64.getEncoder()
        .encodeToString(configJson.getBytes(StandardCharsets.UTF_8));
    String configDir = parentPath(job.getConfigPath(), ProvisioningTargetOs.LINUX);

    String writeConfig = wrapLinuxCommand(
        "mkdir -p \"" + escapeForDoubleQuotedShell(configDir) + "\""
            + " && echo \"" + encodedConfig + "\" | base64 -d > \""
            + escapeForDoubleQuotedShell(job.getConfigPath()) + "\"",
        job.getUseSudo(), sudoPassword);
    runCommand(job, credential, privateKey, writeConfig,
        "Write conf.json", logBuilder);

    String installDir = parentPath(job.getClientInstallPath(), ProvisioningTargetOs.LINUX);
    String downloadClient = wrapLinuxCommand(
        "mkdir -p \"" + escapeForDoubleQuotedShell(installDir) + "\""
            + " && curl -fsSL \"" + escapeForDoubleQuotedShell(job.getClientDownloadUrl())
            + "\" -o \"" + escapeForDoubleQuotedShell(job.getClientInstallPath()) + "\""
            + " && chmod +x \"" + escapeForDoubleQuotedShell(job.getClientInstallPath()) + "\"",
        job.getUseSudo(), sudoPassword);
    runCommand(job, credential, privateKey, downloadClient,
        "Download client binary", logBuilder);

    String execCommand = "\"" + job.getClientInstallPath() + "\" --config \""
        + job.getConfigPath() + "\"";
    String serviceUnit = "[Unit]\n"
        + "Description=ClientMachine agent\n"
        + "After=network-online.target\n"
        + "Wants=network-online.target\n\n"
        + "[Service]\n"
        + "Type=simple\n"
        + "Restart=always\n"
        + "RestartSec=5\n"
        + "ExecStart=/bin/bash -lc '"
        + escapeForSingleQuotedShell(execCommand)
        + "'\n\n"
        + "[Install]\n"
        + "WantedBy=multi-user.target\n";
    String encodedServiceUnit = Base64.getEncoder()
        .encodeToString(serviceUnit.getBytes(StandardCharsets.UTF_8));
    String installService = wrapLinuxCommand(
        "echo \"" + encodedServiceUnit + "\" | base64 -d > \"/etc/systemd/system/"
            + escapeForDoubleQuotedShell(job.getServiceName()) + ".service\""
            + " && systemctl daemon-reload"
            + " && systemctl enable --now \""
            + escapeForDoubleQuotedShell(job.getServiceName()) + ".service\"",
        job.getUseSudo(), sudoPassword);
    runCommand(job, credential, privateKey, installService,
        "Install and start systemd service", logBuilder);

    appendLog(logBuilder, "Linux provisioning finished");
  }

  private void executeWindowsProvisioning(ProvisioningJob job,
      ProvisioningCredential credential, String privateKey, String groupTransportValue,
      StringBuilder logBuilder)
      throws Exception {
    String configJson = buildClientConfigJson(job, groupTransportValue);
    String script = buildWindowsScript(job, configJson);
    String encodedScript = Base64.getEncoder()
        .encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
    String command = "powershell -NoProfile -NonInteractive -ExecutionPolicy Bypass"
        + " -EncodedCommand " + encodedScript;

    runCommand(job, credential, privateKey, command,
        "Configure and install Windows service", logBuilder);
    appendLog(logBuilder, "Windows provisioning finished");
  }

  private void runCommand(ProvisioningJob job, ProvisioningCredential credential,
      String privateKey, String command, String step, StringBuilder logBuilder) {
    appendLog(logBuilder, "STEP: " + step);
    saveLog(job, logBuilder);
    SshRemoteExecutor.RemoteCommandResult result = sshRemoteExecutor.execute(
        job.getTargetHost(),
        job.getTargetPort(),
        credential.getUsername(),
        privateKey,
        command);

    if (StringUtils.hasText(result.output())) {
      appendLog(logBuilder, result.output().trim());
      saveLog(job, logBuilder);
    }
    if (result.exitCode() != 0) {
      String output = result.output() == null ? "" : result.output().toLowerCase();
      if (output.contains("sudo: a password is required")
          || output.contains("sudo: no tty present and no askpass program specified")
          || output.contains("sorry, try again")) {
        throw new ProvisioningException(
            "Step failed [" + step + "]: sudo password is required or incorrect");
      }
      throw new ProvisioningException(
          "Step failed [" + step + "], ssh exit code: " + result.exitCode());
    }
  }

  private String buildClientConfigJson(ProvisioningJob job, String groupValue) throws Exception {
    Map<String, String> config = new LinkedHashMap<>();
    config.put("name", StringUtils.hasText(job.getPcName()) ? job.getPcName() : job.getTargetHost());
    config.put("ip/url", job.getServerUrl());
    config.put("port_machine", String.valueOf(job.getMachinePort()));
    config.put("adapter", job.getAdapter());
    config.put("group", groupValue);
    return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(config);
  }

  private String buildWindowsScript(ProvisioningJob job, String configJson) {
    StringBuilder script = new StringBuilder();
    script.append("$ErrorActionPreference = 'Stop'\n");
    script.append("$serviceName = '").append(escapePowershellSingleQuote(job.getServiceName())).append("'\n");
    script.append("$installPath = '").append(escapePowershellSingleQuote(job.getClientInstallPath()))
        .append("'\n");
    script.append("$configPath = '").append(escapePowershellSingleQuote(job.getConfigPath())).append("'\n");
    script.append("$downloadUrl = '")
        .append(escapePowershellSingleQuote(job.getClientDownloadUrl())).append("'\n");
    script.append("$configJson = @'\n").append(configJson).append("\n'@\n");
    script.append("New-Item -ItemType Directory -Path (Split-Path -Path $installPath) -Force | Out-Null\n");
    script.append("New-Item -ItemType Directory -Path (Split-Path -Path $configPath) -Force | Out-Null\n");
    script.append("Set-Content -Path $configPath -Value $configJson -Encoding UTF8\n");
    script.append("Invoke-WebRequest -Uri $downloadUrl -OutFile $installPath -UseBasicParsing\n");
    script.append("if (Get-Service -Name $serviceName -ErrorAction SilentlyContinue) {\n");
    script.append("  sc.exe stop $serviceName | Out-Null\n");
    script.append("  Start-Sleep -Seconds 1\n");
    script.append("  sc.exe delete $serviceName | Out-Null\n");
    script.append("  Start-Sleep -Seconds 1\n");
    script.append("}\n");
    script.append("$binPath = ('\"{0}\" --config \"{1}\"' -f $installPath, $configPath)\n");
    script.append("sc.exe create $serviceName binPath= $binPath start= auto | Out-Null\n");
    script.append("sc.exe start $serviceName | Out-Null\n");
    return script.toString();
  }

  private String wrapLinuxCommand(String command, Boolean useSudo,
      String sudoPassword) {
    String escaped = escapeForDoubleQuotedShell(command);
    if (Boolean.TRUE.equals(useSudo)) {
      if (StringUtils.hasText(sudoPassword)) {
        String escapedPassword = escapeForSingleQuotedShell(sudoPassword);
        return "printf '%s\\n' '" + escapedPassword
            + "' | sudo -S -p '' bash -lc \"" + escaped + "\"";
      }
      return "sudo -n bash -lc \"" + escaped + "\"";
    }
    return "bash -lc \"" + escaped + "\"";
  }

  private String escapeForDoubleQuotedShell(String value) {
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("$", "\\$")
        .replace("`", "\\`");
  }

  private String escapePowershellSingleQuote(String value) {
    return value.replace("'", "''");
  }

  private String escapeForSingleQuotedShell(String value) {
    return value.replace("'", "'\"'\"'");
  }

  private String parentPath(String path, ProvisioningTargetOs targetOs) {
    int slash = targetOs == ProvisioningTargetOs.WINDOWS
        ? Math.max(path.lastIndexOf('\\'), path.lastIndexOf('/'))
        : path.lastIndexOf('/');
    if (slash < 0) {
      return targetOs == ProvisioningTargetOs.WINDOWS ? "." : "/";
    }
    if (slash == 0) {
      return targetOs == ProvisioningTargetOs.WINDOWS ? path.substring(0, 1) : "/";
    }
    return path.substring(0, slash);
  }

  private int defaultPort(Integer port) {
    return port == null ? 22 : port;
  }

  private String resolveServiceName(String serviceName) {
    if (!StringUtils.hasText(serviceName)) {
      return DEFAULT_SERVICE_NAME;
    }
    return serviceName.trim();
  }

  private String resolveInstallPath(ProvisioningJobCreateDto request) {
    if (StringUtils.hasText(request.getClientInstallPath())) {
      return request.getClientInstallPath().trim();
    }
    if (request.getTargetOs() == ProvisioningTargetOs.WINDOWS) {
      return DEFAULT_WINDOWS_INSTALL_PATH;
    }
    return DEFAULT_LINUX_INSTALL_PATH;
  }

  private String resolveConfigPath(ProvisioningJobCreateDto request) {
    if (StringUtils.hasText(request.getConfigPath())) {
      return request.getConfigPath().trim();
    }
    if (request.getTargetOs() == ProvisioningTargetOs.WINDOWS) {
      return DEFAULT_WINDOWS_CONFIG_PATH;
    }
    return DEFAULT_LINUX_CONFIG_PATH;
  }

  private void appendLog(StringBuilder logBuilder, String text) {
    if (!StringUtils.hasText(text)) {
      return;
    }
    if (!logBuilder.isEmpty()) {
      logBuilder.append(System.lineSeparator());
    }
    logBuilder.append("[").append(new Date()).append("] ").append(text);
  }

  private void saveLog(ProvisioningJob job, StringBuilder logBuilder) {
    job.setExecutionLog(logBuilder.toString());
    provisioningJobRepository.save(job);
  }

  private String cut(String value, int maxLength) {
    if (value == null || value.length() <= maxLength) {
      return value;
    }
    return value.substring(0, maxLength);
  }

  private ProvisioningJobDto toDto(ProvisioningJob job) {
    return new ProvisioningJobDto(
        job.getId(),
        job.getStatus(),
        job.getStatusMessage(),
        job.getExecutionLog(),
        job.getTargetHost(),
        job.getTargetPort(),
        job.getTargetOs(),
        job.getCredential().getId(),
        job.getServerUrl(),
        job.getPcGroup(),
        job.getAdapter(),
        job.getPcName(),
        job.getMachinePort(),
        job.getClientDownloadUrl(),
        job.getServiceName(),
        job.getClientInstallPath(),
        job.getConfigPath(),
        job.getUseSudo(),
        job.getCreatedAt(),
        job.getStartedAt(),
        job.getFinishedAt(),
        job.getEnrollmentTokenId(),
        job.getEnrollmentTokenExpiresAt());
  }
}
