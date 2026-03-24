package com.lazydev.os;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.os.classes.Windows;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class WindowsOsTest {

  @Test
  void poweroffCommandUsesShutdownSwitches() {
    Windows windows = new Windows();

    assertThat(windows.poweroffCommand())
        .contains("shutdown.exe /s /t 0 /f");
  }

  @Test
  void updateCommandUsesWindowsUpdateApiInsteadOfWinget() {
    Windows windows = new Windows();

    String command = windows.updateCommand();

    assertThat(command)
        .contains("powershell.exe")
        .contains("Microsoft.Update.Session")
        .contains("CreateUpdateSearcher")
        .contains("Install()")
        .doesNotContain("winget upgrade");
  }

  @Test
  void getApplicationsCommandUsesEncodedPowershellAndWingetResolution() {
    Windows windows = new Windows();

    String command = windows.getApplicationsCommand();

    assertThat(command)
        .contains("powershell.exe")
        .contains("-EncodedCommand")
        .doesNotContain("cmd.exe /c");

    String encoded = command.substring(command.indexOf("-EncodedCommand") + "-EncodedCommand".length())
        .trim();
    String script = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_16LE);

    assertThat(script)
        .contains("\n")
        .contains("Resolve-WingetExecutable")
        .contains("Get-Command winget.exe")
        .contains("Select-Object -Skip 2")
        .contains("ConvertTo-Json -Compress")
        .contains("Write-Output '[]'");
  }

  @Test
  void wakeOnLanSetupUsesEncodedPowershellAndAdapterPowerCommands() {
    Windows windows = new Windows();

    String command = windows.autoConfigureWakeOnLanCommand();

    assertThat(command)
        .contains("powershell.exe")
        .contains("-EncodedCommand")
        .doesNotContain("cmd.exe /c");

    String encoded = command.substring(command.indexOf("-EncodedCommand") + "-EncodedCommand".length())
        .trim();
    String script = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_16LE);

    assertThat(script)
        .contains("Set-NetAdapterPowerManagement")
        .contains("WakeOnMagicPacket")
        .contains("Get-NetAdapter -Physical")
        .contains("Disabled Fast Startup");
  }
}
