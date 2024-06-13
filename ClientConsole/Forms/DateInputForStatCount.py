import npyscreen


class DateInputForStatCount(npyscreen.ActionPopup):
    def create(self):
        self.start = self.add(npyscreen.TitleDateCombo, name='start')

    def on_ok(self):
        self.parentApp.getForm('StatCount').dateStart = self.start.value
        self.parentApp.getForm('StatCount').load()
        self.parentApp.change_form('StatCount')

    def on_cancel(self):
        self.parentApp.switchFormPrevious()