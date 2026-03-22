package com.lazydev.os.classes;

import com.lazydev.os.OS;

public class Windows implements OS {
  private String name = "Windows";
  private String poweroffCommand = "cmd.exe /c \"shutdown.exe\"";
  private String rebootCommand = "cmd.exe /c \"shutdown.exe /r /t 0 /f\"";
  private String updateCommand = buildWindowsUpdateCommand();
  private String getApplicationsCommand = "cmd.exe /c \"powershell -NoProfile -Command \\\"$ErrorActionPreference='SilentlyContinue';"
      + " $items = New-Object System.Collections.Generic.List[object]; function"
      + " Add-Item([string]$n,[string]$v,[string]$s){ if([string]::IsNullOrWhiteSpace($n) -or"
      + " [string]::IsNullOrWhiteSpace($v)){return};"
      + " $items.Add([PSCustomObject]@{name=$n.Trim();version=$v.Trim();installSource=$s}) };"
      + " $lines = winget list --source winget | Select-Object -Skip 2; foreach($line in"
      + " $lines){ if([string]::IsNullOrWhiteSpace($line)){continue}; $parts = $line -split"
      + " '\\\\s{2,}'; if($parts.Length -ge 3 -and $parts[0] -ne 'Name'){ Add-Item $parts[0]"
      + " $parts[2] 'winget' } }; $lines = winget list --source msstore | Select-Object -Skip"
      + " 2; foreach($line in $lines){ if([string]::IsNullOrWhiteSpace($line)){continue};"
      + " $parts = $line -split '\\\\s{2,}'; if($parts.Length -ge 3 -and $parts[0] -ne 'Name'){"
      + " Add-Item $parts[0] $parts[2] 'msstore' } }; Get-ItemProperty"
      + " HKLM:\\\\Software\\\\Microsoft\\\\Windows\\\\CurrentVersion\\\\Uninstall\\\\* |"
      + " Where-Object { $_.DisplayName -and $_.DisplayVersion } | ForEach-Object { Add-Item"
      + " $_.DisplayName $_.DisplayVersion 'manual' }; Get-ItemProperty"
      + " HKLM:\\\\Software\\\\Wow6432Node\\\\Microsoft\\\\Windows\\\\CurrentVersion\\\\Uninstall\\\\*"
      + " | Where-Object { $_.DisplayName -and $_.DisplayVersion } | ForEach-Object { Add-Item"
      + " $_.DisplayName $_.DisplayVersion 'manual' }; Get-ItemProperty"
      + " HKCU:\\\\Software\\\\Microsoft\\\\Windows\\\\CurrentVersion\\\\Uninstall\\\\* |"
      + " Where-Object { $_.DisplayName -and $_.DisplayVersion } | ForEach-Object { Add-Item"
      + " $_.DisplayName $_.DisplayVersion 'manual' }; $items | ConvertTo-Json -Compress\\\"\"";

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
}
