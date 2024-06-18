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
        self.menu.addItem("Statics life", self.life, '1')
        self.menu.addItem("Statics count", self.count, '2')
        self.menu.addItem("Profile", self.profile, 'p')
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

    def life(self):
        self.parentApp.switchForm("DateInputForLife")
    def count(self):
        self.parentApp.switchForm("DateInputForCount")

    def profile(self):
        self.parentApp.switchForm("Prof")

    def exit(self):
        exit()

    def changeWord(self):
        self.parentApp.switchForm("WordInput")
    def flt_date(self):
        try:
            self.pcs = self.parentApp.bl.filter_by_date(datetime.strftime(self.dateStart, "%Y-%m-%d"),
                                                        datetime.strftime(self.dateEnd, "%Y-%m-%d"))
            self.update_list()
        except Exception as e:
            npyscreen.notify_confirm(f"Filter date: ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)

    def flt_os(self):
        try:
            self.pcs = self.parentApp.bl.filter_by_os(self.oses)
            self.update_list()
        except Exception as e:
            npyscreen.notify_confirm(f"Filter os: Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)


    def srt_name(self):
        try:
            self.pcs = self.parentApp.bl.sort_by_name()
            self.update_list()
        except Exception as e:
            npyscreen.notify_confirm(f"Sort name: Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)

    def srt_name_reverse(self):
        try:
            self.pcs = self.parentApp.bl.sort_by_name(True)
            self.update_list()
        except Exception as e:
            npyscreen.notify_confirm(f"Sort name rev: Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)


    def srt_date(self):
        try:
            self.pcs = self.parentApp.bl.sort_by_date()
            self.update_list()
        except Exception as e:
            npyscreen.notify_confirm(f"Sort date: Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)


    def srt_date_reverse(self):
        try:
            self.pcs = self.parentApp.bl.sort_by_date(True)
            self.update_list()
        except Exception as e:
            npyscreen.notify_confirm(f"Sort date rev: Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)


    def find(self):
        try:
            self.pcs = self.parentApp.bl.find(self.filter)
            self.update_list()
        except Exception as e:
            npyscreen.notify_confirm(f"Search: Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)

    def load_data(self):
        try:
            self.pcs = self.parentApp.bl.getMachines()
            self.wMain.values = self.pcs
            for pc in self.pcs:
                if pc.getOs() not in self.state_oses:
                    self.state_oses.append(pc.getOs())
            self.wMain.display()
        except Exception as e:
            npyscreen.notify_confirm(f"Load data: Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)

    def update_list(self):
        self.wMain.values = self.pcs
        self.wMain.display()