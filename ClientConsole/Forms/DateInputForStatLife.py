import npyscreen


class DateInputForStatLife(npyscreen.ActionPopup):
    def create(self):
        self.start = self.add(npyscreen.TitleDateCombo, name='start')
        self.end = self.add(npyscreen.TitleDateCombo, name='end')

    def on_ok(self):
        self.parentApp.getForm('StatLife').dateStart = self.start.value
        self.parentApp.getForm('StatLife').dateEnd = self.end.value
        self.parentApp.getForm('StatLife').load()
        self.parentApp.change_form('StatLife')

    def on_cancel(self):
        self.parentApp.switchFormPrevious()