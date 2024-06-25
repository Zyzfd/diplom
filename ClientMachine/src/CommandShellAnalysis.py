import subprocess
import platform
from IAnalysis import IAnalysis


class CommandShellAnalysis(IAnalysis):
    def SetPlatform(self):
        if platform.system() == "Windows":
            return "Windows"
        elif platform.system() == "Linux":
            os_id = self.run_command("lsb_release -i", "utf-8")
            if "mint" in os_id.lower():
                return "Mint"
            if "arch" in os_id.lower():
                return "Arch"
            if "debian" in os_id.lower():
                return "Debian"
            if "gentoo" in os_id.lower():
                return "Calculate"
    def run_command(self,cmd, codec):
        result = subprocess.run(cmd, shell=True,
                                stdout=subprocess.PIPE,
                                stderr=subprocess.PIPE,
                                text=True, encoding=codec)
        return result.stdout + result.stderr