import re
import winreg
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

    def _iter_uninstall_entries(self, hive, subkey, view_flag, arch_label, source_label):
        results = []
        try:
            with winreg.OpenKey(hive, subkey, 0, winreg.KEY_READ | view_flag) as root:
                i = 0
                while True:
                    try:
                        sub_name = winreg.EnumKey(root, i)
                        i += 1
                        with winreg.OpenKey(root, sub_name) as app_key:
                            def q(name):
                                try:
                                    return winreg.QueryValueEx(app_key, name)[0]
                                except FileNotFoundError:
                                    return None
                            name = q('DisplayName')
                            version = q('DisplayVersion')
                            if not name:  # часто встречаются служебные записи без DisplayName
                                continue
                            results.append({
                                'name': name,
                                'version': version or '',
                                'publisher': q('Publisher') or '',
                                'install_location': q('InstallLocation') or '',
                                'uninstall_string': q('UninstallString') or '',
                                'install_date': q('InstallDate') or '',
                                'source': f"{source_label}:{subkey}\\{sub_name}",
                                'arch': arch_label,
                            })
                    except OSError:
                        break
        except FileNotFoundError:
            pass
        return results

    def get_installed_programs(self):
        # Ветки реестра
        UNINSTALL = r"Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall"

        entries = []

        # HKLM 64‑битный вид
        entries += self._iter_uninstall_entries(winreg.HKEY_LOCAL_MACHINE, UNINSTALL,
                                                winreg.KEY_WOW64_64KEY, 'x64', 'HKLM')
        # HKLM 32‑битный вид (на 64‑битной ОС)
        entries += self._iter_uninstall_entries(winreg.HKEY_LOCAL_MACHINE, UNINSTALL,
                                                winreg.KEY_WOW64_32KEY, 'x86', 'HKLM')
        # HKCU (per‑user). WOW64-флаги тут обычно игнорируются
        entries += self._iter_uninstall_entries(winreg.HKEY_CURRENT_USER, UNINSTALL,
                                                0, 'user', 'HKCU')

        # (Необязательно) простая дедупликация по (name, version)
        seen = set()
        deduped = []
        for e in entries:
            key = (e['name'].strip(), e['version'].strip())
            if key not in seen:
                seen.add(key)
                deduped.append(e)
        return deduped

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
