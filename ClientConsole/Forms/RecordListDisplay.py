from datetime import datetime

import npyscreen

from Forms.RecordList import RecordList


class RecordListDisplay(npyscreen.FormBaseNewWithMenus):
    MAIN_WIDGET_CLASS = RecordList
    def create(self):
        self.wMain = self.add(RecordList)
        self.menu = self.add_menu("Main menu", shortcut='m')
        self.menu.addItem("filter by date", self.changeDate, 'd')
        self.menu.addItem("filter by os", self.changeOs, 'o')
        self.menu.addItem("sort by name", self.srt_name, 'n')
        self.menu.addItem("reverse sort by name", self.srt_name_reverse, '^n')
        self.menu.addItem("sort by date register", self.srt_date, 'r')
        self.menu.addItem("reverse sort by date register", self.srt_date_reverse, '^r')
        self.menu.addItem("find by word", self.changeWord, 'f')
        self.menu.addItem("refresh", self.load_data, 'u')
        self.menu.addItem("exit", self.exit)
        self.dateStart = None
        self.dateEnd = None
        self.state_oses = []
        self.oses = []
        self.filter = None
        self.load_data()

    def changeOs(self):
        self.parentApp.switchForm("OsInput")
    def changeDate(self):
        self.parentApp.switchForm("DateInput")

    def exit(self):
        exit()

    def changeWord(self):
        self.parentApp.switchForm("WordInput")
    def flt_date(self):
        self.pcs = self.parentApp.bl.filter_by_date(datetime.strftime(self.dateStart, "%Y-%m-%d"),
                                                    datetime.strftime(self.dateEnd, "%Y-%m-%d"))
        self.update_list()
    def flt_os(self):
        self.pcs = self.parentApp.bl.filter_by_os(self.oses)
        self.update_list()

    def srt_name(self):
        self.pcs = self.parentApp.bl.sort_by_name()
        self.update_list()
    def srt_name_reverse(self):
        self.pcs = self.parentApp.bl.sort_by_name(True)
        self.update_list()

    def srt_date(self):
        self.pcs = self.parentApp.bl.sort_by_date()
        self.update_list()

    def srt_date_reverse(self):
        self.pcs = self.parentApp.bl.sort_by_date(True)
        self.update_list()

    def find(self):
        self.pcs = self.parentApp.bl.find(self.filter)
        self.update_list()
    def load_data(self):
        self.pcs = self.parentApp.bl.getMachines()
        self.wMain.values = self.pcs
        for pc in self.pcs:
            if pc.getOs() not in self.state_oses:
                self.state_oses.append(pc.getOs())
        self.wMain.display()
    def update_list(self):
        self.wMain.values = self.pcs
        self.wMain.display()