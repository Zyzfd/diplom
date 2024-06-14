from datetime import datetime

import npyscreen


class StatLife(npyscreen.ActionForm):
    def create(self):
        self.dateStart = None
        self.dateEnd = None
        self.grid = self.add(npyscreen.GridColTitles, col_titles=['name', 'mac','date','life'])
        self.grid.values = []
        self.pcs = None


    def load(self):
        try:
            self.pcs = self.parentApp.bl.getStaticsTimeLive(datetime.strftime(self.dateStart, "%Y-%m-%d"),
                                                            datetime.strftime(self.dateEnd, "%Y-%m-%d"))
            for pc in self.pcs:
                mid = []
                mid.append([pc[0].getName()])
                mid.append([pc[0].getMacAddres()])
                mid.append([datetime.strftime(pc[0].getDateRegistration(), "%Y-%m-%d")])
                mid.append([pc[1]])
                self.grid.values.append(mid)
            self.grid.display()
        except Exception as e:
            self.grid.values = []
            raise Exception(e)

    def on_ok(self):
        self.parentApp.getForm('FileChoose').pcs = self.pcs
        self.parentApp.switchForm('FileChoose')

    def on_cancel(self):
        self.grid.values = []
        self.parentApp.change_form('List')