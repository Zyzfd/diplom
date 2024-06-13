import npyscreen


class EmailCheck(npyscreen.ActionPopup):
    def create(self):
        self.code = self.add(npyscreen.TitleText, name='code')

    def on_ok(self):
        if self.code.value == self.parentApp.code:
            self.parentApp.change_form('List')
        else:
            npyscreen.notify_confirm("Invalide code", title="Warning", wrap=True, wide=False, editw=1)

    def on_cancel(self):
        self.parentApp.switchFormPrevious()
