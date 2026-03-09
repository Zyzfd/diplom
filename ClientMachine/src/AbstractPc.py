import ipaddress


class AbstractPc:
    _codec = ""
    _goingCommand = ""
    _start_path = ""

    def getStartPath(self):
        pass

    def getGoingCommand(self):
        pass

    def __init__(self):
        pass

    def getName(self):
        pass

    def getIp(self):
        pass

    def getMacAddress(self):
        pass

    def getOs(self):
        pass

    def getGroup(self):
        pass

    def getData(self):
        pass

    def run_command(self, cmd):
        pass

    def calculate_broadcast_from_cidr(self, cidr):
        if not cidr:
            return None
        try:
            return str(ipaddress.ip_interface(cidr).network.broadcast_address)
        except ValueError:
            return None
