import npyscreen


class Reg(npyscreen.ActionPopup):
    def create(self):
        self.myLogin = self.add(npyscreen.TitleText, name='login')
        self.myPassword = self.add(npyscreen.TitlePassword, name='password')
        self.myEmail = self.add(npyscreen.TitleText, name='email')

    def on_ok(self):
        try:
            user, code = self.parentApp.bl.register(self.myLogin.value, self.myPassword.value, self.myEmail.value)
            self.parentApp.code = code
            self.parentApp.user = user
            self.parentApp.setNextForm('CodeCheck')
        except Exception as e:
            npyscreen.notify_confirm(f"Ooops, try again {e}", title="Warning", wrap=True, wide=False, editw=1)

    def on_cancel(self):
        self.myLogin.value, self.myPassword.value, self.myEmail.value = "", "", ""
        self.parentApp.change_form('MAIN')
