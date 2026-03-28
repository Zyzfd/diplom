import ipaddress
import logging
import os
import re
import shlex
import shutil
import ssl
import subprocess
import tempfile
import urllib.error
import urllib.request
import zipfile
from pathlib import Path

import certifi

from client_version import CLIENT_VERSION


class AbstractPc:
    _ansi_escape_re = re.compile(r"\x1B\[[0-?]*[ -/]*[@-~]")
    _control_chars_re = re.compile(r"[\x00-\x08\x0B-\x1F\x7F]")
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

    def _build_subprocess_env(self, extra_env=None):
        env = os.environ.copy()
        if os.name != "nt":
            if env.get("LD_LIBRARY_PATH_ORIG"):
                env["LD_LIBRARY_PATH"] = env["LD_LIBRARY_PATH_ORIG"]
            else:
                env.pop("LD_LIBRARY_PATH", None)
            env.pop("PYTHONHOME", None)
            env.pop("PYTHONPATH", None)
            for key in list(env.keys()):
                if key.startswith("_PYI"):
                    env.pop(key, None)
        if extra_env:
            env.update(extra_env)
        return env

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
        client_port=None,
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
        if client_port is not None:
            try:
                data["clientPort"] = int(client_port)
            except (TypeError, ValueError):
                logging.warning("Ignoring invalid client port in registration payload: %s", client_port)
        return data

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
        logging.info("Downloading file: url=%s, target=%s", download_url, target_path)
        content = self._download_url_bytes(download_url)
        target_path.write_bytes(content)
        logging.info(
            "Download completed: target=%s, size=%s bytes",
            target_path,
            len(content),
        )
        return content

    def _create_ssl_context(self):
        return ssl.create_default_context(cafile=certifi.where())

    def _run_text_args(self, args, context=None):
        result = subprocess.run(
            args,
            shell=False,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            cwd=context or self._start_path,
            text=True,
            encoding=self._codec,
            env=self._build_subprocess_env(),
        )
        return self._normalize_shell_output(result.stderr + result.stdout)

    def _run_text_shell_command(self, cmd, context=None):
        result = subprocess.run(
            cmd,
            shell=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            cwd=context or self._start_path,
            text=True,
            encoding=self._codec,
            env=self._build_subprocess_env(),
        )
        return self._normalize_shell_output(result.stderr + result.stdout)

    def _read_adapter_cidr(self, adapter):
        output = self._run_text_args(["ip", "-o", "-4", "addr", "show", adapter])
        for line in output.splitlines():
            parts = line.split()
            if len(parts) >= 4:
                return parts[3].strip()
        return ""

    def _read_mac_address(self, adapter):
        output = self._run_text_args(["ip", "link", "show", adapter])
        match = re.search(r"link/ether\s+([0-9a-f:]{17})", output, re.IGNORECASE)
        return match.group(1).lower() if match else ""

    def _read_lsb_release_description(self):
        output = self._run_text_args(["lsb_release", "-d"]).strip()
        return output.split(":", 1)[1].strip() if ":" in output else output

    def install_winget_package(
        self, package_id, version=None, source=None, override_args=None
    ):
        if os.name != "nt":
            raise RuntimeError("Winget install is supported only on Windows")
        if not package_id:
            raise RuntimeError("Winget packageId is required")
        winget_executable = self._resolve_winget_executable()
        logging.info(
            "Starting winget install: packageId=%s, version=%s, source=%s, hasOverrideArgs=%s",
            package_id,
            version,
            source,
            bool(override_args),
        )
        try:
            result = self._run_winget_install_attempts(
                winget_executable, package_id, version, source, override_args
            )
        except RuntimeError as e:
            if self._is_anaconda_package(package_id):
                logging.warning(
                    "All generic winget attempts failed for %s, falling back to direct installer execution",
                    package_id,
                )
                result = self._install_anaconda_direct_fallback(
                    winget_executable, package_id, version, source
                )
            else:
                raise e
        logging.info("Winget install completed: packageId=%s", package_id)
        return result

    def _run_winget_install_attempts(
        self, winget_executable, package_id, version=None, source=None, override_args=None
    ):
        attempt_errors = []
        attempts = self._build_winget_install_attempts(
            winget_executable, package_id, version, source, override_args
        )
        for attempt in attempts:
            logging.info(
                "Winget install attempt: packageId=%s, mode=%s",
                package_id,
                attempt["name"],
            )
            try:
                result = self._run_process(
                    attempt["command"], "winget install failed"
                )
                note = attempt.get("success_note")
                if note:
                    return result + "\n\n" + note
                return result
            except RuntimeError as e:
                logging.warning(
                    "Winget install attempt failed: packageId=%s, mode=%s, error=%s",
                    package_id,
                    attempt["name"],
                    e,
                )
                attempt_errors.append((attempt["name"], str(e)))
        raise RuntimeError(self._format_winget_attempt_errors(attempt_errors))

    def _build_winget_install_attempts(
        self, winget_executable, package_id, version=None, source=None, override_args=None
    ):
        attempts = []
        override_variants = [
            {
                "value": override_args,
                "suffix": (
                    "с пользовательскими override args"
                    if override_args
                    else "без override args"
                ),
                "success_note": (
                    "winget fallback applied: install succeeded with user-provided override args."
                    if override_args
                    else None
                ),
            }
        ]
        if not override_args:
            fallback_override = self._default_winget_override_args(
                package_id, override_args
            )
            if fallback_override:
                override_variants.append(
                    {
                        "value": fallback_override,
                        "suffix": "с package-specific override args",
                        "success_note": "winget fallback applied: install succeeded with package-specific override args.",
                    }
                )

        scope_variants = [
            {"value": None, "label": "default scope"},
            {"value": "machine", "label": "machine scope"},
            {"value": "user", "label": "user scope"},
        ]

        for override_variant in override_variants:
            for scope_variant in scope_variants:
                attempts.append(
                    {
                        "name": f"{scope_variant['label']} / {override_variant['suffix']}",
                        "command": self._build_winget_install_command(
                            winget_executable,
                            package_id,
                            version,
                            source,
                            override_variant["value"],
                            scope_variant["value"],
                        ),
                        "success_note": override_variant["success_note"],
                    }
                )

        return attempts

    def _build_winget_install_command(
        self,
        winget_executable,
        package_id,
        version=None,
        source=None,
        override_args=None,
        scope=None,
    ):
        command = [
            str(winget_executable),
            "install",
            "--id",
            package_id,
            "--exact",
            "--disable-interactivity",
            "--accept-source-agreements",
            "--accept-package-agreements",
            "--silent",
        ]
        if source:
            command.extend(["--source", source])
        if version:
            command.extend(["--version", version])
        if scope:
            command.extend(["--scope", scope])
        if override_args:
            command.extend(["--override", override_args])
        return command

    def _format_winget_attempt_errors(self, attempt_errors):
        if not attempt_errors:
            return "winget install failed"
        sections = []
        for name, message in attempt_errors[-6:]:
            sections.append(f"--- {name} ---\n{message}")
        return "All winget install attempts failed\n\n" + "\n\n".join(sections)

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
        logging.info(
            "Starting MSI archive install: archiveUrl=%s, msiPath=%s, mstCount=%s, properties=%s, hasAdditionalArgs=%s",
            archive_url,
            msi_path,
            len(mst_paths or []),
            len(properties or {}),
            bool(additional_args),
        )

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
            logging.info("MSI archive install completed: msiPath=%s", msi_path)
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
        logging.info(
            "Starting Linux package install: manager=%s, packages=%s",
            manager,
            packages,
        )

        if manager == "apt":
            env = {"DEBIAN_FRONTEND": "noninteractive"}
            update_output = self._run_process(
                ["apt-get", "update"], "apt-get update failed", env=env
            )
            install_output = self._run_process(
                ["apt-get", "install", "-y", "--no-install-recommends", *packages],
                "apt-get install failed",
                env=env,
            )
            logging.info("Linux package install completed: manager=%s, packages=%s", manager, packages)
            return update_output + "\n" + install_output

        if manager == "pacman":
            result = self._run_process(
                ["pacman", "-Sy", "--noconfirm", *packages],
                "pacman install failed",
            )
            logging.info("Linux package install completed: manager=%s, packages=%s", manager, packages)
            return result

        if manager == "emerge":
            command = self._resolve_emerge_command(packages)
            result = self._run_process(
                command,
                "emerge install failed",
            )
            logging.info("Linux package install completed: manager=%s, packages=%s", manager, packages)
            return result

        raise RuntimeError(f"Unsupported Linux package manager: {manager}")

    def _resolve_child_path(self, root, relative_path):
        resolved = (root / relative_path).resolve()
        if not str(resolved).startswith(str(root.resolve())):
            raise RuntimeError(f"Unsafe archive path: {relative_path}")
        if not resolved.exists():
            raise RuntimeError(f"Archive file not found: {relative_path}")
        return resolved

    def _resolve_emerge_command(self, packages):
        for py in ("python3", "python3.13", "python3.12", "python3.11", "python3.10"):
            try:
                probe = subprocess.run(
                    [py, "-c", "import portage, _emerge.main"],
                    stdout=subprocess.PIPE,
                    stderr=subprocess.PIPE,
                    text=True,
                    encoding="utf-8",
                    errors="replace",
                    env=self._build_subprocess_env(),
                )
            except OSError:
                continue
            if probe.returncode == 0:
                return [py, "-m", "_emerge.main", "--ask=n", *packages]
        return ["emerge", "--ask=n", *packages]

    def _default_winget_override_args(self, package_id, override_args):
        if override_args or not package_id:
            return None
        if self._is_anaconda_package(package_id):
            return (
                "/InstallationType=AllUsers /AddToPath=0 /RegisterPython=0 /S "
                "/D=C:\\ProgramData\\Anaconda3"
            )
        return None

    def _is_anaconda_package(self, package_id):
        return bool(package_id) and package_id.strip().lower() == "anaconda.anaconda3"

    def _install_anaconda_direct_fallback(
        self, winget_executable, package_id, version=None, source=None
    ):
        with tempfile.TemporaryDirectory(prefix="clientmachine-anaconda-") as work_dir:
            work_path = Path(work_dir)
            download_command = [
                str(winget_executable),
                "download",
                "--id",
                package_id,
                "--exact",
                "--accept-source-agreements",
                "--accept-package-agreements",
                "--download-directory",
                str(work_path),
            ]
            if source:
                download_command.extend(["--source", source])
            if version:
                download_command.extend(["--version", version])

            download_output = self._run_process(
                download_command, "winget download failed"
            )
            installer_path = self._find_downloaded_installer(work_path)
            if installer_path is None:
                raise RuntimeError(
                    "Anaconda direct install fallback failed: installer executable was "
                    "not found after winget download"
                )

            machine_install_command = [
                str(installer_path),
                "/InstallationType=AllUsers",
                "/AddToPath=0",
                "/RegisterPython=0",
                "/S",
                "/D=C:\\ProgramData\\Anaconda3",
            ]
            try:
                self._run_process(
                    machine_install_command, "Anaconda direct installer failed"
                )
                install_mode = "AllUsers"
            except RuntimeError as machine_error:
                logging.warning(
                    "Direct AllUsers Anaconda install failed, retrying JustMe mode: %s",
                    machine_error,
                )
                user_install_command = [
                    str(installer_path),
                    "/InstallationType=JustMe",
                    "/AddToPath=0",
                    "/RegisterPython=0",
                    "/S",
                    "/D=C:\\Anaconda3",
                ]
                self._run_process(
                    user_install_command, "Anaconda direct installer failed"
                )
                install_mode = "JustMe"

            return (
                (download_output + "\n\n") if download_output else ""
            ) + (
                "winget fallback applied: Anaconda installer was downloaded and executed "
                f"directly in {install_mode} mode from {installer_path.name}."
            )

    def _find_downloaded_installer(self, work_path):
        candidates = sorted(work_path.rglob("*.exe"))
        if not candidates:
            return None
        for candidate in candidates:
            if "anaconda" in candidate.name.lower():
                return candidate
        return candidates[0]

    def _run_process(self, command, error_prefix, env=None):
        try:
            logging.debug("Running process: command=%s", command)
            result = subprocess.run(
                command,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                text=True,
                encoding="utf-8",
                errors="replace",
                env=self._build_subprocess_env(env),
            )
        except OSError as e:
            raise RuntimeError(f"{error_prefix}: {e}") from e
        output = ((result.stdout or "") + "\n" + (result.stderr or "")).strip()
        normalized_output = self._normalize_process_output(output)
        if result.returncode != 0:
            logging.warning(
                "Process failed: errorPrefix=%s, exitCode=%s",
                error_prefix,
                result.returncode,
            )
            raise RuntimeError(
                f"{error_prefix} (exit code {result.returncode})\n{(normalized_output or output)[-4000:]}"
            )
        if normalized_output:
            return normalized_output[-4000:]
        return "OK"

    def _normalize_process_output(self, output):
        if not output:
            return ""
        normalized = self._sanitize_terminal_output(output)
        cleaned_lines = []
        for raw_line in normalized.split("\n"):
            line = raw_line.strip()
            if not line or self._is_progress_noise(line):
                continue
            if cleaned_lines and cleaned_lines[-1] == line:
                continue
            cleaned_lines.append(line)
        return "\n".join(cleaned_lines)

    def _is_progress_noise(self, line):
        if line in {"-", "\\", "|", "/"}:
            return True
        if re.fullmatch(r"[-\\|/\s]+", line):
            return True
        if any(symbol in line for symbol in ("█", "▒", "▓", "░")):
            return True
        return False

    def _normalize_shell_output(self, output):
        if not output:
            return ""
        normalized = self._sanitize_terminal_output(output)
        cleaned_lines = []
        for raw_line in normalized.split("\n"):
            line = raw_line.strip()
            if not line or self._is_progress_noise(line):
                continue
            if cleaned_lines and cleaned_lines[-1] == line:
                continue
            cleaned_lines.append(line)
        return "\n".join(cleaned_lines) if cleaned_lines else normalized.strip()

    def _sanitize_terminal_output(self, output):
        normalized = output.replace("\r\n", "\n").replace("\r", "\n")
        normalized = self._ansi_escape_re.sub("", normalized)
        normalized = self._apply_backspaces(normalized)
        normalized = self._control_chars_re.sub("", normalized)
        return normalized

    def _apply_backspaces(self, output):
        buffer = []
        for char in output:
            if char == "\b":
                if buffer and buffer[-1] != "\n":
                    buffer.pop()
                continue
            buffer.append(char)
        return "".join(buffer)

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
        try:
            raw = path.read_bytes()
        except Exception:
            return ""
        if not raw:
            return ""
        encodings = []
        if raw.startswith(b"\xff\xfe") or raw.startswith(b"\xfe\xff"):
            encodings.extend(["utf-16", "utf-16-le", "utf-16-be"])
        elif self._looks_like_utf16(raw, "little"):
            encodings.extend(["utf-16", "utf-16-le", "utf-16-be"])
        elif self._looks_like_utf16(raw, "big"):
            encodings.extend(["utf-16-be", "utf-16", "utf-16-le"])
        encodings.extend(["utf-8", "cp1251", "latin-1"])
        for encoding in encodings:
            try:
                return self._sanitize_text_output(
                    raw.decode(encoding, errors="replace")
                )
            except Exception:
                continue
        return ""

    def _looks_like_utf16(self, raw, byte_order):
        sample = raw[: min(len(raw), 2048)]
        if len(sample) < 4:
            return False
        marker_bytes = sample[1::2] if byte_order == "little" else sample[0::2]
        if not marker_bytes:
            return False
        marker_matches = sum(1 for value in marker_bytes if value in (0x00, 0x04))
        return (marker_matches / len(marker_bytes)) >= 0.2

    def _sanitize_text_output(self, value):
        sanitized = value.replace("\x00", "")
        return "".join(
            ch for ch in sanitized if ch in "\n\r\t" or ord(ch) >= 32
        )
