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
import zipfile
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
        content = self._download_url_bytes(download_url)
        self._validate_downloaded_binary(content, download_url)
        target_path.write_bytes(content)

    def _download_url_bytes(self, download_url):
        try:
            ssl_context = self._create_ssl_context()
            with urllib.request.urlopen(
                download_url, timeout=60, context=ssl_context
            ) as response:
                return response.read()
        except urllib.error.HTTPError as e:
            raise RuntimeError(
                f"Failed to download client update: HTTP {e.code} for {download_url}"
            ) from e
        except urllib.error.URLError as e:
            raise RuntimeError(
                f"Failed to download client update from {download_url}: {e.reason}"
            ) from e

    def _download_url_to_file(self, download_url, target_path):
        content = self._download_url_bytes(download_url)
        target_path.write_bytes(content)
        return content

    def _create_ssl_context(self):
        return ssl.create_default_context(cafile=certifi.where())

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
        windows_service_name = self._escape_powershell_single_quote(
            (service_name or "").strip()
        )
        script = (
            "$ErrorActionPreference = 'Stop'\n"
            f"$target = '{self._escape_powershell_single_quote(str(executable_path))}'\n"
            f"$downloaded = '{self._escape_powershell_single_quote(str(downloaded_path))}'\n"
            f"$config = '{self._escape_powershell_single_quote(config_path)}'\n"
            f"$serviceName = '{windows_service_name}'\n"
            "if ($serviceName -ne '') {\n"
            "  try {\n"
            "    Stop-Service -Name $serviceName -Force -ErrorAction SilentlyContinue\n"
            "  } catch {\n"
            "  }\n"
            "}\n"
            "Start-Sleep -Seconds 2\n"
            "Move-Item -Force -LiteralPath $downloaded -Destination $target\n"
            "if ($serviceName -ne '') {\n"
            "  try {\n"
            "    Start-Service -Name $serviceName\n"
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

    def install_winget_package(
        self, package_id, version=None, source=None, override_args=None
    ):
        if os.name != "nt":
            raise RuntimeError("Winget install is supported only on Windows")
        if not package_id:
            raise RuntimeError("Winget packageId is required")
        winget_executable = self._resolve_winget_executable()
        command = [
            str(winget_executable),
            "install",
            "--id",
            package_id,
            "--exact",
            "--silent",
            "--disable-interactivity",
            "--accept-source-agreements",
            "--accept-package-agreements",
        ]
        if source:
            command.extend(["--source", source])
        if version:
            command.extend(["--version", version])
        if override_args:
            command.extend(["--override", override_args])
        return self._run_process(command, "winget install failed")

    def install_windows_archive_msi(
        self,
        archive_url,
        msi_path,
        mst_paths=None,
        properties=None,
        additional_args=None,
    ):
        if os.name != "nt":
            raise RuntimeError("MSI archive install is supported only on Windows")
        if not archive_url or not msi_path:
            raise RuntimeError("archiveUrl and msiPath are required")

        with tempfile.TemporaryDirectory(prefix="clientmachine-install-") as work_dir:
            work_path = Path(work_dir)
            archive_path = work_path / "bundle.zip"
            extracted_path = work_path / "bundle"
            extracted_path.mkdir(parents=True, exist_ok=True)
            self._download_url_to_file(archive_url, archive_path)
            with zipfile.ZipFile(archive_path) as zip_file:
                zip_file.extractall(extracted_path)

            msi_full_path = self._resolve_child_path(extracted_path, msi_path)
            mst_full_paths = [
                self._resolve_child_path(extracted_path, item)
                for item in (mst_paths or [])
            ]
            log_path = work_path / "msiexec.log"

            command = [
                "msiexec.exe",
                "/i",
                str(msi_full_path),
                "/qn",
                "/norestart",
                "/l*v",
                str(log_path),
            ]
            if mst_full_paths:
                command.append(
                    "TRANSFORMS=" + ";".join(str(path) for path in mst_full_paths)
                )
            for key, value in (properties or {}).items():
                command.append(f"{key}={value}")
            if additional_args:
                command.extend(shlex.split(additional_args, posix=False))

            process_output = self._run_process(command, "MSI install failed")
            log_tail = ""
            if log_path.exists():
                log_tail = self._read_text_file(log_path)[-4000:]
            if log_tail:
                return process_output + "\n\nmsiexec log tail:\n" + log_tail
            return process_output

    def install_linux_packages(self, manager, packages):
        if os.name == "nt":
            raise RuntimeError("Linux package install is supported only on Linux")
        if not manager:
            raise RuntimeError("Linux package manager is required")
        packages = [pkg for pkg in (packages or []) if pkg]
        if not packages:
            raise RuntimeError("Linux package list is empty")

        if manager == "apt":
            env = os.environ.copy()
            env["DEBIAN_FRONTEND"] = "noninteractive"
            update_output = self._run_process(
                ["apt-get", "update"], "apt-get update failed", env=env
            )
            install_output = self._run_process(
                ["apt-get", "install", "-y", "--no-install-recommends", *packages],
                "apt-get install failed",
                env=env,
            )
            return update_output + "\n" + install_output

        if manager == "pacman":
            return self._run_process(
                ["pacman", "-Sy", "--noconfirm", *packages],
                "pacman install failed",
            )

        if manager == "emerge":
            return self._run_process(
                ["emerge", "--ask=n", *packages],
                "emerge install failed",
            )

        raise RuntimeError(f"Unsupported Linux package manager: {manager}")

    def _resolve_child_path(self, root, relative_path):
        resolved = (root / relative_path).resolve()
        if not str(resolved).startswith(str(root.resolve())):
            raise RuntimeError(f"Unsafe archive path: {relative_path}")
        if not resolved.exists():
            raise RuntimeError(f"Archive file not found: {relative_path}")
        return resolved

    def _run_process(self, command, error_prefix, env=None):
        try:
            result = subprocess.run(
                command,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                text=True,
                encoding="utf-8",
                errors="replace",
                env=env,
            )
        except OSError as e:
            raise RuntimeError(f"{error_prefix}: {e}") from e
        output = ((result.stdout or "") + "\n" + (result.stderr or "")).strip()
        if result.returncode != 0:
            raise RuntimeError(
                f"{error_prefix} (exit code {result.returncode})\n{output[-4000:]}"
            )
        return output[-4000:] if output else "OK"

    def _resolve_winget_executable(self):
        candidates = []
        program_files = os.environ.get("ProgramFiles", r"C:\Program Files")
        windows_apps_dir = Path(program_files) / "WindowsApps"
        try:
            if windows_apps_dir.exists():
                candidates.extend(
                    sorted(
                        windows_apps_dir.glob(
                            "Microsoft.DesktopAppInstaller_*__8wekyb3d8bbwe/winget.exe"
                        ),
                        reverse=True,
                    )
                )
        except OSError:
            pass

        direct_path = shutil.which("winget")
        if direct_path:
            candidates.append(Path(direct_path))

        local_app_data = os.environ.get("LOCALAPPDATA")
        if local_app_data:
            candidates.append(
                Path(local_app_data) / "Microsoft" / "WindowsApps" / "winget.exe"
            )

        for candidate in candidates:
            try:
                if candidate.exists():
                    return candidate
            except OSError:
                continue

        raise RuntimeError(
            "winget.exe not found or not accessible for the ClientMachine service. "
            "Install App Installer / winget and ensure the executable is available to the service account."
        )

    def _read_text_file(self, path):
        for encoding in ("utf-8", "cp1251", "utf-16", "latin-1"):
            try:
                return path.read_text(encoding=encoding, errors="replace")
            except Exception:
                continue
        return ""
