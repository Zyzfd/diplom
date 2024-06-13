from datetime import datetime

import npyscreen


class StatCount(npyscreen.ActionForm):
    def create(self):
        self.dateStart = None
        self.grid = self.add(npyscreen.GridColTitles,col_titles=['name', 'mac','date'])
        self.grid.values = []
        self.pcs = None

    def load(self):
        try:
            self.pcs = self.parentApp.bl.getStaticsCoutReg(datetime.strftime(self.dateStart, "%Y-%m-%d"))
            for pc in self.pcs:
                mid = []
                mid.append([pc.getName()])
                mid.append([pc.getMacAddres()])
                mid.append([datetime.strftime(pc.getDateRegistration(), "%Y-%m-%d")])
                self.grid.values.append(mid)
            self.grid.display()
        except Exception as e:
            npyscreen.notify_confirm(f"Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)

    def on_ok(self):
        self.grid.values = []
        self.parentApp.change_form('List')