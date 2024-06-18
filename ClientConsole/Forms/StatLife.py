from datetime import datetime

import npyscreen


class StatLife(npyscreen.ActionForm):
    def create(self):
        self.dateStart = None
        self.dateEnd = None
        self.title = self.add(npyscreen.TitleText, name="Period", editable=False)
        self.grid = self.add(npyscreen.GridColTitles, col_titles=['name', 'mac','date','life'])
        self.grid.values = []
        self.pcs = None


    def load(self):
        try:
            self.title.value = f"{datetime.strftime(self.dateStart, '%d-%m-%Y')} --- {datetime.strftime(self.dateEnd, '%d-%m-%Y')}"
            self.pcs = self.parentApp.bl.getStaticsTimeLive(datetime.strftime(self.dateStart, "%d-%m-%Y"),
                                                            datetime.strftime(self.dateEnd, "%d-%m-%Y"))
            for pc in self.pcs:
                mid = []
                mid.append([pc[0].getName()])
                mid.append([pc[0].getMacAddres()])
                mid.append([datetime.strftime(pc[0].getDateRegistration(), "%d-%m-%Y")])
                mid.append([pc[1]])
                self.grid.values.append(mid)
            self.grid.display()
        except Exception as e:
            self.grid.values = []
            raise Exception(e)

    def on_ok(self):
        self.parentApp.getForm('FileChoose').pcs = self.pcs
        self.parentApp.getForm('FileChoose').title = f"Period: {self.dateStart} --- {self.dateEnd}"
        self.parentApp.getForm('FileChoose').statistic = "life"
        self.parentApp.switchForm('FileChoose')

    def on_cancel(self):
        self.grid.values = []
        self.parentApp.change_form('List')