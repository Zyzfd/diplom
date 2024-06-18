from datetime import datetime

import npyscreen


class StatCount(npyscreen.ActionForm):
    def create(self):
        self.dateStart = None
        self.title = self.add(npyscreen.TitleText, name="Day", editable=False)
        self.grid = self.add(npyscreen.GridColTitles,col_titles=['name', 'mac','date'])
        self.grid.values = []
        self.pcs = None

    def load(self):
        try:
            self.title.value = f"{datetime.strftime(self.dateStart, '%d-%m-%Y')}"
            self.pcs = self.parentApp.bl.getStaticsCoutReg(datetime.strftime(self.dateStart, "%d-%m-%Y"))
            for pc in self.pcs:
                mid = []
                mid.append([pc.getName()])
                mid.append([pc.getMacAddres()])
                mid.append([datetime.strftime(pc.getDateRegistration(), "%d-%m-%Y ")])
                self.grid.values.append(mid)
            self.grid.values.append([f"Total {len(self.pcs)} machines"])
            self.grid.display()
        except Exception as e:
            self.grid.values = []
            raise Exception(e)


    def on_ok(self):
        self.parentApp.getForm('FileChoose').statistic = "count"
        self.parentApp.switchForm('FileChoose')

    def on_cancel(self):
        self.grid.values = []
        self.parentApp.change_form('List')