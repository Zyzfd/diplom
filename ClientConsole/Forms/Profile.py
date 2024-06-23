import npyscreen
import re


class Profile(npyscreen.ActionPopup):
    def create(self):
        self.user = self.parentApp.user
        self.myLogin = self.add(npyscreen.TitleText, name='login', value=self.user.getLogin() ,editable=False)
        self.myPassword = self.add(npyscreen.TitlePassword, name='Old password')
        self.myAgainPassword = self.add(npyscreen.TitlePassword, name='new password')
        self.myEmail = self.add(npyscreen.TitleText, value=self.user.getEmail(), name='email')

    def on_ok(self):
        try:
            flag = True
            if len(self.myPassword.value) < 6:
                flag = False
                npyscreen.notify_confirm("The length of password must be more than 6 characters", title="Warning", wrap=True, wide=False, editw=1)
            if len(self.myAgainPassword.value) > 0 and len(self.myAgainPassword.value) < 6:
                flag = False
                npyscreen.notify_confirm("The length of password must be more than 6 characters", title="Warning",
                                         wrap=True, wide=False, editw=1)
            if not re.search(r'^[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)+$', self.myEmail.value):
                flag = False
                npyscreen.notify_confirm("Invalid email", title="Warning", wrap=True, wide=False, editw=1)
            if flag:
                code = self.parentApp.bl.twoFactor(self.myEmail.value)
                self.parentApp.code = code
                self.parentApp.getForm('CodeCheck').action = "update"
                self.parentApp.getForm('CodeCheck').login = self.myLogin.value
                self.parentApp.getForm('CodeCheck').password = self.myPassword.value
                self.parentApp.getForm('CodeCheck').AgainPassword = self.myAgainPassword.value
                self.parentApp.getForm('CodeCheck').email = self.myEmail.value
                self.parentApp.setNextForm('CodeCheck')
        except Exception as e:
            npyscreen.notify_confirm(f"Ooops, try again {e}", title="Warning", wrap=True, wide=False, editw=1)

    def on_cancel(self):
        self.parentApp.switchFormPrevious()
