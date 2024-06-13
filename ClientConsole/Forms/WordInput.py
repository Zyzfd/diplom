import npyscreen


class WordInput(npyscreen.ActionPopup):
    def create(self):
        self.word = self.add(npyscreen.TitleText, name="filter")

    def on_ok(self):
        if len(self.word.value) == 0:
            npyscreen.notify_confirm(f"input word or exit", title="Warning", wrap=True, wide=False, editw=1)
        else:
            self.parentApp.getForm('List').filter = self.word.value
            self.parentApp.getForm('List').find()
            self.parentApp.change_form('List')

    def on_cancel(self):
        self.parentApp.switchFormPrevious()