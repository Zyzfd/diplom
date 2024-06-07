import npyscreen


class Pc(npyscreen.ActionForm):
    def create(self):
        self.value = None
        self.wgLastName = self.add(npyscreen.TitleText, name="Last Name:", )
        self.wgOtherNames = self.add(npyscreen.TitleText, name="Other Names:")
        self.wgEmail = self.add(npyscreen.TitleText, name="Email:")

    def beforeEditing(self):
        if self.value:
            pass
            # self.name = "Record id : %s" % record[0]
            # self.record_id          = record[0]
            # self.wgLastName.value   = record[1]
            # self.wgOtherNames.value = record[2]
            # self.wgEmail.value      = record[3]
        else:
            pass
            # self.name = "New Record"
            # self.record_id          = ''
            # self.wgLastName.value   = ''
            # self.wgOtherNames.value = ''
            # self.wgEmail.value      = ''

    def on_ok(self):
        if self.record_id:  # We are editing an existing record
            pass
        else:  # We are adding a new record.
            pass
        self.parentApp.switchFormPrevious()

    def on_cancel(self):
        self.parentApp.switchFormPrevious()