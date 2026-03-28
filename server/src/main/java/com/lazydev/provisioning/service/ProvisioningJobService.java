package com.lazydev.provisioning.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.lazydev.provisioning.model.ProvisioningCredential;
import com.lazydev.provisioning.model.ProvisioningJob;
import com.lazydev.provisioning.model.ProvisioningJobCreateDto;
import com.lazydev.provisioning.model.ProvisioningJobDto;
import com.lazydev.provisioning.model.ProvisioningJobPageDto;
import com.lazydev.provisioning.model.ProvisioningJobStatus;
import com.lazydev.provisioning.model.ProvisioningTargetOs;
import com.lazydev.provisioning.repository.ProvisioningJobNotFoundException;
import com.lazydev.provisioning.repository.ProvisioningJobRepository;
import com.lazydev.util.validation.ValidatorUtil;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
  private static final String DEFAULT_CONFIG_FILE_NAME = "conf.json";
  private static final String DEFAULT_LINUX_INSTALL_PATH = "/opt/clientmachine/clientmachine";
  private static final String DEFAULT_WINDOWS_INSTALL_PATH = "C:\\ProgramData\\ClientMachine\\ClientMachine.exe";
  private static final String WINDOWS_SERVICE_DEPENDENCIES = "Tcpip/NlaSvc";
  private static final String AUTO_ADAPTER_PLACEHOLDER = "auto";
  private static final int DEFAULT_MACHINE_PORT = 9876;
  private static final int MAX_PORT = 65535;
  private static final int LATEST_RELEASE_HTTP_TIMEOUT_SEC = 15;

  private final ProvisioningJobRepository provisioningJobRepository;
  private final ProvisioningCredentialService provisioningCredentialService;
  private final EnrollmentTokenService enrollmentTokenService;
  @Qualifier("provisioningExecutor")
  private final Executor provisioningExecutor;
  private final SshRemoteExecutor sshRemoteExecutor;
  private final ValidatorUtil validatorUtil;
  private final ObjectMapper objectMapper;
  private final Environment environment;
  private final Set<Long> cancelledJobIds = ConcurrentHashMap.newKeySet();
  private final HttpClient httpClient = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(LATEST_RELEASE_HTTP_TIMEOUT_SEC))
      .followRedirects(HttpClient.Redirect.NORMAL)
      .build();

  @Value("${provisioning.client.download.latest-release-api-url:}")
  private String latestReleaseApiUrl;

  @Value("${provisioning.client.download.private-token:}")
  private String latestReleasePrivateToken;

  @Value("${provisioning.client.download.asset-name-linux:Machine client Binary}")
  private String latestReleaseLinuxAssetName;

  @Value("${provisioning.client.download.asset-name-windows:Machine client Windows exe}")
  private String latestReleaseWindowsAssetName;

  @Value("${provisioning.client.download.file-name-linux:clientmachine-linux}")
  private String latestReleaseLinuxFileName;

  @Value("${provisioning.client.download.file-name-windows:clientmachine.exe}")
  private String latestReleaseWindowsFileName;

  @PostConstruct
  void logResolvedProvisioningConfig() {
    log.info("Provisioning latest release API configured: {}",
        StringUtils.hasText(configuredLatestReleaseApiUrl()));
  }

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
    job.setAdapter(resolveAdapter(request));
    job.setPcName(StringUtils.hasText(request.getPcName()) ? request.getPcName().trim() : null);
    job.setMachinePort(resolveMachinePort(request.getMachinePort()));
    job.setClientDownloadUrl(resolveClientDownloadUrl(request));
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
  public ProvisioningJobPageDto findJobsPage(int page, int size) {
    int normalizedPage = Math.max(page, 0);
    int normalizedSize = Math.max(1, Math.min(size, 100));
    Page<ProvisioningJob> jobsPage = provisioningJobRepository.findAll(
        PageRequest.of(normalizedPage, normalizedSize, Sort.by(Sort.Direction.DESC, "createdAt")));
    List<ProvisioningJobDto> content = jobsPage.getContent().stream()
        .map(this::toDto)
        .toList();
    return new ProvisioningJobPageDto(
        content,
        jobsPage.getNumber(),
        jobsPage.getSize(),
        jobsPage.getTotalElements(),
        jobsPage.getTotalPages(),
        jobsPage.isFirst(),
        jobsPage.isLast());
  }

  @Transactional
  public void delete(Long id) {
    delete(id, false);
  }

  @Transactional
  public void delete(Long id, boolean force) {
    ProvisioningJob job = findEntityById(id);
    boolean isActive = job.getStatus() == ProvisioningJobStatus.PENDING
        || job.getStatus() == ProvisioningJobStatus.RUNNING;
    if (isActive && !force) {
      throw new ProvisioningException(
          "Cannot delete active provisioning job #" + id + " with status " + job.getStatus());
    }
    if (isActive) {
      cancelledJobIds.add(id);
    }
    enrollmentTokenService.deleteByProvisioningJobId(job.getId());
    provisioningJobRepository.delete(job);
  }

  public ProvisioningJob findEntityById(Long id) {
    return provisioningJobRepository.findById(id)
        .orElseThrow(() -> new ProvisioningJobNotFoundException(id));
  }

  public void executeProvisioning(Long jobId, String sudoPassword) {
    ProvisioningJob job;
    try {
      job = findEntityById(jobId);
    } catch (ProvisioningJobNotFoundException e) {
      cancelledJobIds.remove(jobId);
      return;
    }
    StringBuilder logBuilder = new StringBuilder(
        StringUtils.hasText(job.getExecutionLog()) ? job.getExecutionLog() : "");

    try {
      ensureNotCancelled(job.getId(), "Provisioning cancelled before start");
      job.setStatus(ProvisioningJobStatus.RUNNING);
      job.setStatusMessage("Running");
      job.setStartedAt(new Date());
      appendLog(logBuilder, "Provisioning started for host " + job.getTargetHost());
      saveLog(job, logBuilder);

      ProvisioningCredential credential = provisioningCredentialService
          .findEntityById(job.getCredential().getId());
      String credentialSecret = provisioningCredentialService.decryptSecret(credential);
      if (!StringUtils.hasText(credentialSecret)) {
        throw new ProvisioningException("Provisioning credential password is empty");
      }
      resolveRuntimeClientSettings(job, credential, credentialSecret, logBuilder);

      ensureNotCancelled(job.getId(), "Provisioning cancelled before token issuing");
      EnrollmentTokenService.IssuedEnrollmentToken issuedToken = enrollmentTokenService
          .issueSingleUseForGroup(job.getPcGroup(), job.getId());
      job.setEnrollmentTokenId(issuedToken.id());
      job.setEnrollmentTokenExpiresAt(issuedToken.expiresAt());
      appendLog(logBuilder,
          "Issued enrollment token id=" + issuedToken.id() + ", expiresAt=" + issuedToken.expiresAt());
      saveLog(job, logBuilder);
      String groupTransportValue = enrollmentTokenService
          .withTransportPrefix(issuedToken.rawToken());

      ensureNotCancelled(job.getId(), "Provisioning cancelled before OS setup");
      if (job.getTargetOs() == ProvisioningTargetOs.LINUX) {
        executeLinuxProvisioning(job, credential, credentialSecret, groupTransportValue, sudoPassword,
            logBuilder);
      } else if (job.getTargetOs() == ProvisioningTargetOs.WINDOWS) {
        executeWindowsProvisioning(job, credential, credentialSecret, groupTransportValue, logBuilder);
      } else {
        throw new ProvisioningException("Unsupported target OS: " + job.getTargetOs());
      }

      job.setStatus(ProvisioningJobStatus.SUCCEEDED);
      job.setStatusMessage("Provisioning completed");
      appendLog(logBuilder, "Provisioning finished successfully");
    } catch (ProvisioningJobCancelledException e) {
      job.setStatus(ProvisioningJobStatus.CANCELLED);
      job.setStatusMessage(cut(e.getMessage(), 512));
      appendLog(logBuilder, "Provisioning cancelled: " + e.getMessage());
    } catch (Exception e) {
      job.setStatus(ProvisioningJobStatus.FAILED);
      String message = StringUtils.hasText(e.getMessage())
          ? e.getMessage()
          : "Unknown provisioning error";
      job.setStatusMessage(cut(message, 512));
      appendLog(logBuilder, "Provisioning failed: " + message);
      log.error("Provisioning job {} failed", jobId, e);
    } finally {
      if (jobExists(job.getId())) {
        job.setFinishedAt(new Date());
        saveLog(job, logBuilder);
      }
      cancelledJobIds.remove(jobId);
    }
  }

  private void executeLinuxProvisioning(ProvisioningJob job,
      ProvisioningCredential credential, String credentialSecret, String groupTransportValue,
      String sudoPassword,
      StringBuilder logBuilder)
      throws Exception {
    resolveRuntimeConfigPath(job, credential, credentialSecret, logBuilder);
    String configJson = buildClientConfigJson(job, groupTransportValue);
    String encodedConfig = Base64.getEncoder()
        .encodeToString(configJson.getBytes(StandardCharsets.UTF_8));
    String configDir = parentPath(job.getConfigPath(), ProvisioningTargetOs.LINUX);

    String writeConfig = wrapLinuxCommand(
        "mkdir -p \"" + escapeForDoubleQuotedShell(configDir) + "\""
            + " && echo \"" + encodedConfig + "\" | base64 -d > \""
            + escapeForDoubleQuotedShell(job.getConfigPath()) + "\"",
        job.getUseSudo(), sudoPassword);
    runCommand(job, credential, credentialSecret, writeConfig,
        "Write conf.json", logBuilder);

    String downloadClient = wrapLinuxCommand(
        buildLinuxClientDownloadCommand(job),
        job.getUseSudo(), sudoPassword);
    runCommand(job, credential, credentialSecret, downloadClient,
        "Download client binary", logBuilder);

    String installService = wrapLinuxCommand(
        buildLinuxServiceInstallCommand(job),
        job.getUseSudo(), sudoPassword);
    runCommand(job, credential, credentialSecret, installService,
        "Install, enable and start Linux service", logBuilder);

    appendLog(logBuilder, "Linux provisioning finished");
  }

  private void executeWindowsProvisioning(ProvisioningJob job,
      ProvisioningCredential credential, String credentialSecret, String groupTransportValue,
      StringBuilder logBuilder)
      throws Exception {
    resolveRuntimeConfigPath(job, credential, credentialSecret, logBuilder);
    String configJson = buildClientConfigJson(job, groupTransportValue);
    String script = buildWindowsScript(job, configJson);
    String command = powershellEncodedCommand(script);

    runCommand(job, credential, credentialSecret, command,
        "Configure and install Windows service", logBuilder);
    appendLog(logBuilder, "Windows provisioning finished");
  }

  private void runCommand(ProvisioningJob job, ProvisioningCredential credential,
      String credentialSecret, String command, String step, StringBuilder logBuilder) {
    ensureNotCancelled(job.getId(), "Provisioning cancelled before step: " + step);
    appendLog(logBuilder, "STEP: " + step);
    saveLog(job, logBuilder);
    SshRemoteExecutor.RemoteCommandResult result = sshRemoteExecutor.execute(
        job.getTargetHost(),
        job.getTargetPort(),
        credential.getUsername(),
        credentialSecret,
        command);
    ensureNotCancelled(job.getId(), "Provisioning cancelled during step: " + step);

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
    config.put("service_name", job.getServiceName());
    return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(config);
  }

  private String buildWindowsScript(ProvisioningJob job, String configJson) {
    StringBuilder script = new StringBuilder();
    script.append("$ErrorActionPreference = 'Stop'\n");
    script.append("$serviceName = '")
        .append(escapePowershellSingleQuote(job.getServiceName())).append("'\n");
    script.append("$installPath = '").append(escapePowershellSingleQuote(job.getClientInstallPath()))
        .append("'\n");
    script.append("$configPath = '").append(escapePowershellSingleQuote(job.getConfigPath())).append("'\n");
    script.append("$downloadUrl = '")
        .append(escapePowershellSingleQuote(job.getClientDownloadUrl())).append("'\n");
    script.append("$configJson = @'\n").append(configJson).append("\n'@\n");
    script.append("New-Item -ItemType Directory -Path (Split-Path -Path $installPath) -Force | Out-Null\n");
    script.append("New-Item -ItemType Directory -Path (Split-Path -Path $configPath) -Force | Out-Null\n");
    script.append("$utf8NoBom = New-Object System.Text.UTF8Encoding($false)\n");
    script.append("[System.IO.File]::WriteAllText($configPath, $configJson, $utf8NoBom)\n");
    script.append("Invoke-WebRequest -Uri $downloadUrl -OutFile $installPath -UseBasicParsing\n");
    script.append("Unblock-File -Path $installPath -ErrorAction SilentlyContinue\n");
    script.append("if (Get-ScheduledTask -TaskName $serviceName -ErrorAction SilentlyContinue) {\n");
    script.append("  Unregister-ScheduledTask -TaskName $serviceName -Confirm:$false | Out-Null\n");
    script.append("}\n");
    script.append("$existingService = Get-Service -Name $serviceName -ErrorAction SilentlyContinue\n");
    script.append("if ($existingService) {\n");
    script.append("  try {\n");
    script.append("    Stop-Service -Name $serviceName -Force -ErrorAction SilentlyContinue\n");
    script.append("  } catch {\n");
    script.append("  }\n");
    script.append("  sc.exe delete $serviceName | Out-Null\n");
    script.append("  for ($i = 0; $i -lt 30; $i++) {\n");
    script.append("    Start-Sleep -Seconds 1\n");
    script.append("    if (-not (Get-Service -Name $serviceName -ErrorAction SilentlyContinue)) {\n");
    script.append("      break\n");
    script.append("    }\n");
    script.append("  }\n");
    script.append("}\n");
    script.append("$binaryPath = ('\"{0}\" --service --service-name \"{1}\" --config \"{2}\"' -f ")
        .append("$installPath, $serviceName, $configPath)\n");
    script.append("New-Service -Name $serviceName -BinaryPathName $binaryPath ")
        .append("-DisplayName $serviceName -StartupType Automatic | Out-Null\n");
    script.append("sc.exe description $serviceName ")
        .append("'Remote Administration ClientMachine service' | Out-Null\n");
    script.append("sc.exe config $serviceName start= delayed-auto | Out-Null\n");
    script.append("sc.exe config $serviceName depend= ")
        .append(WINDOWS_SERVICE_DEPENDENCIES)
        .append(" | Out-Null\n");
    script.append("Start-Service -Name $serviceName\n");
    return script.toString();
  }

  String buildLinuxClientDownloadCommand(ProvisioningJob job) {
    String installDir = parentPath(job.getClientInstallPath(), ProvisioningTargetOs.LINUX);
    String installPath = escapeForDoubleQuotedShell(job.getClientInstallPath());
    return "mkdir -p \"" + escapeForDoubleQuotedShell(installDir) + "\""
        + " && curl -fsSL \"" + escapeForDoubleQuotedShell(job.getClientDownloadUrl())
        + "\" -o \"" + installPath + "\""
        + " && header=$(od -An -tx1 -N4 \"" + installPath + "\" | tr -d '[:space:]')"
        + " && if [ \"$header\" != \"7f454c46\" ]; then "
        + "echo 'Downloaded file is not a Linux ELF binary:' >&2; "
        + "head -n 5 \"" + installPath + "\" >&2; "
        + "exit 1; "
        + "fi"
        + " && chmod +x \"" + installPath + "\"";
  }

  String buildLinuxServiceInstallCommand(ProvisioningJob job) {
    String systemdUnit = buildSystemdServiceUnit(job);
    String encodedSystemdUnit = Base64.getEncoder()
        .encodeToString(systemdUnit.getBytes(StandardCharsets.UTF_8));
    String openRcScript = buildOpenRcServiceScript(job);
    String encodedOpenRcScript = Base64.getEncoder()
        .encodeToString(openRcScript.getBytes(StandardCharsets.UTF_8));
    String serviceName = escapeForDoubleQuotedShell(job.getServiceName());

    return "if command -v systemctl >/dev/null 2>&1 && [ -d /run/systemd/system ]; then "
        + "echo \"" + encodedSystemdUnit + "\" | base64 -d > \"/etc/systemd/system/"
        + serviceName + ".service\""
        + " && systemctl daemon-reload"
        + " && systemctl enable \"" + serviceName + ".service\""
        + " && systemctl start \"" + serviceName + ".service\""
        + "; elif command -v rc-update >/dev/null 2>&1 && [ -x /sbin/openrc-run ]; then "
        + "echo \"" + encodedOpenRcScript + "\" | base64 -d > \"/etc/init.d/" + serviceName + "\""
        + " && chmod +x \"/etc/init.d/" + serviceName + "\""
        + " && ([ -x /etc/init.d/net-online ]"
        + " && (rc-update add net-online default >/dev/null 2>&1 || true)"
        + " || true)"
        + " && (rc-update add \"" + serviceName + "\" default >/dev/null 2>&1 || true)"
        + " && (rc-service \"" + serviceName + "\" restart >/dev/null 2>&1"
        + " || rc-service \"" + serviceName + "\" start)"
        + "; else echo 'Unsupported init system: systemd/openrc not found' >&2; exit 1; fi";
  }

  private String buildSystemdServiceUnit(ProvisioningJob job) {
    String execCommand = "\"" + job.getClientInstallPath() + "\" --config \""
        + job.getConfigPath() + "\"";
    return "[Unit]\n"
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
  }

  private String buildOpenRcServiceScript(ProvisioningJob job) {
    return "#!/sbin/openrc-run\n"
        + "description=\"ClientMachine agent\"\n"
        + "command=\"" + escapeForDoubleQuotedShell(job.getClientInstallPath()) + "\"\n"
        + "command_args=\"--config "
        + escapeForDoubleQuotedShell(job.getConfigPath()) + "\"\n"
        + "command_background=true\n"
        + "pidfile=\"/run/" + escapeForDoubleQuotedShell(job.getServiceName()) + ".pid\"\n\n"
        + "depend() {\n"
        + "    need net\n"
        + "    use net-online\n"
        + "    after net-online\n"
        + "}\n";
  }

  private void resolveRuntimeClientSettings(ProvisioningJob job,
      ProvisioningCredential credential,
      String credentialSecret,
      StringBuilder logBuilder) {
    int detectedPort = detectAvailableMachinePort(job, credential, credentialSecret, logBuilder);
    String detectedAdapter = detectAdapterName(job, credential, credentialSecret, logBuilder);

    boolean changed = false;
    if (job.getMachinePort() == null || job.getMachinePort() != detectedPort) {
      job.setMachinePort(detectedPort);
      changed = true;
    }
    if (!StringUtils.hasText(job.getAdapter()) || !job.getAdapter().equals(detectedAdapter)) {
      job.setAdapter(detectedAdapter);
      changed = true;
    }

    appendLog(logBuilder, "Auto-resolved machine settings: adapter="
        + job.getAdapter() + ", machinePort=" + job.getMachinePort());
    if (changed) {
      saveLog(job, logBuilder);
    }
  }

  private void resolveRuntimeConfigPath(ProvisioningJob job,
      ProvisioningCredential credential,
      String credentialSecret,
      StringBuilder logBuilder) {
    String normalizedByInput = normalizeConfiguredConfigPath(job.getConfigPath(), job.getTargetOs());
    if (!normalizedByInput.equals(job.getConfigPath())) {
      job.setConfigPath(normalizedByInput);
    }

    String resolvedPath = detectEffectiveConfigPath(job, credential, credentialSecret, logBuilder);
    if (!StringUtils.hasText(resolvedPath)) {
      return;
    }
    if (!resolvedPath.equals(job.getConfigPath())) {
      job.setConfigPath(resolvedPath);
      appendLog(logBuilder, "Resolved config path to " + resolvedPath);
      saveLog(job, logBuilder);
    }
  }

  private String detectEffectiveConfigPath(ProvisioningJob job,
      ProvisioningCredential credential,
      String credentialSecret,
      StringBuilder logBuilder) {
    String configuredPath = job.getConfigPath();
    String output;
    if (job.getTargetOs() == ProvisioningTargetOs.WINDOWS) {
      StringBuilder script = new StringBuilder();
      script.append("$path = '").append(escapePowershellSingleQuote(configuredPath)).append("'\n");
      script.append("if (Test-Path -LiteralPath $path -PathType Container) {\n");
      script.append("  Write-Output (Join-Path $path '").append(DEFAULT_CONFIG_FILE_NAME).append("')\n");
      script.append("} else {\n");
      script.append("  Write-Output $path\n");
      script.append("}\n");
      output = runProbeCommand(job, credential, credentialSecret,
          powershellEncodedCommand(script.toString()),
          "Resolve config path", logBuilder);
    } else {
      String command = "path=\"" + escapeForDoubleQuotedShell(configuredPath) + "\"; "
          + "if [ -d \"$path\" ]; then printf '%s/" + DEFAULT_CONFIG_FILE_NAME + "\\n' \"$path\"; "
          + "else printf '%s\\n' \"$path\"; fi";
      output = runProbeCommand(job, credential, credentialSecret, bashCommand(command),
          "Resolve config path", logBuilder);
    }
    return extractFirstNonBlankLine(output);
  }

  private int detectAvailableMachinePort(ProvisioningJob job,
      ProvisioningCredential credential,
      String credentialSecret,
      StringBuilder logBuilder) {
    int startPort = resolveMachinePort(job.getMachinePort());
    String output;
    if (job.getTargetOs() == ProvisioningTargetOs.WINDOWS) {
      StringBuilder script = new StringBuilder();
      script.append("$start=").append(startPort).append("\n");
      script.append("$used = @{}\n");
      script.append("netstat -ano -p tcp | ForEach-Object {\n");
      script.append("  if ($_ -match '^\\s*TCP\\s+\\S+:(\\d+)\\s+\\S+\\s+LISTENING\\s+\\d+\\s*$') {\n");
      script.append("    $used[[int]$Matches[1]] = $true\n");
      script.append("  }\n");
      script.append("}\n");
      script.append("for ($p = $start; $p -le ").append(MAX_PORT).append("; $p++) {\n");
      script.append("  if (-not $used.ContainsKey($p)) { Write-Output $p; exit 0 }\n");
      script.append("}\n");
      script.append("exit 1\n");
      output = runProbeCommand(job, credential, credentialSecret,
          powershellEncodedCommand(script.toString()),
          "Detect free machine port", logBuilder);
    } else {
      String command = "ports=$(ss -H -ltn 2>/dev/null | awk '{print $4}' | "
          + "sed -E 's/.*[:.]([0-9]+)$/\\1/' | sort -n -u); "
          + "echo \"$ports\" | awk -v start=" + startPort + " -v max=" + MAX_PORT + " "
          + "'BEGIN{cand=start} {p=$1+0; if(p<cand) next; else if(p==cand) cand++; "
          + "else if(p>cand){print cand; exit}} END{if(cand<=max) print cand}'";
      output = runProbeCommand(job, credential, credentialSecret, bashCommand(command),
          "Detect free machine port", logBuilder);
    }
    return parsePortFromOutput(output, startPort);
  }

  private String detectAdapterName(ProvisioningJob job,
      ProvisioningCredential credential,
      String credentialSecret,
      StringBuilder logBuilder) {
    String output;
    String targetIp = resolveTargetIpv4(job.getTargetHost());
    String routeHost = safeServerHostForRoute(job.getServerUrl());
    String routeIp = resolveTargetIpv4(routeHost);
    if (job.getTargetOs() == ProvisioningTargetOs.WINDOWS) {
      StringBuilder script = new StringBuilder();
      script.append("$adapter = $null\n");
      if (StringUtils.hasText(routeIp)) {
        script.append("$adapter = (Find-NetRoute -RemoteIPAddress '")
            .append(routeIp)
            .append("' -ErrorAction SilentlyContinue | ")
            .append("Sort-Object RouteMetric,InterfaceMetric | ")
            .append("Select-Object -First 1 -ExpandProperty InterfaceAlias)\n");
      }
      script.append("if (-not $adapter -and '").append(escapePowershellSingleQuote(routeHost == null ? "" : routeHost))
          .append("' -ne '') {\n");
      script.append("  $serverHost = '").append(escapePowershellSingleQuote(routeHost == null ? "" : routeHost))
          .append("'\n");
      script.append("  $route = (Test-NetConnection -ComputerName $serverHost -InformationLevel Detailed -WarningAction SilentlyContinue -ErrorAction SilentlyContinue)\n");
      script.append("  if ($route) { $adapter = $route.InterfaceAlias }\n");
      script.append("}\n");
      if (StringUtils.hasText(targetIp)) {
        script.append("if (-not $adapter) {\n");
        script.append("  $adapter = (Get-NetIPAddress -AddressFamily IPv4 -IPAddress '")
            .append(targetIp)
            .append("' -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty InterfaceAlias)\n");
        script.append("}\n");
      }
      script.append("if (-not $adapter) {\n");
      script.append("  $adapter = (Get-NetRoute -DestinationPrefix '0.0.0.0/0' -ErrorAction SilentlyContinue | ");
      script.append("Sort-Object RouteMetric,InterfaceMetric | Select-Object -First 1 -ExpandProperty InterfaceAlias)\n");
      script.append("}\n");
      script.append("if (-not $adapter) {\n");
      script.append("  $adapter = (Get-NetAdapter -ErrorAction SilentlyContinue | ");
      script.append("Where-Object { $_.Status -eq 'Up' } | Select-Object -First 1 -ExpandProperty Name)\n");
      script.append("}\n");
      script.append("if (-not $adapter) { exit 1 }\n");
      script.append("Write-Output $adapter\n");
      output = runProbeCommand(job, credential, credentialSecret,
          powershellEncodedCommand(script.toString()),
          "Detect network adapter", logBuilder);
    } else {
      StringBuilder command = new StringBuilder("iface=\"\"; ");
      if (StringUtils.hasText(targetIp)) {
        command.append("iface=$(ip -o -4 addr show | awk '$4 ~ /^")
            .append(targetIp)
            .append("\\// {print $2; exit}'); ");
      }
      if (StringUtils.hasText(routeHost)) {
        command.append("if [ -z \"$iface\" ]; then ")
            .append("iface=$(ip route get ")
            .append(routeHost)
            .append(" 2>/dev/null | awk '/dev/ {for(i=1;i<=NF;i++) if($i==\"dev\"){print $(i+1); exit}}'); ")
            .append("fi; ");
      }
      command.append("if [ -z \"$iface\" ]; then iface=$(ip route show default 2>/dev/null | awk '{print $5; exit}'); fi; ")
          .append("if [ -z \"$iface\" ]; then iface=$(ip -o link show | awk -F': ' '$2 !~ /lo/ {print $2; exit}'); fi; ")
          .append("[ -n \"$iface\" ] && echo \"$iface\" || exit 1");
      output = runProbeCommand(job, credential, credentialSecret, bashCommand(command.toString()),
          "Detect network adapter", logBuilder);
    }

    String adapter = extractAdapterFromOutput(output);
    if (!StringUtils.hasText(adapter)) {
      throw new ProvisioningException("Failed to detect network adapter");
    }
    return adapter;
  }

  private String runProbeCommand(ProvisioningJob job,
      ProvisioningCredential credential,
      String credentialSecret,
      String command,
      String step,
      StringBuilder logBuilder) {
    ensureNotCancelled(job.getId(), "Provisioning cancelled before step: " + step);
    appendLog(logBuilder, "STEP: " + step);
    saveLog(job, logBuilder);
    SshRemoteExecutor.RemoteCommandResult result = sshRemoteExecutor.execute(
        job.getTargetHost(),
        job.getTargetPort(),
        credential.getUsername(),
        credentialSecret,
        command);
    ensureNotCancelled(job.getId(), "Provisioning cancelled during step: " + step);

    String normalizedOutput = normalizeRemoteOutput(result.output());
    if (StringUtils.hasText(normalizedOutput)) {
      appendLog(logBuilder, normalizedOutput.trim());
      saveLog(job, logBuilder);
    }
    if (result.exitCode() != 0) {
      throw new ProvisioningException(
          "Step failed [" + step + "], ssh exit code: " + result.exitCode());
    }
    return normalizedOutput;
  }

  private int parsePortFromOutput(String output, int fallbackStart) {
    if (StringUtils.hasText(output)) {
      String[] lines = output.split("\\R");
      for (String line : lines) {
        String trimmed = line.trim();
        if (trimmed.matches("\\d+")) {
          int parsed = Integer.parseInt(trimmed);
          if (parsed >= fallbackStart && parsed <= MAX_PORT) {
            return parsed;
          }
        }
      }
    }
    throw new ProvisioningException(
        "Failed to detect free machine port in range " + fallbackStart + "-" + MAX_PORT);
  }

  private String extractFirstNonBlankLine(String output) {
    if (!StringUtils.hasText(output)) {
      return "";
    }
    String[] lines = output.split("\\R");
    for (String line : lines) {
      String trimmed = line.trim();
      if (StringUtils.hasText(trimmed) && !isCliXmlNoise(trimmed)) {
        return trimmed;
      }
    }
    return "";
  }

  private String extractAdapterFromOutput(String output) {
    if (!StringUtils.hasText(output)) {
      return "";
    }
    String[] lines = output.split("\\R");
    String candidate = "";
    for (String line : lines) {
      String trimmed = line.trim();
      if (!StringUtils.hasText(trimmed)) {
        continue;
      }
      if (isCliXmlNoise(trimmed)) {
        continue;
      }
      candidate = trimmed;
    }
    return candidate;
  }

  private String bashCommand(String command) {
    return "bash -lc \"" + escapeForDoubleQuotedShell(command) + "\"";
  }

  private String powershellEncodedCommand(String script) {
    String normalizedScript = "$ProgressPreference='SilentlyContinue'; "
        + "$InformationPreference='SilentlyContinue'; "
        + "$ErrorActionPreference='Stop'; "
        + script;
    String encodedScript = Base64.getEncoder()
        .encodeToString(normalizedScript.getBytes(StandardCharsets.UTF_16LE));
    return "powershell -NoProfile -NonInteractive -ExecutionPolicy Bypass"
        + " -EncodedCommand " + encodedScript;
  }

  private String normalizeRemoteOutput(String output) {
    if (!StringUtils.hasText(output)) {
      return output;
    }
    StringBuilder cleaned = new StringBuilder();
    String[] lines = output.split("\\R");
    for (String line : lines) {
      String trimmed = line.trim();
      if (isCliXmlNoise(trimmed)) {
        continue;
      }
      cleaned.append(line).append(System.lineSeparator());
    }
    return cleaned.toString().trim();
  }

  private boolean isCliXmlNoise(String line) {
    if (!StringUtils.hasText(line)) {
      return false;
    }
    String lower = line.toLowerCase();
    return lower.startsWith("#< clixml")
        || lower.startsWith("<objs ")
        || lower.startsWith("<obj ")
        || lower.startsWith("<tn ")
        || lower.startsWith("<tnref ")
        || lower.startsWith("<ms>")
        || lower.startsWith("<i64 ")
        || lower.startsWith("<pr ")
        || lower.startsWith("<av>")
        || lower.startsWith("<ai>")
        || lower.startsWith("<pi>")
        || lower.startsWith("<pc>")
        || lower.startsWith("<t>")
        || lower.startsWith("<sr>")
        || lower.startsWith("<sd>")
        || lower.contains("http://schemas.microsoft.com/powershell/2004/04")
        || lower.startsWith("warning:")
        || lower.contains("permanently added")
        || lower.contains("known hosts");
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

  private String normalizeConfiguredConfigPath(String path, ProvisioningTargetOs targetOs) {
    if (!StringUtils.hasText(path)) {
      return path;
    }
    String trimmed = path.trim();
    if (targetOs == ProvisioningTargetOs.WINDOWS) {
      if (trimmed.endsWith("\\") || trimmed.endsWith("/")) {
        return trimmed + DEFAULT_CONFIG_FILE_NAME;
      }
      return trimmed;
    }
    if (trimmed.endsWith("/")) {
      return trimmed + DEFAULT_CONFIG_FILE_NAME;
    }
    return trimmed;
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

  private int resolveMachinePort(Integer machinePort) {
    if (machinePort == null) {
      return DEFAULT_MACHINE_PORT;
    }
    if (machinePort < 1 || machinePort > MAX_PORT) {
      throw new ProvisioningException("machinePort must be between 1 and " + MAX_PORT);
    }
    return machinePort;
  }

  private String resolveAdapter(ProvisioningJobCreateDto request) {
    if (StringUtils.hasText(request.getAdapter())) {
      return request.getAdapter().trim();
    }
    return AUTO_ADAPTER_PLACEHOLDER;
  }

  private String resolveClientDownloadUrl(ProvisioningJobCreateDto request) {
    if (StringUtils.hasText(request.getClientDownloadUrl())) {
      return request.getClientDownloadUrl().trim();
    }
    return resolveLatestReleaseClientDownloadUrl(request.getTargetOs());
  }

  private String resolveLatestReleaseClientDownloadUrl(ProvisioningTargetOs targetOs) {
    return resolveLatestClientRelease(targetOs).downloadUrl();
  }

  public LatestClientRelease resolveLatestClientRelease(ProvisioningTargetOs targetOs) {
    try {
      JsonNode releaseJson = fetchLatestReleaseJson();
      return new LatestClientRelease(
          normalizeClientVersion(extractReleaseVersion(releaseJson)),
          findClientAssetUrl(releaseJson, targetOs));
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new ProvisioningException("Failed to resolve clientDownloadUrl from latest release", e);
    } catch (IllegalArgumentException e) {
      throw new ProvisioningException(
          "Invalid provisioning.client.download.latest-release-api-url", e);
    }
  }

  private JsonNode fetchLatestReleaseJson() throws IOException, InterruptedException {
    String resolvedLatestReleaseApiUrl = configuredLatestReleaseApiUrl();
    if (!StringUtils.hasText(resolvedLatestReleaseApiUrl)) {
      throw new ProvisioningException(
          "clientDownloadUrl is not provided and latest release API is not configured. "
              + "Set provisioning.client.download.latest-release-api-url");
    }

    HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
        .uri(URI.create(resolvedLatestReleaseApiUrl))
        .timeout(Duration.ofSeconds(LATEST_RELEASE_HTTP_TIMEOUT_SEC))
        .header("Accept", "application/json")
        .GET();
    String resolvedPrivateToken = configuredLatestReleasePrivateToken();
    if (StringUtils.hasText(resolvedPrivateToken)) {
      requestBuilder.header("PRIVATE-TOKEN", resolvedPrivateToken);
    }

    HttpResponse<String> response = httpClient.send(
        requestBuilder.build(),
        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      throw new ProvisioningException(
          "Failed to fetch latest release metadata. HTTP " + response.statusCode());
    }
    return objectMapper.readTree(response.body());
  }

  private String extractReleaseVersion(JsonNode releaseJson) {
    String tagName = releaseJson.path("tag_name").asText("");
    if (StringUtils.hasText(tagName)) {
      return tagName;
    }
    String name = releaseJson.path("name").asText("");
    if (StringUtils.hasText(name)) {
      return name;
    }
    throw new ProvisioningException("Latest release response does not contain tag_name/name");
  }

  public String normalizeClientVersion(String version) {
    if (!StringUtils.hasText(version)) {
      return null;
    }
    String normalized = version.trim();
    if (normalized.startsWith("v") || normalized.startsWith("V")) {
      normalized = normalized.substring(1);
    }
    return normalized;
  }

  private String findClientAssetUrl(JsonNode releaseJson, ProvisioningTargetOs targetOs) {
    String targetAssetName = targetOs == ProvisioningTargetOs.WINDOWS
        ? configuredLatestReleaseWindowsAssetName()
        : configuredLatestReleaseLinuxAssetName();
    String targetFileName = targetOs == ProvisioningTargetOs.WINDOWS
        ? configuredLatestReleaseWindowsFileName()
        : configuredLatestReleaseLinuxFileName();

    JsonNode links = releaseJson.path("assets").path("links");
    if (!links.isArray()) {
      throw new ProvisioningException("Latest release response does not contain assets.links");
    }

    String matchedByName = null;
    String matchedByFile = null;
    for (JsonNode link : links) {
      String name = link.path("name").asText("");
      String url = link.path("url").asText("");
      String directAssetUrl = link.path("direct_asset_url").asText("");
      String candidateUrl = StringUtils.hasText(url) ? url : directAssetUrl;
      if (!StringUtils.hasText(candidateUrl)) {
        continue;
      }
      String absoluteUrl = normalizeReleaseAssetUrl(candidateUrl);
      if (StringUtils.hasText(targetAssetName)
          && name.equalsIgnoreCase(targetAssetName.trim())) {
        matchedByName = absoluteUrl;
        break;
      }
      if (StringUtils.hasText(targetFileName)
          && absoluteUrl.endsWith("/" + targetFileName.trim())) {
        matchedByFile = absoluteUrl;
      }
    }

    if (StringUtils.hasText(matchedByName)) {
      return matchedByName;
    }
    if (StringUtils.hasText(matchedByFile)) {
      return matchedByFile;
    }

    throw new ProvisioningException(
        "Latest release does not contain required client asset for " + targetOs);
  }

  private String normalizeReleaseAssetUrl(String rawUrl) {
    if (!StringUtils.hasText(rawUrl)) {
      return rawUrl;
    }
    String trimmed = rawUrl.trim();
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
      return trimmed;
    }
    String resolvedLatestReleaseApiUrl = configuredLatestReleaseApiUrl();
    if (!StringUtils.hasText(resolvedLatestReleaseApiUrl)) {
      throw new ProvisioningException(
          "Relative release asset URL cannot be resolved because latest release API URL is empty");
    }
    URI baseUri = URI.create(resolvedLatestReleaseApiUrl);
    return baseUri.resolve(trimmed).toString();
  }

  private String resolveTargetIpv4(String targetHost) {
    if (!StringUtils.hasText(targetHost)) {
      return null;
    }
    String normalized = targetHost.trim();
    if (normalized.matches("^\\d{1,3}(\\.\\d{1,3}){3}$")) {
      return normalized;
    }
    try {
      InetAddress address = InetAddress.getByName(normalized);
      String hostAddress = address.getHostAddress();
      if (hostAddress != null && hostAddress.matches("^\\d{1,3}(\\.\\d{1,3}){3}$")) {
        return hostAddress;
      }
    } catch (Exception ignored) {
      // Best effort only.
    }
    return null;
  }

  private String safeServerHostForRoute(String serverUrl) {
    if (!StringUtils.hasText(serverUrl)) {
      return null;
    }
    String host = null;
    try {
      URI uri = new URI(serverUrl.trim());
      host = uri.getHost();
      if (!StringUtils.hasText(host)) {
        host = uri.getAuthority();
      }
    } catch (URISyntaxException ignored) {
      // Fallback below.
    }
    if (!StringUtils.hasText(host)) {
      host = serverUrl.trim();
      int schemeDelimiter = host.indexOf("://");
      if (schemeDelimiter >= 0 && schemeDelimiter + 3 < host.length()) {
        host = host.substring(schemeDelimiter + 3);
      }
      int pathDelimiter = host.indexOf('/');
      if (pathDelimiter > 0) {
        host = host.substring(0, pathDelimiter);
      }
      int atDelimiter = host.lastIndexOf('@');
      if (atDelimiter >= 0 && atDelimiter + 1 < host.length()) {
        host = host.substring(atDelimiter + 1);
      }
      int colonDelimiter = host.lastIndexOf(':');
      if (colonDelimiter > 0 && host.indexOf(':') == colonDelimiter) {
        host = host.substring(0, colonDelimiter);
      }
    }
    if (!StringUtils.hasText(host)) {
      return null;
    }
    String normalized = host.trim();
    if (!normalized.matches("^[A-Za-z0-9.-]+$")) {
      return null;
    }
    return normalized;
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

  private String configuredLatestReleaseApiUrl() {
    return configuredProperty(
        latestReleaseApiUrl,
        "provisioning.client.download.latest-release-api-url",
        "PROVISIONING_CLIENT_LATEST_RELEASE_API_URL");
  }

  private String configuredLatestReleasePrivateToken() {
    return configuredProperty(
        latestReleasePrivateToken,
        "provisioning.client.download.private-token",
        "PROVISIONING_CLIENT_RELEASE_PRIVATE_TOKEN");
  }

  private String configuredLatestReleaseLinuxAssetName() {
    return configuredProperty(
        latestReleaseLinuxAssetName,
        "provisioning.client.download.asset-name-linux",
        "PROVISIONING_CLIENT_RELEASE_ASSET_LINUX");
  }

  private String configuredLatestReleaseWindowsAssetName() {
    return configuredProperty(
        latestReleaseWindowsAssetName,
        "provisioning.client.download.asset-name-windows",
        "PROVISIONING_CLIENT_RELEASE_ASSET_WINDOWS");
  }

  private String configuredLatestReleaseLinuxFileName() {
    return configuredProperty(
        latestReleaseLinuxFileName,
        "provisioning.client.download.file-name-linux",
        "PROVISIONING_CLIENT_RELEASE_FILE_LINUX");
  }

  private String configuredLatestReleaseWindowsFileName() {
    return configuredProperty(
        latestReleaseWindowsFileName,
        "provisioning.client.download.file-name-windows",
        "PROVISIONING_CLIENT_RELEASE_FILE_WINDOWS");
  }

  private String configuredProperty(String injectedValue, String propertyName, String envName) {
    if (StringUtils.hasText(injectedValue)) {
      return injectedValue.trim();
    }
    String propertyValue = environment.getProperty(propertyName);
    if (StringUtils.hasText(propertyValue)) {
      return propertyValue.trim();
    }
    String envValue = environment.getProperty(envName);
    if (StringUtils.hasText(envValue)) {
      return envValue.trim();
    }
    return null;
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
    if (isCancelledOrDeleted(job.getId())) {
      return;
    }
    job.setExecutionLog(logBuilder.toString());
    provisioningJobRepository.save(job);
  }

  private void ensureNotCancelled(Long jobId, String message) {
    if (isCancelledOrDeleted(jobId)) {
      throw new ProvisioningJobCancelledException(message);
    }
  }

  private boolean jobExists(Long jobId) {
    return jobId != null && provisioningJobRepository.existsById(jobId);
  }

  private boolean isCancelledOrDeleted(Long jobId) {
    if (jobId == null) {
      return false;
    }
    return cancelledJobIds.contains(jobId) || !jobExists(jobId);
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

  public record LatestClientRelease(String version, String downloadUrl) {
  }

  private static class ProvisioningJobCancelledException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    ProvisioningJobCancelledException(String message) {
      super(message);
    }
  }
}
