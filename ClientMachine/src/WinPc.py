import logging
import re
import ipaddress
try:
    import winreg
except ImportError:
    winreg = None
import subprocess

from AbstractPc import AbstractPc

class WinPc(AbstractPc):
    def _decode_windows_output(self, payload, prefer_utf8=False):
        if not payload:
            return ""
        encodings = ["utf-8", "utf-8-sig", self._codec, "cp1251"]
        if not prefer_utf8:
            encodings = [self._codec, "cp1251", "utf-8", "utf-8-sig"]
        seen = set()
        for encoding in encodings:
            if not encoding or encoding in seen:
                continue
            seen.add(encoding)
            try:
                return payload.decode(encoding)
            except UnicodeDecodeError:
                continue
        fallback = self._codec or "utf-8"
        return payload.decode(fallback, errors="replace")

    def _should_run_without_shell(self, cmd, going):
        if going or not cmd:
            return False
        normalized = cmd.lstrip().lower()
        return normalized.startswith("powershell.exe ") or normalized.startswith("powershell ")

    def run_command(self, cmd, context="C:\\", going=False):
        if going:
            cmd += f" & {self._goingCommand}"
        use_shell = not self._should_run_without_shell(cmd, going)
        logging.debug(
            "Windows run_command: context=%s, going=%s, shell=%s, command=%s",
            context,
            going,
            use_shell,
            cmd,
        )
        try:
            result = subprocess.run(
                cmd,
                shell=use_shell,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                cwd=context,
                text=False,
            )
        except OSError:
            if not use_shell:
                logging.exception(
                    "Direct Windows command execution failed, retrying through shell: command=%s",
                    cmd,
                )
                result = subprocess.run(
                    cmd,
                    shell=True,
                    stdout=subprocess.PIPE,
                    stderr=subprocess.PIPE,
                    cwd=context,
                    text=False,
                )
            else:
                raise
        prefer_utf8 = not use_shell
        return self._decode_windows_output(
            result.stderr, prefer_utf8=prefer_utf8
        ) + self._decode_windows_output(result.stdout, prefer_utf8=prefer_utf8)

    def run_powershell(self, script):
        result = subprocess.run(
            [
                "powershell",
                "-NoProfile",
                "-NonInteractive",
                "-ExecutionPolicy",
                "Bypass",
                "-Command",
                script,
            ],
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=False,
        )
        return (
            self._decode_windows_output(result.stderr, prefer_utf8=True)
            + self._decode_windows_output(result.stdout, prefer_utf8=True)
        ).strip()

    def __init__(self, conf):
        super().__init__()

        self._codec = "cp866"
        self._goingCommand = "cd"
        self._start_path = "C:\\"

        self.__Name_Pc = conf.ParseName()
        self.__client_port = conf.ParsePort()

        adapter = conf.ParseAdapter()
        cidr_result = self.run_powershell(
            "$ErrorActionPreference='SilentlyContinue'; "
            "$entry = Get-NetIPAddress -InterfaceAlias '%s' -AddressFamily IPv4 | "
            "Where-Object { $_.IPAddress -notlike '169.254.*' } | "
            "Select-Object -First 1; "
            "if ($entry) { Write-Output ($entry.IPAddress + '/' + $entry.PrefixLength) }"
            % adapter.replace("'", "''")
        ).rstrip()
        self.__ip = cidr_result.split("/")[0] if cidr_result else ""
        self.__broadcast_ip = None
        try:
            if cidr_result:
                self.__broadcast_ip = str(
                    ipaddress.ip_interface(cidr_result).network.broadcast_address
                )
        except ValueError:
            self.__broadcast_ip = None

        checkIp = re.search(
            r"\d{1,3}-\d{1,3}-\d{1,3}-\d{1,3}", self.__ip.replace(".", "-")
        )
        if checkIp is None:
            logging.error("Invalid or missing Windows network adapter: adapter=%s", adapter)
            raise SystemExit(1)

        mac_result = self.run_powershell(
            "$ErrorActionPreference='SilentlyContinue'; "
            "$mac = Get-NetAdapter -Name '%s' | Select-Object -First 1 -ExpandProperty MacAddress; "
            "if ($mac) { Write-Output $mac }"
            % adapter.replace("'", "''")
        ).rstrip()
        self.__mac_Address = mac_result.replace("-", ":")

        result = (
            self.run_command('systeminfo | findstr /i "windows "')
            .splitlines()[0]
            .split()
        )
        index = result.index("Windows")
        res = ""
        while index < len(result):
            res += f"{result[index]} "
            index += 1

        self.__os = res

        self.__group = conf.ParseGroup()
        logging.info(
            "Windows PC context initialized: name=%s, ip=%s, mac=%s, os=%s, group=%s",
            self.__Name_Pc,
            self.__ip,
            self.__mac_Address,
            self.__os,
            self.__group,
        )

    def getStartPath(self):
        return self._start_path

    def getGoingCommand(self):
        return self._goingCommand

    def getName(self):
        return self.__Name_Pc

    def getIp(self):
        return self.__ip

    def getMacAddress(self):
        return self.__mac_Address

    def getOs(self):
        return self.__os

    def getGroup(self):
        return self.__group

    def getData(self):
        return self.build_registration_data(
            self.__Name_Pc,
            self.__ip,
            self.__mac_Address,
            self.__os,
            self.__group,
            self.__broadcast_ip,
            client_port=self.__client_port,
        )
