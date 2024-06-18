import npyscreen
class Auth(npyscreen.ActionPopup):

    def create(self):
        self.myLogin = self.add(npyscreen.TitleText, name='login')
        self.myPassword = self.add(npyscreen.TitlePassword, name='password')

    def on_ok(self):
        try:

            user = self.parentApp.bl.auth(self.myLogin.value,self.myPassword.value)
            self.parentApp.code = self.parentApp.bl.twoFactor(user.getEmail())
            self.parentApp.user = user
            self.parentApp.setNextForm('CodeCheck')
        except Exception as e:
            npyscreen.notify_confirm(f"Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)

    def on_cancel(self):
        self.myLogin.value, self.myPassword.value = "", ""
        self.parentApp.change_form('MAIN')