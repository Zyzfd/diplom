import logging
import re
import subprocess

from AbstractPc import AbstractPc


class CalculatePc(AbstractPc):

    def __run_args(self, args, context=None):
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

    def __read_adapter_cidr(self, adapter):
        output = self.__run_args(["ip", "-o", "-4", "addr", "show", adapter])
        for line in output.splitlines():
            parts = line.split()
            if len(parts) >= 4:
                return parts[3].strip()
        return ""

    def __read_mac_address(self, adapter):
        output = self.__run_args(["ip", "link", "show", adapter])
        match = re.search(r"link/ether\s+([0-9a-f:]{17})", output, re.IGNORECASE)
        return match.group(1).lower() if match else ""

    def __read_os_name(self):
        output = self.__run_args(["lsb_release", "-d"]).strip()
        return output.split(":", 1)[1].strip() if ":" in output else output

    def run_command(self, cmd, context="/etc/", going=False):
        if going:
            cmd += f" ; {self._placeCommand}"
        logging.debug(
            "Calculate run_command: context=%s, going=%s, command=%s",
            context,
            going,
            cmd,
        )
        result = subprocess.run(
            cmd,
            shell=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            cwd=context,
            text=True,
            encoding=self._codec,
            env=self._build_subprocess_env(),
        )
        return self._normalize_shell_output(result.stderr + result.stdout)

    def __init__(self, conf):
        super().__init__()

        self._codec = "utf-8"
        self._goingCommand = "cd"
        self._placeCommand = "pwd"
        self._start_path = "/etc/"

        self.__Name_Pc = conf.ParseName()
        self.__client_port = conf.ParsePort()
        adapter = conf.ParseAdapter()
        cidr = self.__read_adapter_cidr(adapter)

        self.__ip = cidr.split("/")[0] if cidr else ""
        self.__broadcast_ip = self.calculate_broadcast_from_cidr(cidr)

        checkIp = re.search(
            r"\d{1,3}-\d{1,3}-\d{1,3}-\d{1,3}", self.__ip.replace(".", "-")
        )
        if checkIp is None:
            logging.error("Invalid or missing Calculate network adapter: adapter=%s", adapter)
            raise SystemExit(1)

        self.__mac_Address = self.__read_mac_address(adapter)

        self.__os = self.__read_os_name()

        self.__group = conf.ParseGroup()
        logging.info(
            "Calculate PC context initialized: name=%s, ip=%s, mac=%s, os=%s, group=%s",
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
