import re
try:
    import winreg
except ImportError:
    winreg = None
import subprocess

from AbstractPc import AbstractPc

class WinPc(AbstractPc):
    def run_command(self, cmd, context="C:\\", going=False):
        if going:
            cmd += f" & {self._goingCommand}"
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

        self._codec = "cp866"
        self._goingCommand = "cd"
        self._start_path = "C:\\"

        self.__Name_Pc = conf.ParseName()

        result = (
            self.run_command(
                f'netsh interface ip show config name="{conf.ParseAdapter()}" | findstr /i "IP-"'
            )
            .rstrip()
            .split(" ")[-1]
        )
        checkIp = re.search(
            r"\d{1,3}-\d{1,3}-\d{1,3}-\d{1,3}", result.replace(".", "-")
        )
        if checkIp is None:
            print(f"Check network adapter:{conf.ParseAdapter()} !!!")
            exit()

        self.__ip = result

        self.__mac_Address = self.run_command(
            f'getmac /V | findstr "{conf.ParseAdapter()}"'
        ).rsplit()[-2]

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
