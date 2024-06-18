import npyscreen


class EmailCheck(npyscreen.ActionPopup):
    def create(self):
        self.action = ""
        self.login = ""
        self.password = ""
        self.AgainPassword = ""
        self.email = ""
        self.code = self.add(npyscreen.TitleText, name='code')

    def on_ok(self):
        try:
            if self.code.value == self.parentApp.code:
                if self.action == "reg":
                    self.parentApp.user = self.parentApp.bl.register(
                    self.login,
                    self.password,
                    self.AgainPassword,
                    self.email)
                elif self.action == "update":
                    self.parentApp.user = self.parentApp.bl.update(
                        self.login,
                        self.password,
                        self.AgainPassword,
                        self.email)
                self.code.value = ""
                self.parentApp.change_form('List')
            else:
                npyscreen.notify_confirm("Invalide code", title="Warning", wrap=True, wide=False, editw=1)
        except Exception as e:
            npyscreen.notify_confirm(f"Error: {e}", title="Warning", wrap=True, wide=False, editw=1)

    def on_cancel(self):
        self.code.value = ""
        self.parentApp.switchFormPrevious()
