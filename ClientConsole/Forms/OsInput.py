import npyscreen


class OsInput(npyscreen.ActionPopup):
    def create(self):
        self.oses = self.add(npyscreen.TitleMultiSelect, name="Pick os -es", max_height =-2,
        values = self.parentApp.getForm('List').state_oses, scroll_exit=True)

    def on_ok(self):
        if len(self.oses.get_selected_objects()) == 0:
            npyscreen.notify_confirm(f"pick oses or exit", title="Warning", wrap=True, wide=False, editw=1)
        else:
            self.parentApp.getForm('List').oses = self.oses.get_selected_objects()
            self.parentApp.getForm('List').flt_os()
            self.parentApp.change_form('List')

    def on_cancel(self):
        self.parentApp.switchFormPrevious()
