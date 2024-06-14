import npyscreen


class DateInputForStatLife(npyscreen.ActionPopup):
    def create(self):
        self.start = self.add(npyscreen.TitleDateCombo, name='start')
        self.end = self.add(npyscreen.TitleDateCombo, name='end')

    def on_ok(self):
        try:
            self.parentApp.getForm('StatLife').dateStart = self.start.value
            self.parentApp.getForm('StatLife').dateEnd = self.end.value
            self.parentApp.getForm('StatLife').load()
            self.parentApp.change_form('StatLife')
        except ValueError as e:
            npyscreen.notify_confirm(f"Invalid date", title="Warning", wrap=True, wide=False, editw=1)
            self.parentApp.switchFormPrevious()
        except Exception as e:
            npyscreen.notify_confirm(f"Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)
            self.parentApp.switchFormPrevious()
    def on_cancel(self):
        self.parentApp.switchFormPrevious()