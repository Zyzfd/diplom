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
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ClientUpdateService {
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
    PCClientUpdateStatusDto status = getStatus(pcId);
    if (!Boolean.TRUE.equals(status.getUpdateAvailable())) {
      status.setMessage("ClientMachine is already up to date");
      return status;
    }
    if (!StringUtils.hasText(status.getDownloadUrl())) {
      throw new ClientUpdateException("Latest ClientMachine download URL is empty");
    }

    ProvisioningJobSshUpdateInfo provisioningJob = resolveProvisioningJob(pc);
    ProvisioningCredential credential = provisioningCredentialService
        .findEntityById(provisioningJob.credentialId());
    String credentialSecret = provisioningCredentialService.decryptSecret(credential);
    String command = buildUpdateCommand(provisioningJob, credential, credentialSecret,
        status.getDownloadUrl());
    String targetHost = StringUtils.hasText(pc.getIp()) ? pc.getIp() : provisioningJob.targetHost();

    SshRemoteExecutor.RemoteCommandResult result = sshRemoteExecutor.execute(
        targetHost,
        provisioningJob.targetPort(),
        credential.getUsername(),
        credential.getAuthType(),
        credentialSecret,
        command);

    if (result.exitCode() != 0) {
      String output = result.output() == null ? "" : result.output().toLowerCase();
      if (output.contains("sudo: a password is required")
          || output.contains("sudo: no tty present and no askpass program specified")
          || output.contains("sorry, try again")) {
        throw new ClientUpdateException(
            "Client update via SSH failed: sudo password is required or incorrect");
      }
      throw new ClientUpdateException(
          "Client update via SSH failed (ssh exit code " + result.exitCode() + "): "
              + cut(result.output(), 4000));
    }
    status.setMessage(buildSuccessMessage(result.output()));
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
      String credentialSecret, String downloadUrl) {
    if (job.targetOs() == ProvisioningTargetOs.WINDOWS) {
      return buildWindowsUpdateCommand(job, downloadUrl);
    }
    return wrapLinuxCommand(buildLinuxUpdateCommand(job, downloadUrl),
        job.useSudo(),
        resolveSudoPassword(credential, credentialSecret));
  }

  private String buildLinuxUpdateCommand(ProvisioningJobSshUpdateInfo job, String downloadUrl) {
    String installDir = parentPath(job.clientInstallPath(), ProvisioningTargetOs.LINUX);
    String installPath = escapeForDoubleQuotedShell(job.clientInstallPath());
    String tempPath = installPath + ".new";
    String configPath = escapeForDoubleQuotedShell(job.configPath());
    String serviceName = escapeForDoubleQuotedShell(job.serviceName());

    return "mkdir -p \"" + escapeForDoubleQuotedShell(installDir) + "\""
        + " && curl -fsSL \"" + escapeForDoubleQuotedShell(downloadUrl) + "\" -o \"" + tempPath
        + "\""
        + " && header=$(od -An -tx1 -N4 \"" + tempPath + "\" | tr -d '[:space:]')"
        + " && if [ \"$header\" != \"7f454c46\" ]; then "
        + "echo 'Downloaded file is not a Linux ELF binary:' >&2; "
        + "head -n 5 \"" + tempPath + "\" >&2; "
        + "rm -f \"" + tempPath + "\"; "
        + "exit 1; "
        + "fi"
        + " && chmod +x \"" + tempPath + "\""
        + " && mv -f \"" + tempPath + "\" \"" + installPath + "\""
        + " && if command -v systemctl >/dev/null 2>&1 && [ -d /run/systemd/system ]; then "
        + "systemctl restart \"" + serviceName + ".service\"; "
        + "elif command -v rc-service >/dev/null 2>&1; then "
        + "(rc-service \"" + serviceName + "\" restart >/dev/null 2>&1"
        + " || rc-service \"" + serviceName + "\" start); "
        + "else "
        + "nohup \"" + installPath + "\" --config \"" + configPath + "\" >/dev/null 2>&1 & "
        + "fi";
  }

  private String buildWindowsUpdateCommand(ProvisioningJobSshUpdateInfo job, String downloadUrl) {
    StringBuilder script = new StringBuilder();
    script.append("$serviceName = '").append(escapePowershellSingleQuote(job.serviceName()))
        .append("'\n");
    script.append("$installPath = '")
        .append(escapePowershellSingleQuote(job.clientInstallPath()))
        .append("'\n");
    script.append("$configPath = '").append(escapePowershellSingleQuote(job.configPath()))
        .append("'\n");
    script.append("$downloadUrl = '").append(escapePowershellSingleQuote(downloadUrl))
        .append("'\n");
    script.append("$tempPath = $installPath + '.new'\n");
    script.append("New-Item -ItemType Directory -Path (Split-Path -Path $installPath) -Force | Out-Null\n");
    script.append("Invoke-WebRequest -Uri $downloadUrl -OutFile $tempPath -UseBasicParsing\n");
    script.append("$bytes = [System.IO.File]::ReadAllBytes($tempPath)\n");
    script.append("if ($bytes.Length -lt 2 -or $bytes[0] -ne 0x4D -or $bytes[1] -ne 0x5A) {\n");
    script.append("  throw 'Downloaded file is not a Windows executable'\n");
    script.append("}\n");
    script.append("if (Get-Service -Name $serviceName -ErrorAction SilentlyContinue) {\n");
    script.append("  try {\n");
    script.append("    Stop-Service -Name $serviceName -Force -ErrorAction SilentlyContinue\n");
    script.append("  } catch {\n");
    script.append("  }\n");
    script.append("}\n");
    script.append("Move-Item -Force -LiteralPath $tempPath -Destination $installPath\n");
    script.append("if (Get-Service -Name $serviceName -ErrorAction SilentlyContinue) {\n");
    script.append("  Start-Service -Name $serviceName\n");
    script.append("} else {\n");
    script.append("  Start-Process -FilePath $installPath -ArgumentList @('--config', $configPath) | Out-Null\n");
    script.append("}\n");
    script.append("Write-Output 'ClientMachine updated via SSH'\n");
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

  private String buildSuccessMessage(String output) {
    String suffix = cut(output, 4000);
    if (StringUtils.hasText(suffix)) {
      return "ClientMachine updated via SSH. Version will refresh after the next registration.\n"
          + suffix;
    }
    return "ClientMachine updated via SSH. Version will refresh after the next registration.";
  }

  private String cut(String value, int maxLength) {
    if (!StringUtils.hasText(value) || value.length() <= maxLength) {
      return value;
    }
    return value.substring(value.length() - maxLength);
  }
}
