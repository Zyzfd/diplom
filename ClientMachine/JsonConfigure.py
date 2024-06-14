from AbstractConfigure import AbstractConfigure
import json


class JsonConfigure(AbstractConfigure):

    def __init__(self):
        self.address += "conf.json"

    def ParseName(self):
        with open(self.address, "r",encoding="utf-8") as json_file:
            data = json.load(json_file)
            return data["name"]

    def ParseIp(self):
        with open(self.address, "r") as json_file:
            data = json.load(json_file)
            return data["ip/url"]

    def ParsePortServer(self):
        with open(self.address, "r") as json_file:
            data = json.load(json_file)
            return data["port_server"]

    def ParsePort(self):
        with open(self.address, "r") as json_file:
            data = json.load(json_file)
            return data["port"]

    def ParseAdapter(self):
        with open(self.address, "r",encoding="utf-8") as json_file:
            data = json.load(json_file)
            return data["adapter"]