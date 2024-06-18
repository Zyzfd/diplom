import json

from Connection.Configuration.AbstractConfigure import AbstractConfigure


class JsonConfigure(AbstractConfigure):

    def __init__(self):
        self.address += ".json"

    def ParseIp(self):
        with open(self.address, "r") as json_file:
            data = json.load(json_file)
            return data["ip/url"]
