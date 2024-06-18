class IBusinessLogic:
    def getMachines(self):
        pass

    def getMachine(self, id):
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
    def getStaticsCoutReg(self, start):
        pass

    def filter_by_date(self,start,end):
        pass

    def filter_by_os(self,os):
        pass

    def sort_by_name(self,sort=True):
        pass

    def sort_by_date(self,sort=True):
        pass

    def find(self,filter):
        pass