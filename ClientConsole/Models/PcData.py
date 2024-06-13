from Models.IPcData import IPcData


class PcData(IPcData):
    def __init__(self, id, name,ip, mac_address, os,date_registration, status):
        self.id = id
        self.name = name
        self.ip = ip
        self.mac_address = mac_address
        self.os = os
        self.date_registration = date_registration
        self.status = status
    def getId(self):
        return self.id
    def getName(self):
        return self.name
    def getIp(self):
        return self.ip
    def getMacAddres(self):
        return self.mac_address
    def getOs(self):
        return self.os
    def getStatus(self):
        return self.status
    def getDateRegistration(self):
        return self.date_registration
    def getData(self):
        return {"id":self.id,
        "name": self.name,
        "ip": self.ip,
        "mac_address": self.mac_address,
        "os": self.os,
        "date_registration": self.date_registration.strftime("%Y-%m-%d"),
        "status": self.status}