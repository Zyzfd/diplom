import json

from AbstractConfigure import AbstractConfigure


class JsonConfigure(AbstractConfigure):

    def __init__(self, config_path=None):
        if config_path:
            self.address = config_path
        else:
            self.address += "conf.json"

    def ParseName(self):
        with open(self.address, "r", encoding="utf-8") as json_file:
            data = json.load(json_file)
            return data["name"]

    def ParseIp(self):
        with open(self.address, "r") as json_file:
            data = json.load(json_file)
            return data["ip/url"]

    def ParsePort(self):
        with open(self.address, "r") as json_file:
            data = json.load(json_file)
            return data["port_machine"]

    def ParseAdapter(self):
        with open(self.address, "r", encoding="utf-8") as json_file:
            data = json.load(json_file)
            return data["adapter"]

    def ParseGroup(self):
        with open(self.address, "r", encoding="utf-8") as json_file:
            data = json.load(json_file)
            return data["group"]
