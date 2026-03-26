package com.lazydev.provisioning.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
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

  public RemoteCommandResult execute(String host, Integer port, String username, String secret,
      String command) {
    return execute(host, port, username, secret, command, commandTimeoutSec);
  }

  public RemoteCommandResult execute(String host, Integer port, String username, String secret,
      String command, int timeoutSec) {
    try {
      log.info("SSH command starting: host={}, port={}, username={}, timeoutSec={}, commandLength={}",
          host, port, username, timeoutSec, command == null ? 0 : command.length());
      List<String> sshCommand = buildPasswordCommand(host, port, username, command);

      ProcessBuilder processBuilder = new ProcessBuilder(sshCommand);
      processBuilder.environment().put("SSHPASS", secret == null ? "" : secret);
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
      if (exitCode != 0 && looksLikeInvalidPassword(outputText)) {
        throw new ProvisioningException("SSH login/password rejected by remote host");
      }

      log.info("SSH command finished: host={}, port={}, username={}, exitCode={}, outputLength={}",
          host, port, username, exitCode, outputText.length());
      return new RemoteCommandResult(exitCode, outputText);
    } catch (IOException e) {
      log.error("SSH command IO failure: host={}, port={}, username={}",
          host, port, username, e);
      if (isMissingBinary(e, "sshpass")) {
        throw new ProvisioningException(
            "Password-based SSH provisioning requires sshpass installed on the server", e);
      }
      throw new ProvisioningException("Failed to execute ssh command. Ensure ssh is installed", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      log.warn("SSH command interrupted: host={}, port={}, username={}", host, port, username, e);
      throw new ProvisioningException("SSH command execution was interrupted", e);
    }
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
