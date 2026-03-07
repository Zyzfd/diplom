package com.lazydev.provisioning.service;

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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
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
      String privateKey, String command) {
    return execute(host, port, username, privateKey, command, commandTimeoutSec);
  }

  public RemoteCommandResult execute(String host, Integer port, String username,
      String privateKey, String command, int timeoutSec) {
    Path keyFile = null;
    try {
      keyFile = Files.createTempFile("prov-ssh-", ".key");
      Files.writeString(keyFile, normalizePrivateKey(privateKey), StandardCharsets.UTF_8);
      setOwnerOnlyPermissions(keyFile);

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

      ProcessBuilder processBuilder = new ProcessBuilder(sshCommand);
      processBuilder.redirectErrorStream(true);
      Process process = processBuilder.start();

      StringBuilder output = new StringBuilder();
      Thread reader = new Thread(() -> readOutput(process, output));
      reader.start();

      boolean finished = process.waitFor(timeoutSec, TimeUnit.SECONDS);
      if (!finished) {
        process.destroyForcibly();
        reader.join();
        throw new ProvisioningException("SSH command timed out after " + timeoutSec + " seconds");
      }
      reader.join();

      int exitCode = process.exitValue();
      String outputText = output.toString();
      if (exitCode != 0 && looksLikeInvalidPrivateKey(outputText)) {
        throw new ProvisioningException(
            "SSH private key cannot be loaded by ssh client. "
                + "Use raw private key content (not .pub), keep original line breaks, "
                + "and provide a key without passphrase");
      }

      return new RemoteCommandResult(exitCode, outputText);
    } catch (IOException e) {
      throw new ProvisioningException("Failed to execute ssh command. Ensure ssh is installed", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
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

  public record RemoteCommandResult(int exitCode, String output) {
  }
}
