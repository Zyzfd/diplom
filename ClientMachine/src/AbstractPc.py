import ipaddress
import os
import shlex
import shutil
import ssl
import stat
import subprocess
import sys
import tempfile
import urllib.error
import urllib.request
from pathlib import Path

import certifi

from client_version import CLIENT_VERSION


class AbstractPc:
    _codec = ""
    _goingCommand = ""
    _start_path = ""

    def getStartPath(self):
        pass

    def getGoingCommand(self):
        pass

    def __init__(self):
        pass

    def getName(self):
        pass

    def getIp(self):
        pass

    def getMacAddress(self):
        pass

    def getOs(self):
        pass

    def getGroup(self):
        pass

    def getData(self):
        pass

    def run_command(self, cmd):
        pass

    def calculate_broadcast_from_cidr(self, cidr):
        if not cidr:
            return None
        try:
            return str(ipaddress.ip_interface(cidr).network.broadcast_address)
        except ValueError:
            return None

    def build_registration_data(
        self,
        name,
        ip,
        mac,
        os_name,
        group,
        broadcast_ip=None,
        wol_port=None,
    ):
        data = {
            "name": name,
            "ip": ip,
            "mac": mac,
            "os": os_name,
            "pcGroup": group,
            "clientVersion": CLIENT_VERSION,
        }
        if broadcast_ip:
            data["broadcastIp"] = broadcast_ip
        if wol_port is not None:
            data["wolPort"] = wol_port
        return data

    def schedule_self_update(self, download_url, config_path, service_name=None):
        if not getattr(sys, "frozen", False):
            raise RuntimeError(
                "Self-update is supported only for packaged ClientMachine builds"
            )
        executable_path = Path(sys.executable).resolve()
        downloaded_path = executable_path.with_suffix(executable_path.suffix + ".new")
        self._download_update_binary(download_url, downloaded_path)
        if os.name == "nt":
            self._schedule_windows_self_update(
                executable_path, downloaded_path, config_path, service_name
            )
            return f"Client update scheduled from {download_url}"
        else:
            self._schedule_unix_self_update(
                executable_path, downloaded_path, config_path, service_name
            )
            return (
                f"Client update scheduled from {download_url}. "
                "Log: /tmp/clientmachine-self-update.log"
            )

    def _download_update_binary(self, download_url, target_path):
        try:
            ssl_context = ssl.create_default_context(cafile=certifi.where())
            with urllib.request.urlopen(
                download_url, timeout=60, context=ssl_context
            ) as response:
                content = response.read()
        except urllib.error.HTTPError as e:
            raise RuntimeError(
                f"Failed to download client update: HTTP {e.code} for {download_url}"
            ) from e
        except urllib.error.URLError as e:
            raise RuntimeError(
                f"Failed to download client update from {download_url}: {e.reason}"
            ) from e

        self._validate_downloaded_binary(content, download_url)
        target_path.write_bytes(content)

    def _validate_downloaded_binary(self, content, download_url):
        if not content:
            raise RuntimeError(
                f"Downloaded update from {download_url} is empty"
            )

        if os.name == "nt":
            if not content.startswith(b"MZ"):
                raise RuntimeError(
                    f"Downloaded update from {download_url} is not a Windows executable"
                )
            return

        if not content.startswith(b"\x7fELF"):
            raise RuntimeError(
                f"Downloaded update from {download_url} is not a Linux ELF executable"
            )

    def _schedule_unix_self_update(
        self, executable_path, downloaded_path, config_path, service_name
    ):
        downloaded_path.chmod(downloaded_path.stat().st_mode | stat.S_IXUSR)
        service_name = (service_name or "").strip()
        script_path = Path(tempfile.gettempdir()) / "clientmachine-self-update.sh"
        log_path = Path(tempfile.gettempdir()) / "clientmachine-self-update.log"
        restart_block = ""
        if service_name:
            quoted_service = shlex.quote(service_name)
            restart_block = (
                f"if command -v systemctl >/dev/null 2>&1 && [ -d /run/systemd/system ]; then\n"
                f"  systemctl restart {quoted_service} >/dev/null 2>&1 && exit 0\n"
                f"fi\n"
                f"if command -v rc-service >/dev/null 2>&1; then\n"
                f"  rc-service {quoted_service} restart >/dev/null 2>&1 && exit 0\n"
                f"fi\n"
            )
        script = (
            "#!/bin/sh\n"
            f"exec >>{shlex.quote(str(log_path))} 2>&1\n"
            "echo \"[$(date -Iseconds)] self-update started\"\n"
            "sleep 2\n"
            f"echo \"[$(date -Iseconds)] replacing binary {shlex.quote(str(executable_path))}\"\n"
            f"mv -f {shlex.quote(str(downloaded_path))} {shlex.quote(str(executable_path))}\n"
            f"chmod +x {shlex.quote(str(executable_path))}\n"
            "echo \"[$(date -Iseconds)] binary replaced\"\n"
            f"{restart_block}"
            "echo \"[$(date -Iseconds)] fallback direct start\"\n"
            f"nohup {shlex.quote(str(executable_path))} --config {shlex.quote(config_path)} "
            f">>{shlex.quote(str(log_path))} 2>&1 &\n"
        )
        script_path.write_text(script, encoding="utf-8")
        script_path.chmod(0o700)
        with open(os.devnull, "wb") as devnull:
            if service_name and self._can_run_systemd_transient_unit():
                unit_name = self._build_update_unit_name(service_name)
                try:
                    subprocess.Popen(
                        [
                            "systemd-run",
                            "--unit",
                            unit_name,
                            "--collect",
                            "--service-type=oneshot",
                            "/bin/sh",
                            str(script_path),
                        ],
                        stdout=devnull,
                        stderr=devnull,
                        start_new_session=True,
                    )
                    return
                except OSError:
                    pass
            subprocess.Popen(
                ["/bin/sh", str(script_path)],
                stdout=devnull,
                stderr=devnull,
                start_new_session=True,
            )

    def _schedule_windows_self_update(
        self, executable_path, downloaded_path, config_path, service_name
    ):
        script_path = Path(tempfile.gettempdir()) / "clientmachine-self-update.ps1"
        task_name = self._escape_powershell_single_quote((service_name or "").strip())
        script = (
            "$ErrorActionPreference = 'Stop'\n"
            f"$target = '{self._escape_powershell_single_quote(str(executable_path))}'\n"
            f"$downloaded = '{self._escape_powershell_single_quote(str(downloaded_path))}'\n"
            f"$config = '{self._escape_powershell_single_quote(config_path)}'\n"
            f"$taskName = '{task_name}'\n"
            "Start-Sleep -Seconds 2\n"
            "Move-Item -Force -LiteralPath $downloaded -Destination $target\n"
            "if ($taskName -ne '') {\n"
            "  try {\n"
            "    Start-ScheduledTask -TaskName $taskName\n"
            "    exit 0\n"
            "  } catch {\n"
            "  }\n"
            "}\n"
            "Start-Process -FilePath $target -ArgumentList @('--config', $config) | Out-Null\n"
        )
        script_path.write_text(script, encoding="utf-8")
        creation_flags = getattr(subprocess, "DETACHED_PROCESS", 0) | getattr(
            subprocess, "CREATE_NEW_PROCESS_GROUP", 0
        )
        with open(os.devnull, "wb") as devnull:
            subprocess.Popen(
                [
                    "powershell",
                    "-NoProfile",
                    "-NonInteractive",
                    "-ExecutionPolicy",
                    "Bypass",
                    "-File",
                    str(script_path),
                ],
                stdout=devnull,
                stderr=devnull,
                creationflags=creation_flags,
            )

    def _escape_powershell_single_quote(self, value):
        return value.replace("'", "''")

    def _can_run_systemd_transient_unit(self):
        return os.path.isdir("/run/systemd/system") and shutil.which("systemd-run")

    def _build_update_unit_name(self, service_name):
        sanitized = "".join(
            ch if ch.isalnum() or ch in ("-", "_", ".") else "-"
            for ch in service_name
        ).strip("-")
        if not sanitized:
            sanitized = "clientmachine"
        return f"{sanitized}-self-update-{os.getpid()}"
