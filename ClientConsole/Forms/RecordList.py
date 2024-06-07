import npyscreen

class RecordList(npyscreen.MultiLineAction):


    def display_value(self, vl):
        return "Name: %s - OC: %s - date: %s - Status: %s" % (vl.getName(), vl.getOs(), vl.getDateRegistration(), vl.getStatus())

    def actionHighlighted(self, act_on_this, keypress):
        self.parent.parentApp.getForm('Pc').value = act_on_this.getId()
        self.parent.parentApp.switchForm('Pc')