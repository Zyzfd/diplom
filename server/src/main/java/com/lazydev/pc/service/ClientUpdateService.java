package com.lazydev.pc.service;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCClientUpdateStatusDto;
import com.lazydev.provisioning.model.ProvisioningCredential;
import com.lazydev.provisioning.model.ProvisioningCredentialAuthType;
import com.lazydev.provisioning.model.ProvisioningJobStatus;
import com.lazydev.provisioning.model.ProvisioningTargetOs;
import com.lazydev.provisioning.repository.ProvisioningJobRepository;
import com.lazydev.provisioning.repository.ProvisioningJobSshUpdateInfo;
import com.lazydev.provisioning.service.ProvisioningCredentialService;
import com.lazydev.provisioning.service.ProvisioningJobService;
import com.lazydev.provisioning.service.SshRemoteExecutor;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Log4j2
public class ClientUpdateService {
  private static final int CLIENT_UPDATE_LOG_TAIL = 6000;

  private final PCService pcService;
  private final ProvisioningJobService provisioningJobService;
  private final ProvisioningJobRepository provisioningJobRepository;
  private final ProvisioningCredentialService provisioningCredentialService;
  private final SshRemoteExecutor sshRemoteExecutor;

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
    log.info("Client update requested: pcId={}, name={}, ip={}, os={}",
        pc.getId(), pc.getName(), pc.getIp(), pc.getOs());
    PCClientUpdateStatusDto status = getStatus(pcId);
    log.info("Client update status resolved: pcId={}, currentVersion={}, latestVersion={}, updateAvailable={}, downloadUrl={}",
        pc.getId(),
        status.getCurrentVersion(),
        status.getLatestVersion(),
        status.getUpdateAvailable(),
        status.getDownloadUrl());
    if (!Boolean.TRUE.equals(status.getUpdateAvailable())) {
      status.setMessage("ClientMachine is already up to date");
      return status;
    }
    if (!StringUtils.hasText(status.getDownloadUrl())) {
      throw new ClientUpdateException("Latest ClientMachine download URL is empty");
    }

    ProvisioningJobSshUpdateInfo provisioningJob = resolveProvisioningJob(pc);
    log.info("Client update provisioning resolved: pcId={}, provisioningJobId={}, targetHost={}, targetPort={}, targetOs={}, serviceName={}, installPath={}, configPath={}, useSudo={}",
        pc.getId(),
        provisioningJob.id(),
        provisioningJob.targetHost(),
        provisioningJob.targetPort(),
        provisioningJob.targetOs(),
        provisioningJob.serviceName(),
        provisioningJob.clientInstallPath(),
        provisioningJob.configPath(),
        provisioningJob.useSudo());
    ProvisioningCredential credential = provisioningCredentialService
        .findEntityById(provisioningJob.credentialId());
    String credentialSecret = provisioningCredentialService.decryptSecret(credential);
    String targetHost = StringUtils.hasText(pc.getIp()) ? pc.getIp() : provisioningJob.targetHost();
    String effectiveInstallPath = resolveEffectiveInstallPath(
        provisioningJob, credential, credentialSecret, status.getDownloadUrl(), targetHost);
    log.info("Client update install path resolved: pcId={}, configuredPath={}, effectivePath={}",
        pc.getId(), provisioningJob.clientInstallPath(), effectiveInstallPath);
    SshRemoteExecutor.RemoteCommandResult result;
    if (provisioningJob.targetOs() == ProvisioningTargetOs.WINDOWS) {
      result = executeWindowsUpdateViaSsh(
          pc,
          provisioningJob,
          credential,
          credentialSecret,
          status.getDownloadUrl(),
          effectiveInstallPath,
          targetHost);
    } else {
      String command = buildUpdateCommand(provisioningJob, credential, credentialSecret,
          status.getDownloadUrl(), effectiveInstallPath);
      log.info("Executing client update via SSH: pcId={}, host={}, port={}, username={}, authType={}",
          pc.getId(), targetHost, provisioningJob.targetPort(), credential.getUsername(),
          credential.getAuthType());
      result = sshRemoteExecutor.execute(
          targetHost,
          provisioningJob.targetPort(),
          credential.getUsername(),
          credential.getAuthType(),
          credentialSecret,
          command);
    }

    if (result.exitCode() != 0) {
      String output = result.output() == null ? "" : result.output().toLowerCase();
      String outputTail = cut(result.output(), CLIENT_UPDATE_LOG_TAIL);
      log.warn("Client update failed via SSH: pcId={}, host={}, exitCode={}, outputTail={}",
          pc.getId(), targetHost, result.exitCode(), outputTail);
      if (output.contains("sudo: a password is required")
          || output.contains("sudo: no tty present and no askpass program specified")
          || output.contains("sorry, try again")) {
        throw new ClientUpdateException(
            "Client update via SSH failed: sudo password is required or incorrect\n"
                + buildRemoteLogBlock(outputTail));
      }
      throw new ClientUpdateException(
          "Client update via SSH failed (ssh exit code " + result.exitCode() + ")\n"
              + buildExecutionSummary(pc, provisioningJob, status, credential.getUsername(),
                  targetHost, effectiveInstallPath)
              + buildRemoteLogBlock(outputTail));
    }
    log.info("Client update completed via SSH: pcId={}, host={}, outputTail={}",
        pc.getId(), targetHost, cut(result.output(), CLIENT_UPDATE_LOG_TAIL));
    status.setMessage(buildSuccessMessage(pc, provisioningJob, status, credential.getUsername(),
        targetHost, effectiveInstallPath, result.output()));
    return status;
  }

  private ProvisioningTargetOs resolveTargetOs(String osName) {
    if (StringUtils.hasText(osName) && osName.toLowerCase().contains("windows")) {
      return ProvisioningTargetOs.WINDOWS;
    }
    return ProvisioningTargetOs.LINUX;
  }

  private ProvisioningJobSshUpdateInfo resolveProvisioningJob(PC pc) {
    ProvisioningJobSshUpdateInfo matched = findLatestSucceeded(
        provisioningJobRepository.findSshUpdateInfoByTargetHostOrderByCreatedAtDesc(pc.getIp()));
    if (matched != null) {
      return matched;
    }
    if (StringUtils.hasText(pc.getName())) {
      matched = findLatestSucceeded(
          provisioningJobRepository.findSshUpdateInfoByPcNameIgnoreCaseOrderByCreatedAtDesc(
              pc.getName()));
      if (matched != null) {
        return matched;
      }
    }
    throw new ClientUpdateException(
        "No successful provisioning job found for PC " + pc.getName()
            + ". SSH update requires an existing provisioning record.");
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

  private String buildUpdateCommand(ProvisioningJobSshUpdateInfo job,
      ProvisioningCredential credential,
      String credentialSecret, String downloadUrl, String effectiveInstallPath) {
    return wrapLinuxCommand(buildLinuxUpdateCommand(job, downloadUrl, effectiveInstallPath),
        job.useSudo(),
        resolveSudoPassword(credential, credentialSecret));
  }

  private String buildLinuxUpdateCommand(ProvisioningJobSshUpdateInfo job, String downloadUrl,
      String effectiveInstallPath) {
    String installDir = parentPath(effectiveInstallPath, ProvisioningTargetOs.LINUX);
    String installPath = escapeForDoubleQuotedShell(effectiveInstallPath);
    String tempPath = installPath + ".new";
    String configPath = escapeForDoubleQuotedShell(job.configPath());
    String serviceName = escapeForDoubleQuotedShell(job.serviceName());

    return "set -eu; "
        + "log(){ printf '[client-update][%s] %s\\n' \"$(date -Iseconds)\" \"$1\"; }; "
        + "service_state=none; "
        + "cleanup(){ code=$?; if [ $code -ne 0 ]; then "
        + "log \"Update failed with exit code $code\"; "
        + "rm -f \"" + tempPath + "\" >/dev/null 2>&1 || true; "
        + "if [ \"$service_state\" = systemd-stopped ]; then "
        + "log \"Attempting to restore service via systemd after failure\"; "
        + "systemctl start \"" + serviceName + ".service\" >/dev/null 2>&1 || true; "
        + "fi; "
        + "if [ \"$service_state\" = openrc-stopped ]; then "
        + "log \"Attempting to restore service via OpenRC after failure\"; "
        + "rc-service \"" + serviceName + "\" start >/dev/null 2>&1 || true; "
        + "fi; "
        + "fi; }; "
        + "trap cleanup EXIT; "
        + "log \"Starting Linux client update\"; "
        + "log \"Install path: " + installPath + "\"; "
        + "log \"Service name: " + serviceName + "\"; "
        + "log \"Download URL: " + escapeForDoubleQuotedShell(downloadUrl) + "\"; "
        + "mkdir -p \"" + escapeForDoubleQuotedShell(installDir) + "\"; "
        + "log \"Ensured install directory exists\"; "
        + "if command -v systemctl >/dev/null 2>&1 && [ -d /run/systemd/system ]; then "
        + "service_state=systemd-stopped; "
        + "log \"Stopping service via systemd before download\"; "
        + "systemctl stop \"" + serviceName + ".service\"; "
        + "log \"Service stopped via systemd\"; "
        + "elif command -v rc-service >/dev/null 2>&1; then "
        + "service_state=openrc-stopped; "
        + "log \"Stopping service via OpenRC before download\"; "
        + "rc-service \"" + serviceName + "\" stop >/dev/null 2>&1 || true; "
        + "log \"Service stop requested via OpenRC\"; "
        + "fi; "
        + "curl -fsSL \"" + escapeForDoubleQuotedShell(downloadUrl) + "\" -o \"" + tempPath
        + "\"; "
        + "log \"Download completed to temporary file\"; "
        + "header=$(od -An -tx1 -N4 \"" + tempPath + "\" | tr -d '[:space:]'); "
        + "log \"Binary header: $header\"; "
        + "if [ \"$header\" != \"7f454c46\" ]; then "
        + "echo 'Downloaded file is not a Linux ELF binary:' >&2; "
        + "head -n 5 \"" + tempPath + "\" >&2; "
        + "rm -f \"" + tempPath + "\"; "
        + "exit 1; "
        + "fi; "
        + "log \"Validated Linux ELF binary\"; "
        + "chmod +x \"" + tempPath + "\"; "
        + "log \"Applied executable bit\"; "
        + "mv -f \"" + tempPath + "\" \"" + installPath + "\"; "
        + "log \"Replaced installed binary\"; "
        + "if [ \"$service_state\" = systemd-stopped ]; then "
        + "log \"Starting service via systemd after update\"; "
        + "systemctl start \"" + serviceName + ".service\"; "
        + "service_state=systemd-started; "
        + "log \"Service started via systemd\"; "
        + "elif [ \"$service_state\" = openrc-stopped ]; then "
        + "log \"Starting service via OpenRC after update\"; "
        + "if rc-service \"" + serviceName + "\" start >/dev/null 2>&1; then "
        + "service_state=openrc-started; "
        + "log \"Service started via OpenRC\"; "
        + "else "
        + "rc-service \"" + serviceName + "\" restart; "
        + "service_state=openrc-started; "
        + "log \"Service restarted via OpenRC\"; "
        + "fi; "
        + "else "
        + "log \"No service manager found, starting process directly\"; "
        + "nohup \"" + installPath + "\" --config \"" + configPath + "\" >/dev/null 2>&1 & "
        + "service_state=direct-started; "
        + "log \"Process started directly\"; "
        + "fi; "
        + "log \"Linux client update completed\"";
  }

  private SshRemoteExecutor.RemoteCommandResult executeWindowsUpdateViaSsh(PC pc,
      ProvisioningJobSshUpdateInfo job, ProvisioningCredential credential, String credentialSecret,
      String downloadUrl, String effectiveInstallPath, String targetHost) {
    StringBuilder output = new StringBuilder();
    List<String> commands = buildWindowsUpdateCommands(job, downloadUrl, effectiveInstallPath);
    for (int i = 0; i < commands.size(); i++) {
      String command = commands.get(i);
      log.info("Executing Windows client update step via SSH: pcId={}, host={}, stepIndex={}, totalSteps={}, commandLength={}",
          pc.getId(), targetHost, i + 1, commands.size(), command.length());
      SshRemoteExecutor.RemoteCommandResult result = sshRemoteExecutor.execute(
          targetHost,
          job.targetPort(),
          credential.getUsername(),
          credential.getAuthType(),
          credentialSecret,
          command);
      appendRemoteOutput(output, result.output());
      if (result.exitCode() != 0) {
        return new SshRemoteExecutor.RemoteCommandResult(result.exitCode(), output.toString());
      }
    }
    return new SshRemoteExecutor.RemoteCommandResult(0, output.toString());
  }

  private List<String> buildWindowsUpdateCommands(ProvisioningJobSshUpdateInfo job,
      String downloadUrl, String effectiveInstallPath) {
    return List.of(
        buildWindowsUpdateStepCommand(job, downloadUrl, effectiveInstallPath,
            """
                Write-Step 'Starting Windows client update'
                Write-Step ('Install path: ' + $installPath)
                Write-Step ('Service name: ' + $serviceName)
                Write-Step ('Download URL: ' + $downloadUrl)
                New-Item -ItemType Directory -Path (Split-Path -Path $installPath) -Force | Out-Null
                Write-Step 'Ensured install directory exists'
                Invoke-WebRequest -Uri $downloadUrl -OutFile $tempPath -UseBasicParsing
                Write-Step ('Download completed to ' + $tempPath)
                """),
        buildWindowsUpdateStepCommand(job, downloadUrl, effectiveInstallPath,
            """
                $bytes = [System.IO.File]::ReadAllBytes($tempPath)
                if ($bytes.Length -lt 2) {
                  throw 'Downloaded file is too small to be a Windows executable'
                }
                $header = '{0:X2}{1:X2}' -f $bytes[0], $bytes[1]
                Write-Step ('Binary header: ' + $header)
                if ($bytes[0] -ne 0x4D -or $bytes[1] -ne 0x5A) {
                  throw 'Downloaded file is not a Windows executable'
                }
                Write-Step 'Validated Windows executable'
                """),
        buildWindowsUpdateStepCommand(job, downloadUrl, effectiveInstallPath,
            """
                if (Get-Service -Name $serviceName -ErrorAction SilentlyContinue) {
                  Write-Step 'Stopping Windows service'
                  try {
                    Stop-Service -Name $serviceName -Force -ErrorAction SilentlyContinue
                    Write-Step 'Windows service stopped'
                  } catch {
                    Write-Step ('Stop-Service warning: ' + $_.Exception.Message)
                  }
                } else {
                  Write-Step 'Windows service not found, will start process directly'
                }
                """),
        buildWindowsUpdateStepCommand(job, downloadUrl, effectiveInstallPath,
            """
                if (Test-Path -LiteralPath $backupPath) {
                  Remove-Item -LiteralPath $backupPath -Force -ErrorAction SilentlyContinue
                }
                for ($i = 0; $i -lt 20; $i++) {
                  try {
                    if (Test-Path -LiteralPath $installPath) {
                      Move-Item -Force -LiteralPath $installPath -Destination $backupPath
                    }
                    Move-Item -Force -LiteralPath $tempPath -Destination $installPath
                    if (Test-Path -LiteralPath $backupPath) {
                      Remove-Item -LiteralPath $backupPath -Force -ErrorAction SilentlyContinue
                    }
                    break
                  } catch {
                    if ($i -ge 19) {
                      throw
                    }
                    Start-Sleep -Milliseconds 500
                  }
                }
                Write-Step 'Replaced installed binary'
                """),
        buildWindowsUpdateStepCommand(job, downloadUrl, effectiveInstallPath,
            """
                if (Get-Service -Name $serviceName -ErrorAction SilentlyContinue) {
                  Write-Step 'Starting Windows service'
                  Start-Service -Name $serviceName
                  Write-Step 'Windows service started'
                } else {
                  Write-Step 'Starting process directly with config file'
                  Start-Process -FilePath $installPath -ArgumentList @('--config', $configPath) | Out-Null
                  Write-Step 'Process started directly'
                }
                Write-Step 'Windows client update completed'
                """));
  }

  private String buildWindowsUpdateStepCommand(ProvisioningJobSshUpdateInfo job,
      String downloadUrl, String effectiveInstallPath, String body) {
    StringBuilder script = new StringBuilder();
    script.append("function Write-Step([string]$Message) {\n");
    script.append(
        "  Write-Output ('[client-update][{0}] {1}' -f (Get-Date -Format o), $Message)\n");
    script.append("}\n");
    script.append("$serviceName = '").append(escapePowershellSingleQuote(job.serviceName()))
        .append("'\n");
    script.append("$installPath = '")
        .append(escapePowershellSingleQuote(effectiveInstallPath))
        .append("'\n");
    script.append("$configPath = '").append(escapePowershellSingleQuote(job.configPath()))
        .append("'\n");
    script.append("$downloadUrl = '").append(escapePowershellSingleQuote(downloadUrl))
        .append("'\n");
    script.append("$tempPath = $installPath + '.new'\n");
    script.append("$backupPath = $installPath + '.bak'\n");
    script.append("try {\n");
    script.append(body);
    if (!body.endsWith("\n")) {
      script.append('\n');
    }
    script.append("} catch {\n");
    script.append("  Write-Step ('FAILED: ' + $_.Exception.Message)\n");
    script.append("  throw\n");
    script.append("}\n");
    return powershellEncodedCommand(script.toString());
  }

  private void appendRemoteOutput(StringBuilder output, String text) {
    if (!StringUtils.hasText(text)) {
      return;
    }
    String normalized = text.trim();
    if (!StringUtils.hasText(normalized)) {
      return;
    }
    if (output.length() > 0) {
      output.append(System.lineSeparator());
    }
    output.append(normalized);
  }

  private String resolveSudoPassword(ProvisioningCredential credential, String credentialSecret) {
    if (credential.getAuthType() == ProvisioningCredentialAuthType.SSH_PASSWORD) {
      return credentialSecret;
    }
    return null;
  }

  private String wrapLinuxCommand(String command, Boolean useSudo, String sudoPassword) {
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

  private String powershellEncodedCommand(String script) {
    String normalizedScript = "$ProgressPreference='SilentlyContinue'; "
        + "$InformationPreference='SilentlyContinue'; "
        + "$ErrorActionPreference='Stop'; "
        + script;
    String encodedScript = Base64.getEncoder()
        .encodeToString(normalizedScript.getBytes(java.nio.charset.StandardCharsets.UTF_16LE));
    return "powershell -NoProfile -NonInteractive -ExecutionPolicy Bypass"
        + " -EncodedCommand " + encodedScript;
  }

  private String escapeForDoubleQuotedShell(String value) {
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("$", "\\$")
        .replace("`", "\\`");
  }

  private String escapeForSingleQuotedShell(String value) {
    return value.replace("'", "'\"'\"'");
  }

  private String escapePowershellSingleQuote(String value) {
    return value.replace("'", "''");
  }

  private String parentPath(String path, ProvisioningTargetOs targetOs) {
    String separator = targetOs == ProvisioningTargetOs.WINDOWS ? "\\" : "/";
    int idx = path.lastIndexOf(separator);
    if (idx > 0) {
      return path.substring(0, idx);
    }
    return targetOs == ProvisioningTargetOs.WINDOWS ? "C:\\" : "/";
  }

  private String buildSuccessMessage(PC pc, ProvisioningJobSshUpdateInfo provisioningJob,
      PCClientUpdateStatusDto status, String username, String targetHost,
      String effectiveInstallPath, String output) {
    StringBuilder message = new StringBuilder();
    message.append("ClientMachine updated via SSH. Version will refresh after the next registration.\n");
    message.append(buildExecutionSummary(pc, provisioningJob, status, username, targetHost,
        effectiveInstallPath));
    String suffix = cut(output, 4000);
    if (StringUtils.hasText(suffix)) {
      message.append(buildRemoteLogBlock(suffix));
    }
    return message.toString().trim();
  }

  private String buildExecutionSummary(PC pc, ProvisioningJobSshUpdateInfo provisioningJob,
      PCClientUpdateStatusDto status, String username, String targetHost,
      String effectiveInstallPath) {
    return "PC: " + nullSafe(pc.getName()) + " (#" + pc.getId() + ")\n"
        + "Target: " + username + "@" + targetHost + ":" + provisioningJob.targetPort() + "\n"
        + "Provisioning job: #" + provisioningJob.id() + "\n"
        + "Target OS: " + provisioningJob.targetOs() + "\n"
        + "Configured install path: " + provisioningJob.clientInstallPath() + "\n"
        + "Effective install path: " + effectiveInstallPath + "\n"
        + "Config path: " + provisioningJob.configPath() + "\n"
        + "Service: " + provisioningJob.serviceName() + "\n"
        + "Current version: " + nullSafe(status.getCurrentVersion()) + "\n"
        + "Latest version: " + nullSafe(status.getLatestVersion()) + "\n";
  }

  private String resolveEffectiveInstallPath(ProvisioningJobSshUpdateInfo job,
      ProvisioningCredential credential, String credentialSecret, String downloadUrl,
      String targetHost) {
    String command = job.targetOs() == ProvisioningTargetOs.WINDOWS
        ? buildWindowsInstallPathProbeCommand(job, downloadUrl)
        : bashCommand(buildLinuxInstallPathProbeCommand(job, downloadUrl));
    try {
      SshRemoteExecutor.RemoteCommandResult result = sshRemoteExecutor.execute(
          targetHost,
          job.targetPort(),
          credential.getUsername(),
          credential.getAuthType(),
          credentialSecret,
          command);
      if (result.exitCode() != 0) {
        log.warn("Install path probe failed, using configured path: jobId={}, host={}, exitCode={}, output={}",
            job.id(), targetHost, result.exitCode(), cut(result.output(), 2000));
        return job.clientInstallPath();
      }
      String resolved = extractFirstNonBlankLine(result.output());
      if (!StringUtils.hasText(resolved)) {
        return job.clientInstallPath();
      }
      return resolved;
    } catch (RuntimeException e) {
      log.warn("Install path probe threw exception, using configured path: jobId={}, host={}, message={}",
          job.id(), targetHost, e.getMessage());
      return job.clientInstallPath();
    }
  }

  private String buildLinuxInstallPathProbeCommand(ProvisioningJobSshUpdateInfo job,
      String downloadUrl) {
    String configuredPath = escapeForDoubleQuotedShell(job.clientInstallPath());
    String serviceName = escapeForDoubleQuotedShell(job.serviceName());
    String downloadFileName = escapeForDoubleQuotedShell(fileNameFromUrl(downloadUrl));
    return "path=\"" + configuredPath + "\"; "
        + "service=\"" + serviceName + "\"; "
        + "download_name=\"" + downloadFileName + "\"; "
        + "if [ -d \"$path\" ]; then "
        + "for candidate in \"$path/$service\" \"$path/$download_name\" \"$path/clientmachine-linux\"; do "
        + "if [ -f \"$candidate\" ]; then printf '%s\\n' \"$candidate\"; exit 0; fi; "
        + "done; "
        + "printf '%s/%s\\n' \"$path\" \"$service\"; "
        + "else printf '%s\\n' \"$path\"; fi";
  }

  private String buildWindowsInstallPathProbeCommand(ProvisioningJobSshUpdateInfo job,
      String downloadUrl) {
    String serviceName = escapePowershellSingleQuote(job.serviceName());
    String configuredPath = escapePowershellSingleQuote(job.clientInstallPath());
    String downloadFileName = escapePowershellSingleQuote(fileNameFromUrl(downloadUrl));
    StringBuilder script = new StringBuilder();
    script.append("$path = '").append(configuredPath).append("'\n");
    script.append("$serviceName = '").append(serviceName).append("'\n");
    script.append("$downloadFileName = '").append(downloadFileName).append("'\n");
    script.append("if (Test-Path -LiteralPath $path -PathType Container) {\n");
    script.append("  $candidates = @(\n");
    script.append("    (Join-Path $path $serviceName),\n");
    script.append("    (Join-Path $path ($serviceName + '.exe')),\n");
    script.append("    (Join-Path $path $downloadFileName),\n");
    script.append("    (Join-Path $path 'ClientMachine.exe')\n");
    script.append("  )\n");
    script.append("  foreach ($candidate in $candidates) {\n");
    script.append("    if (Test-Path -LiteralPath $candidate -PathType Leaf) {\n");
    script.append("      Write-Output $candidate\n");
    script.append("      exit 0\n");
    script.append("    }\n");
    script.append("  }\n");
    script.append("  Write-Output (Join-Path $path ($serviceName + '.exe'))\n");
    script.append("} else {\n");
    script.append("  Write-Output $path\n");
    script.append("}\n");
    return powershellEncodedCommand(script.toString());
  }

  private String fileNameFromUrl(String value) {
    if (!StringUtils.hasText(value)) {
      return "";
    }
    String sanitized = value;
    int queryIndex = sanitized.indexOf('?');
    if (queryIndex >= 0) {
      sanitized = sanitized.substring(0, queryIndex);
    }
    int slashIndex = sanitized.lastIndexOf('/');
    if (slashIndex >= 0 && slashIndex + 1 < sanitized.length()) {
      return sanitized.substring(slashIndex + 1);
    }
    return sanitized;
  }

  private String bashCommand(String command) {
    return "bash -lc \"" + escapeForDoubleQuotedShell(command) + "\"";
  }

  private String extractFirstNonBlankLine(String output) {
    if (!StringUtils.hasText(output)) {
      return null;
    }
    return output.lines()
        .map(String::trim)
        .filter(StringUtils::hasText)
        .findFirst()
        .orElse(null);
  }

  private String buildRemoteLogBlock(String output) {
    if (!StringUtils.hasText(output)) {
      return "";
    }
    return "\nRemote log:\n" + output.trim() + "\n";
  }

  private String nullSafe(String value) {
    return StringUtils.hasText(value) ? value : "unknown";
  }

  private String cut(String value, int maxLength) {
    if (!StringUtils.hasText(value) || value.length() <= maxLength) {
      return value;
    }
    return value.substring(value.length() - maxLength);
  }
}
