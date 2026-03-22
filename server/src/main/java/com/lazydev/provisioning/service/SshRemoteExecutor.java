package com.lazydev.provisioning.service;

import com.lazydev.provisioning.model.ProvisioningCredentialAuthType;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@Log4j2
public class SshRemoteExecutor {
  private final int connectTimeoutSec;
  private final int commandTimeoutSec;

  public SshRemoteExecutor(
      @Value("${provisioning.ssh.connect-timeout-sec:15}") int connectTimeoutSec,
      @Value("${provisioning.ssh.command-timeout-sec:600}") int commandTimeoutSec) {
    this.connectTimeoutSec = connectTimeoutSec;
    this.commandTimeoutSec = commandTimeoutSec;
  }

  public RemoteCommandResult execute(String host, Integer port, String username,
      ProvisioningCredentialAuthType authType, String secret, String command) {
    return execute(host, port, username, authType, secret, command, commandTimeoutSec);
  }

  public RemoteCommandResult execute(String host, Integer port, String username,
      ProvisioningCredentialAuthType authType, String secret, String command, int timeoutSec) {
    Path keyFile = null;
    try {
      log.info("SSH command starting: host={}, port={}, username={}, authType={}, timeoutSec={}, commandLength={}",
          host, port, username, authType, timeoutSec, command == null ? 0 : command.length());
      List<String> sshCommand = new ArrayList<>();
      if (authType == ProvisioningCredentialAuthType.SSH_PRIVATE_KEY) {
        keyFile = Files.createTempFile("prov-ssh-", ".key");
        Files.writeString(keyFile, normalizePrivateKey(secret), StandardCharsets.UTF_8);
        setOwnerOnlyPermissions(keyFile);
        sshCommand = buildPrivateKeyCommand(host, port, username, keyFile, command);
      } else if (authType == ProvisioningCredentialAuthType.SSH_PASSWORD) {
        sshCommand = buildPasswordCommand(host, port, username, command);
      } else {
        throw new ProvisioningException("Unsupported SSH auth type: " + authType);
      }

      ProcessBuilder processBuilder = new ProcessBuilder(sshCommand);
      if (authType == ProvisioningCredentialAuthType.SSH_PASSWORD) {
        processBuilder.environment().put("SSHPASS", secret == null ? "" : secret);
      }
      processBuilder.redirectErrorStream(true);
      Process process = processBuilder.start();

      StringBuilder output = new StringBuilder();
      Thread reader = new Thread(() -> readOutput(process, output));
      reader.start();

      boolean finished = process.waitFor(timeoutSec, TimeUnit.SECONDS);
      if (!finished) {
        process.destroyForcibly();
        reader.join();
        log.warn("SSH command timed out: host={}, port={}, username={}, timeoutSec={}",
            host, port, username, timeoutSec);
        throw new ProvisioningException("SSH command timed out after " + timeoutSec + " seconds");
      }
      reader.join();

      int exitCode = process.exitValue();
      String outputText = output.toString();
      if (exitCode != 0 && authType == ProvisioningCredentialAuthType.SSH_PRIVATE_KEY
          && looksLikeInvalidPrivateKey(outputText)) {
        throw new ProvisioningException(
            "SSH private key cannot be loaded by ssh client. "
                + "Use raw private key content (not .pub), keep original line breaks, "
                + "and provide a key without passphrase");
      }
      if (exitCode != 0 && authType == ProvisioningCredentialAuthType.SSH_PASSWORD
          && looksLikeInvalidPassword(outputText)) {
        throw new ProvisioningException(
            "SSH login/password rejected by remote host");
      }

      log.info("SSH command finished: host={}, port={}, username={}, exitCode={}, outputLength={}",
          host, port, username, exitCode, outputText.length());
      return new RemoteCommandResult(exitCode, outputText);
    } catch (IOException e) {
      log.error("SSH command IO failure: host={}, port={}, username={}, authType={}",
          host, port, username, authType, e);
      if (authType == ProvisioningCredentialAuthType.SSH_PASSWORD
          && isMissingBinary(e, "sshpass")) {
        throw new ProvisioningException(
            "Password-based SSH provisioning requires sshpass installed on the server", e);
      }
      throw new ProvisioningException("Failed to execute ssh command. Ensure ssh is installed", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      log.warn("SSH command interrupted: host={}, port={}, username={}", host, port, username, e);
      throw new ProvisioningException("SSH command execution was interrupted", e);
    } finally {
      if (keyFile != null) {
        try {
          Files.deleteIfExists(keyFile);
        } catch (IOException ignored) {
        }
      }
    }
  }

  private List<String> buildPrivateKeyCommand(String host, Integer port, String username,
      Path keyFile, String command) {
    List<String> sshCommand = new ArrayList<>();
    sshCommand.add("ssh");
    sshCommand.add("-o");
    sshCommand.add("BatchMode=yes");
    sshCommand.add("-o");
    sshCommand.add("StrictHostKeyChecking=no");
    sshCommand.add("-o");
    sshCommand.add("UserKnownHostsFile=/dev/null");
    sshCommand.add("-o");
    sshCommand.add("LogLevel=ERROR");
    sshCommand.add("-o");
    sshCommand.add("ConnectTimeout=" + connectTimeoutSec);
    sshCommand.add("-p");
    sshCommand.add(String.valueOf(port));
    sshCommand.add("-i");
    sshCommand.add(keyFile.toString());
    sshCommand.add(username + "@" + host);
    sshCommand.add(command);
    return sshCommand;
  }

  private List<String> buildPasswordCommand(String host, Integer port, String username,
      String command) {
    List<String> sshCommand = new ArrayList<>();
    sshCommand.add("sshpass");
    sshCommand.add("-e");
    sshCommand.add("ssh");
    sshCommand.add("-o");
    sshCommand.add("BatchMode=no");
    sshCommand.add("-o");
    sshCommand.add("PreferredAuthentications=password,keyboard-interactive");
    sshCommand.add("-o");
    sshCommand.add("PubkeyAuthentication=no");
    sshCommand.add("-o");
    sshCommand.add("NumberOfPasswordPrompts=1");
    sshCommand.add("-o");
    sshCommand.add("StrictHostKeyChecking=no");
    sshCommand.add("-o");
    sshCommand.add("UserKnownHostsFile=/dev/null");
    sshCommand.add("-o");
    sshCommand.add("LogLevel=ERROR");
    sshCommand.add("-o");
    sshCommand.add("ConnectTimeout=" + connectTimeoutSec);
    sshCommand.add("-p");
    sshCommand.add(String.valueOf(port));
    sshCommand.add(username + "@" + host);
    sshCommand.add(command);
    return sshCommand;
  }

  private void readOutput(Process process, StringBuilder output) {
    try (BufferedReader reader = new BufferedReader(
        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
      String line;
      while ((line = reader.readLine()) != null) {
        output.append(line).append(System.lineSeparator());
      }
    } catch (IOException ignored) {
    }
  }

  private void setOwnerOnlyPermissions(Path keyFile) {
    try {
      Set<PosixFilePermission> permissions = EnumSet.of(
          PosixFilePermission.OWNER_READ,
          PosixFilePermission.OWNER_WRITE);
      Files.setPosixFilePermissions(keyFile, permissions);
    } catch (UnsupportedOperationException | IOException ignored) {
      // do nothing for file systems that don't support POSIX permissions
    }
  }

  private String normalizePrivateKey(String privateKey) {
    if (privateKey == null) {
      return "";
    }

    String normalized = privateKey.trim();

    if (normalized.length() > 1 && normalized.startsWith("\"")
        && normalized.endsWith("\"")) {
      normalized = normalized.substring(1, normalized.length() - 1);
    }

    normalized = normalized.replace("\r\n", "\n").replace("\r", "\n");

    if (!normalized.contains("\n") && normalized.contains("\\n")) {
      normalized = normalized
          .replace("\\r\\n", "\n")
          .replace("\\n", "\n")
          .replace("\\r", "\n");
    }

    if (!normalized.endsWith("\n")) {
      normalized = normalized + "\n";
    }

    return normalized;
  }

  private boolean looksLikeInvalidPrivateKey(String output) {
    if (output == null) {
      return false;
    }
    String lowered = output.toLowerCase();
    return lowered.contains("load key")
        && (lowered.contains("error in libcrypto")
            || lowered.contains("invalid format"));
  }

  private boolean looksLikeInvalidPassword(String output) {
    if (output == null) {
      return false;
    }
    String lowered = output.toLowerCase();
    return lowered.contains("permission denied")
        || lowered.contains("authentication failed");
  }

  private boolean isMissingBinary(IOException error, String binaryName) {
    String message = error.getMessage();
    if (message == null) {
      return false;
    }
    return message.contains(binaryName) && message.toLowerCase().contains("no such file");
  }

  public record RemoteCommandResult(int exitCode, String output) {
  }
}
