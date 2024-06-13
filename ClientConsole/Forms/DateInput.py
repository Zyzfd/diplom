import npyscreen


class DateInput(npyscreen.ActionPopup):
    def create(self):
        self.start = self.add(npyscreen.TitleDateCombo, name='start')
        self.end = self.add(npyscreen.TitleDateCombo, name='end')

    def on_ok(self):
        self.parentApp.getForm('List').dateStart = self.start.value
        self.parentApp.getForm('List').dateEnd = self.end.value
        self.parentApp.getForm('List').flt_date()
        self.parentApp.change_form('List')

    def on_cancel(self):
        self.parentApp.switchFormPrevious()