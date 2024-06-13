import json

from Connection.Configuration.AbstractConfigure import AbstractConfigure


class JsonConfigure(AbstractConfigure):

    def __init__(self):
        self.address += ".json"

    def ParseIp(self):
        with open(self.address, "r") as json_file:
            data = json.load(json_file)
            return data["ip/url"]
    def ParsePort(self):
        with open(self.address, "r") as json_file:
            data = json.load(json_file)
            return data["port"]
    def ParseEmail(self):
        with open(self.address, "r") as json_file:
            data = json.load(json_file)
            return data["email"]
    def ParseEmailPassword(self):
        with open(self.address, "r") as json_file:
            data = json.load(json_file)
            return data["email_password"]