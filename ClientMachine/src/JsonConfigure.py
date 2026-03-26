import json

from AbstractConfigure import AbstractConfigure


class JsonConfigure(AbstractConfigure):

    def __init__(self, config_path=None):
        if config_path:
            self.address = config_path
        else:
            self.address += "conf.json"

    def _load(self):
        with open(self.address, "r", encoding="utf-8-sig") as json_file:
            return json.load(json_file)

    def ParseName(self):
        data = self._load()
        return data["name"]

    def ParseIp(self):
        data = self._load()
        return data["ip/url"]

    def ParsePort(self):
        data = self._load()
        return data["port_machine"]

    def ParseAdapter(self):
        data = self._load()
        return data["adapter"]

    def ParseGroup(self):
        data = self._load()
        return data["group"]

    def ParseServiceName(self):
        data = self._load()
        return data.get("service_name")
