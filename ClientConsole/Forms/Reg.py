import npyscreen
import re


class Reg(npyscreen.ActionPopup):
    def create(self):
        self.myLogin = self.add(npyscreen.TitleText, name='login')
        self.myPassword = self.add(npyscreen.TitlePassword, name='password')
        self.myAgainPassword = self.add(npyscreen.TitlePassword, name='Repeat password')
        self.myEmail = self.add(npyscreen.TitleText, name='email')

    def on_ok(self):
        try:
            flag = True
            if len(self.myLogin.value) < 3:
                flag = False
                npyscreen.notify_confirm("The length of login must be more than 3 characters", title="Warning",
                                         wrap=True, wide=False, editw=1)
            if len(self.myPassword.value) < 6:
                flag = False
                npyscreen.notify_confirm("The length of password must be more than 6 characters", title="Warning",
                                         wrap=True, wide=False, editw=1)
            if self.myPassword.value != self.myAgainPassword.value:
                flag = False
                npyscreen.notify_confirm("Passwords don't match", title="Warning", wrap=True, wide=False, editw=1)
            if not re.search(r'^[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)+$', self.myEmail.value):
                flag = False
                npyscreen.notify_confirm("Invalid email", title="Warning", wrap=True, wide=False, editw=1)
            if flag:
                code = self.parentApp.bl.twoFactor(self.myEmail.value)
                self.parentApp.code = code
                self.parentApp.getForm('CodeCheck').action = "reg"
                self.parentApp.getForm('CodeCheck').login = self.myLogin.value
                self.parentApp.getForm('CodeCheck').password = self.myPassword.value
                self.parentApp.getForm('CodeCheck').AgainPassword = self.myAgainPassword.value
                self.parentApp.getForm('CodeCheck').email = self.myEmail.value
                self.parentApp.setNextForm('CodeCheck')
        except Exception as e:
            npyscreen.notify_confirm(f"Ooops, try again {e}", title="Warning", wrap=True, wide=False, editw=1)

    def on_cancel(self):
        self.myLogin.value, self.myPassword.value, self.myEmail.value = "", "", ""
        self.parentApp.change_form('MAIN')
