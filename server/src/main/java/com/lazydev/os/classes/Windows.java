package com.lazydev.os.classes;

import com.lazydev.os.OS;

public class Windows implements OS {
  private String name = "Windows";
  private String poweroffCommand = "cmd.exe /c \"shutdown.exe\"";
  private String rebootCommand = "cmd.exe /c \"shutdown.exe /r /t 0 /f\"";
  private String updateCommand = "cmd.exe /c \"winget upgrade --all --include-unknown --accept-source-agreements"
      + " --accept-package-agreements && winget upgrade --source msstore --all"
      + " --accept-source-agreements --accept-package-agreements\"";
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
