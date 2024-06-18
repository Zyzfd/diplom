import npyscreen


class DateInputForStatCount(npyscreen.ActionPopup):
    def create(self):
        self.start = self.add(npyscreen.TitleDateCombo, name='start')

    def on_ok(self):
        try:
            self.parentApp.getForm('StatCount').dateStart = self.start.value
            self.parentApp.getForm('StatCount').load()
            self.parentApp.change_form('StatCount')
        except ValueError as e:
            npyscreen.notify_confirm(f"Invalid date", title="Warning", wrap=True, wide=False, editw=1)
            self.parentApp.switchFormPrevious()
        except Exception as e:
            npyscreen.notify_confirm(f"Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)
            self.parentApp.switchFormPrevious()

    def on_cancel(self):
        self.parentApp.switchFormPrevious()