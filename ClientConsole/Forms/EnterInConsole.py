import npyscreen
class EnterForm(npyscreen.FormBaseNew):

    def create(self):
        self.buttonAuth = self.add(npyscreen.ButtonPress, name="Authorization", when_pressed_function=self.Auth)
        self.buttonReg = self.add(npyscreen.ButtonPress, name="Registration", when_pressed_function=self.Reg)
        self.add_handlers({"^C" : self.exitC})
    def Auth(self):
        self.parentApp.change_form('Auth')

    def Reg(self):
        self.parentApp.change_form('Reg')

    def exitC(self):
        print("program was finished")
        exit(0)