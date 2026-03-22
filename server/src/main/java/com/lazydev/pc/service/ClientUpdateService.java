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
  private static final String WINDOWS_SERVICE_DEPENDENCIES = "Tcpip/NlaSvc";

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
    String command = buildUpdateCommand(provisioningJob, credential, credentialSecret,
        status.getDownloadUrl(), effectiveInstallPath);
    log.info("Executing client update via SSH: pcId={}, host={}, port={}, username={}, authType={}",
        pc.getId(), targetHost, provisioningJob.targetPort(), credential.getUsername(),
        credential.getAuthType());

    SshRemoteExecutor.RemoteCommandResult result = sshRemoteExecutor.execute(
        targetHost,
        provisioningJob.targetPort(),
        credential.getUsername(),
        credential.getAuthType(),
        credentialSecret,
        command);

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
    if (job.targetOs() == ProvisioningTargetOs.WINDOWS) {
      return buildWindowsUpdateCommand(job, downloadUrl, effectiveInstallPath);
    }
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

  private String buildWindowsUpdateCommand(ProvisioningJobSshUpdateInfo job, String downloadUrl,
      String effectiveInstallPath) {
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
    script.append("$serviceStopped = $false\n");
    script.append("$serviceExists = $false\n");
    script.append("try {\n");
    script.append("  Write-Step 'Starting Windows client update'\n");
    script.append("  Write-Step ('Install path: ' + $installPath)\n");
    script.append("  Write-Step ('Service name: ' + $serviceName)\n");
    script.append("  Write-Step ('Download URL: ' + $downloadUrl)\n");
    script.append("  New-Item -ItemType Directory -Path (Split-Path -Path $installPath) -Force | Out-Null\n");
    script.append("  Write-Step 'Ensured install directory exists'\n");
    script.append("  $service = Get-Service -Name $serviceName -ErrorAction SilentlyContinue\n");
    script.append("  if ($service) {\n");
    script.append("    $serviceExists = $true\n");
    script.append("    Write-Step 'Stopping Windows service before download'\n");
    script.append("    try {\n");
    script.append("      if ($service.Status -ne [System.ServiceProcess.ServiceControllerStatus]::Stopped) {\n");
    script.append("        Stop-Service -Name $serviceName -Force -ErrorAction SilentlyContinue\n");
    script.append("        $service.WaitForStatus([System.ServiceProcess.ServiceControllerStatus]::Stopped, (New-TimeSpan -Seconds 30))\n");
    script.append("      }\n");
    script.append("      $serviceStopped = $true\n");
    script.append("      Write-Step 'Windows service stopped'\n");
    script.append("    } catch {\n");
    script.append("      Write-Step ('Stop-Service failed: ' + $_.Exception.Message)\n");
    script.append("      throw\n");
    script.append("    }\n");
    script.append("  } else {\n");
    script.append("    Write-Step 'Windows service not found, update will recreate it'\n");
    script.append("  }\n");
    script.append("  Invoke-WebRequest -Uri $downloadUrl -OutFile $tempPath -UseBasicParsing\n");
    script.append("  Write-Step ('Download completed to ' + $tempPath)\n");
    script.append("  $bytes = [System.IO.File]::ReadAllBytes($tempPath)\n");
    script.append("  if ($bytes.Length -lt 2) {\n");
    script.append("    throw 'Downloaded file is too small to be a Windows executable'\n");
    script.append("  }\n");
    script.append("  $header = '{0:X2}{1:X2}' -f $bytes[0], $bytes[1]\n");
    script.append("  Write-Step ('Binary header: ' + $header)\n");
    script.append("  if ($bytes[0] -ne 0x4D -or $bytes[1] -ne 0x5A) {\n");
    script.append("    throw 'Downloaded file is not a Windows executable'\n");
    script.append("  }\n");
    script.append("  Write-Step 'Validated Windows executable'\n");
    script.append("  if (Test-Path -LiteralPath $backupPath) {\n");
    script.append("    Remove-Item -LiteralPath $backupPath -Force -ErrorAction SilentlyContinue\n");
    script.append("  }\n");
    script.append("  if (Test-Path -LiteralPath $installPath) {\n");
    script.append("    Move-Item -Force -LiteralPath $installPath -Destination $backupPath\n");
    script.append("  }\n");
    script.append("  Move-Item -Force -LiteralPath $tempPath -Destination $installPath\n");
    script.append("  Write-Step 'Replaced installed binary'\n");
    script.append("  $binaryPath = ('\"{0}\" --service --service-name \"{1}\" --config \"{2}\"' -f $installPath, $serviceName, $configPath)\n");
    script.append("  if ($serviceExists -and (Get-Service -Name $serviceName -ErrorAction SilentlyContinue)) {\n");
    script.append("    Write-Step 'Updating existing Windows service configuration'\n");
    script.append("    sc.exe config $serviceName binPath= $binaryPath | Out-Null\n");
    script.append("  } else {\n");
    script.append("    Write-Step 'Creating or repairing Windows service after update'\n");
    script.append("    if (Get-ScheduledTask -TaskName $serviceName -ErrorAction SilentlyContinue) {\n");
    script.append("      Unregister-ScheduledTask -TaskName $serviceName -Confirm:$false | Out-Null\n");
    script.append("    }\n");
    script.append("    New-Service -Name $serviceName -BinaryPathName $binaryPath -DisplayName $serviceName -StartupType Automatic | Out-Null\n");
    script.append("    $serviceExists = $true\n");
    script.append("  }\n");
    script.append("  sc.exe description $serviceName 'Remote Administration ClientMachine service' | Out-Null\n");
    script.append("  sc.exe config $serviceName start= delayed-auto | Out-Null\n");
    script.append("  sc.exe config $serviceName depend= ")
        .append(WINDOWS_SERVICE_DEPENDENCIES)
        .append(" | Out-Null\n");
    script.append("  Write-Step 'Windows service configuration updated'\n");
    script.append("  Write-Step 'Starting Windows service after update'\n");
    script.append("  Start-Service -Name $serviceName\n");
    script.append("  $serviceStopped = $false\n");
    script.append("  Write-Step 'Windows service started'\n");
    script.append("  Write-Step 'Windows client update completed'\n");
    script.append("} catch {\n");
    script.append("  Write-Step ('FAILED: ' + $_.Exception.Message)\n");
    script.append("  if ($serviceStopped -and (Get-Service -Name $serviceName -ErrorAction SilentlyContinue)) {\n");
    script.append("    try {\n");
    script.append("      Write-Step 'Attempting to restore Windows service after failure'\n");
    script.append("      Start-Service -Name $serviceName\n");
    script.append("      Write-Step 'Windows service restore requested'\n");
    script.append("    } catch {\n");
    script.append("      Write-Step ('Restore warning: ' + $_.Exception.Message)\n");
    script.append("    }\n");
    script.append("  }\n");
    script.append("  if ((Test-Path -LiteralPath $backupPath) -and -not (Test-Path -LiteralPath $installPath)) {\n");
    script.append("    try {\n");
    script.append("      Move-Item -Force -LiteralPath $backupPath -Destination $installPath\n");
    script.append("      Write-Step 'Restored previous client binary after failure'\n");
    script.append("    } catch {\n");
    script.append("      Write-Step ('Binary restore warning: ' + $_.Exception.Message)\n");
    script.append("    }\n");
    script.append("  }\n");
    script.append("  throw\n");
    script.append("}\n");
    return powershellEncodedCommand(script.toString());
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
