import re
import subprocess

from AbstractPc import AbstractPc


class MintPc(AbstractPc):

    def run_command(self, cmd, context="/etc/", going=False):
        if going:
            cmd += f" ; {self._placeCommand}"
            print(cmd)
        result = subprocess.run(
            cmd,
            shell=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            cwd=context,
            text=True,
            encoding=self._codec,
        )
        return result.stderr + result.stdout

    def __init__(self, conf):
        super().__init__()

        self._codec = "utf-8"
        self._goingCommand = "cd"
        self._start_path = "/etc/"
        self._placeCommand = "pwd"

        self.__Name_Pc = conf.ParseName()

        self.__ip = self.run_command(
            "ip --brief address show enp0s3 | awk '{print $3}' | cut -d'/' -f1"
        ).rstrip()

        checkIp = re.search(
            r"\d{1,3}-\d{1,3}-\d{1,3}-\d{1,3}", self.__ip.replace(".", "-")
        )
        if checkIp is None:
            print(f"Check network adapter:{conf.ParseAdapter()} !!!")
            raise SystemExit(1)

        self.__mac_Address = self.run_command(
            "ifconfig -a | grep ether | gawk '{print $2}'"
        ).rstrip()

        self.__os = (
            self.run_command("inxi -S | gawk '/Distro/ {print }'")
            .replace("Distro: ", "")
            .replace("Desktop: ", "")
            .rstrip()
        )

        self.__group = conf.ParseGroup()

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
        return {
            "name": self.__Name_Pc,
            "ip": self.__ip,
            "mac": self.__mac_Address,
            "os": self.__os,
            "pcGroup": self.__group,
        }
