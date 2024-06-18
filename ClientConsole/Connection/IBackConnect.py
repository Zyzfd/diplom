class IBackConnect:

    def getMachines(self):
        pass

    def getProgramsForMachine(self, id):
        pass

    def runUpdate(self, id):
        pass

    def runTurnOff(self, id):
        pass

    def runCommand(self, id, cmd, user=None):
        pass

    def auth(self, login, password):
        pass

    def register(self, login, password, anotherPassword, email):
        pass

    def update(self, login, password, anotherPassword, email):
        pass

    def getStaticsTimeLive(self, start, end):
        pass
