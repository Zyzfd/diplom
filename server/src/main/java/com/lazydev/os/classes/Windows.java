package com.lazydev.os.classes;

import com.lazydev.os.OS;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class Windows implements OS {
  private String name = "Windows";
  private String poweroffCommand = "cmd.exe /c \"shutdown.exe /s /t 0 /f\"";
  private String rebootCommand = "cmd.exe /c \"shutdown.exe /r /t 0 /f\"";
  private String updateCommand = buildWindowsUpdateCommand();
  private String getApplicationsCommand = buildWindowsApplicationsCommand();
  private String autoConfigureRdpCommand = buildWindowsRdpSetupCommand();
  private String autoConfigureWakeOnLanCommand = buildWindowsWakeOnLanSetupCommand();

  private static String buildWindowsUpdateCommand() {
    String script = """
        $ProgressPreference='SilentlyContinue';
        $ErrorActionPreference='Stop';
        Write-Output 'Starting Windows Update';
        foreach ($serviceName in @('wuauserv','bits')) {
          try {
            $service = Get-Service -Name $serviceName -ErrorAction Stop;
            if ($service.Status -ne 'Running') {
              Start-Service -Name $serviceName -ErrorAction Stop;
              Write-Output ('Started service: ' + $serviceName);
            } else {
              Write-Output ('Service already running: ' + $serviceName);
            }
          } catch {
            Write-Output ('Service check failed for ' + $serviceName + ': ' + $_.Exception.Message);
          }
        }
        $session = New-Object -ComObject Microsoft.Update.Session;
        $searcher = $session.CreateUpdateSearcher();
        $criteria = 'IsInstalled=0 and Type=''Software'' and IsHidden=0';
        $searchResult = $searcher.Search($criteria);
        $updates = New-Object -ComObject Microsoft.Update.UpdateColl;
        for ($i = 0; $i -lt $searchResult.Updates.Count; $i++) {
          $update = $searchResult.Updates.Item($i);
          if (-not $update.EulaAccepted) {
            $update.AcceptEula();
          }
          [void]$updates.Add($update);
          Write-Output ('Found update: ' + $update.Title);
        }
        if ($updates.Count -eq 0) {
          Write-Output 'No applicable Windows updates found';
          exit 0;
        }
        Write-Output ('Downloading updates: ' + $updates.Count);
        $downloader = $session.CreateUpdateDownloader();
        $downloader.Updates = $updates;
        $downloadResult = $downloader.Download();
        Write-Output ('Download result code: ' + $downloadResult.ResultCode);
        $downloaded = New-Object -ComObject Microsoft.Update.UpdateColl;
        for ($i = 0; $i -lt $updates.Count; $i++) {
          $update = $updates.Item($i);
          if ($update.IsDownloaded) {
            [void]$downloaded.Add($update);
          }
        }
        if ($downloaded.Count -eq 0) {
          throw 'Windows updates were found but none were downloaded successfully';
        }
        Write-Output ('Installing updates: ' + $downloaded.Count);
        $installer = $session.CreateUpdateInstaller();
        $installer.Updates = $downloaded;
        $installResult = $installer.Install();
        Write-Output ('Installation result code: ' + $installResult.ResultCode);
        Write-Output ('Reboot required: ' + $installResult.RebootRequired);
        for ($i = 0; $i -lt $downloaded.Count; $i++) {
          $update = $downloaded.Item($i);
          $result = $installResult.GetUpdateResult($i);
          Write-Output ('Installed update result: ' + $update.Title + ' => ' + $result.ResultCode);
        }
        """;
    String compactScript = script.strip()
        .replace("\r", "")
        .replace("\n", " ")
        .replaceAll("\\s{2,}", " ");
    return "powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -Command \""
        + compactScript + "\"";
  }

  private static String buildWindowsApplicationsCommand() {
    String script = """
        $ProgressPreference='SilentlyContinue';
        $ErrorActionPreference='SilentlyContinue';
        $items = New-Object System.Collections.Generic.List[object];
        function Add-Item([string]$n,[string]$v,[string]$s) {
          if ([string]::IsNullOrWhiteSpace($n) -or [string]::IsNullOrWhiteSpace($v)) {
            return
          }
          $items.Add([PSCustomObject]@{
            name = $n.Trim()
            version = $v.Trim()
            installSource = $s
          })
        }
        function Resolve-WingetExecutable() {
          $candidates = New-Object System.Collections.Generic.List[string]
          $programFiles = [Environment]::GetEnvironmentVariable('ProgramFiles')
          if ([string]::IsNullOrWhiteSpace($programFiles)) {
            $programFiles = 'C:\\Program Files'
          }
          $windowsAppsDir = Join-Path $programFiles 'WindowsApps'
          if (Test-Path -LiteralPath $windowsAppsDir) {
            Get-ChildItem -Path (Join-Path $windowsAppsDir 'Microsoft.DesktopAppInstaller_*__8wekyb3d8bbwe\\winget.exe') -ErrorAction SilentlyContinue |
              Sort-Object FullName -Descending |
              ForEach-Object { $candidates.Add($_.FullName) }
          }
          $wingetCommand = Get-Command winget.exe -ErrorAction SilentlyContinue
          if ($wingetCommand -and $wingetCommand.Source) {
            $candidates.Add($wingetCommand.Source)
          }
          $localAppData = [Environment]::GetEnvironmentVariable('LOCALAPPDATA')
          if (-not [string]::IsNullOrWhiteSpace($localAppData)) {
            $candidates.Add((Join-Path $localAppData 'Microsoft\\WindowsApps\\winget.exe'))
          }
          foreach ($candidate in $candidates) {
            if (-not [string]::IsNullOrWhiteSpace($candidate) -and (Test-Path -LiteralPath $candidate)) {
              return $candidate
            }
          }
          return $null
        }
        function Add-WingetItems([string]$source, [string]$wingetExe) {
          if ([string]::IsNullOrWhiteSpace($wingetExe)) {
            return
          }
          try {
            $lines = & $wingetExe list --source $source --accept-source-agreements 2>$null | Select-Object -Skip 2
            foreach ($line in $lines) {
              if ([string]::IsNullOrWhiteSpace($line)) {
                continue
              }
              $parts = $line -split '\\s{2,}'
              if ($parts.Length -ge 3 -and $parts[0] -ne 'Name') {
                Add-Item $parts[0] $parts[2] $source
              }
            }
          } catch {
          }
        }
        $wingetExe = Resolve-WingetExecutable
        Add-WingetItems 'winget' $wingetExe
        Add-WingetItems 'msstore' $wingetExe
        Get-ItemProperty HKLM:\\Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\* |
          Where-Object { $_.DisplayName -and $_.DisplayVersion } |
          ForEach-Object { Add-Item $_.DisplayName $_.DisplayVersion 'manual' }
        Get-ItemProperty HKLM:\\Software\\Wow6432Node\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\* |
          Where-Object { $_.DisplayName -and $_.DisplayVersion } |
          ForEach-Object { Add-Item $_.DisplayName $_.DisplayVersion 'manual' }
        Get-ItemProperty HKCU:\\Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\* |
          Where-Object { $_.DisplayName -and $_.DisplayVersion } |
          ForEach-Object { Add-Item $_.DisplayName $_.DisplayVersion 'manual' }
        if ($items.Count -eq 0) {
          Write-Output '[]'
          exit 0
        }
        $uniqueItems = New-Object System.Collections.Generic.List[object]
        $items |
          Sort-Object name, version, installSource -Unique |
          ForEach-Object { $uniqueItems.Add($_) | Out-Null }
        $uniqueItems.ToArray() | ConvertTo-Json -Compress
        """;
    return buildEncodedPowerShellCommand(script);
  }

  private static String buildWindowsRdpSetupCommand() {
    String script = """
        $ProgressPreference='SilentlyContinue';
        $ErrorActionPreference='Stop';
        Write-Output 'Starting automatic RDP setup';
        Set-ItemProperty -Path 'HKLM:\\System\\CurrentControlSet\\Control\\Terminal Server' -Name 'fDenyTSConnections' -Value 0;
        Set-ItemProperty -Path 'HKLM:\\System\\CurrentControlSet\\Control\\Terminal Server\\WinStations\\RDP-Tcp' -Name 'UserAuthentication' -Value 1;
        try {
          Enable-NetFirewallRule -DisplayGroup 'Remote Desktop' -ErrorAction Stop | Out-Null;
          Write-Output 'Enabled firewall rules via PowerShell group';
        } catch {
          Write-Output ('PowerShell firewall enable failed: ' + $_.Exception.Message);
        }
        try {
          & netsh advfirewall firewall set rule group="remote desktop" new enable=Yes | Out-Null;
          Write-Output 'Enabled firewall rules via netsh';
        } catch {
          Write-Output ('netsh firewall enable failed: ' + $_.Exception.Message);
        }
        Set-Service -Name 'TermService' -StartupType Automatic;
        $service = Get-Service -Name 'TermService';
        if ($service.Status -ne 'Running') {
          Start-Service -Name 'TermService';
          $service = Get-Service -Name 'TermService';
        }
        Write-Output ('RDP service status: ' + $service.Status);
        Write-Output 'Automatic RDP setup finished';
        """;
    return buildEncodedPowerShellCommand(script);
  }

  private static String buildWindowsWakeOnLanSetupCommand() {
    String script = """
        $ProgressPreference='SilentlyContinue';
        $ErrorActionPreference='Continue';
        Write-Output 'Starting automatic Wake-on-LAN setup';
        try {
          Set-ItemProperty -Path 'HKLM:\\SYSTEM\\CurrentControlSet\\Control\\Session Manager\\Power' -Name 'HiberbootEnabled' -Type DWord -Value 0;
          Write-Output 'Disabled Fast Startup';
        } catch {
          Write-Output ('Failed to disable Fast Startup: ' + $_.Exception.Message);
        }
        $adapters = Get-NetAdapter -Physical -ErrorAction SilentlyContinue | Where-Object { $_.Status -ne 'Disabled' };
        if (-not $adapters) {
          Write-Output 'No enabled physical adapters found';
          exit 0;
        }
        foreach ($adapter in $adapters) {
          $name = $adapter.Name;
          Write-Output ('Configuring adapter: ' + $name);
          try {
            Set-NetAdapterPowerManagement -Name $name -WakeOnMagicPacket Enabled -WakeOnPattern Enabled -NoRestart -ErrorAction Stop;
            Write-Output ('Enabled WakeOnMagicPacket/WakeOnPattern: ' + $name);
          } catch {
            Write-Output ('Set-NetAdapterPowerManagement failed for ' + $name + ': ' + $_.Exception.Message);
          }
          foreach ($property in @(
            @{ Name = 'Wake on Magic Packet'; Value = 'Enabled' },
            @{ Name = 'Shutdown Wake-On-Lan'; Value = 'Enabled' },
            @{ Name = 'Wake on pattern match'; Value = 'Enabled' }
          )) {
            try {
              $advanced = Get-NetAdapterAdvancedProperty -Name $name -ErrorAction SilentlyContinue |
                Where-Object { $_.DisplayName -eq $property.Name } |
                Select-Object -First 1;
              if ($advanced) {
                Set-NetAdapterAdvancedProperty -Name $name -DisplayName $advanced.DisplayName -DisplayValue $property.Value -NoRestart -ErrorAction Stop;
                Write-Output ('Set advanced property ' + $advanced.DisplayName + ' = ' + $property.Value);
              }
            } catch {
              Write-Output ('Advanced property setup failed for ' + $name + ' / ' + $property.Name + ': ' + $_.Exception.Message);
            }
          }
          try {
            Get-NetAdapterPowerManagement -Name $name -ErrorAction Stop | Format-List | Out-String | Write-Output;
          } catch {
            Write-Output ('Get-NetAdapterPowerManagement failed for ' + $name + ': ' + $_.Exception.Message);
          }
        }
        Write-Output 'Automatic Wake-on-LAN setup finished. Wake from full power-off still depends on BIOS/UEFI and NIC support.';
        """;
    return buildEncodedPowerShellCommand(script);
  }

  private static String buildEncodedPowerShellCommand(String script) {
    String compactScript = script.strip()
        .replace("\r", "");
    String encoded = Base64.getEncoder()
        .encodeToString(compactScript.getBytes(StandardCharsets.UTF_16LE));
    return "powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -EncodedCommand "
        + encoded;
  }

  @Override
  public String name() {
    return name;
  }

  @Override
  public String poweroffCommand() {
    return poweroffCommand;
  }

  @Override
  public String rebootCommand() {
    return rebootCommand;
  }

  @Override
  public String updateCommand() {
    return updateCommand;
  }

  @Override
  public String getApplicationsCommand() {
    return getApplicationsCommand;
  }

  @Override
  public String autoConfigureRdpCommand() {
    return autoConfigureRdpCommand;
  }

  @Override
  public String autoConfigureWakeOnLanCommand() {
    return autoConfigureWakeOnLanCommand;
  }
}
