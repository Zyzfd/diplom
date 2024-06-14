import npyscreen

from Forms.Auth import Auth
from Forms.DateInput import DateInput
from Forms.DateInputForStatCount import DateInputForStatCount
from Forms.DateInputForStatLife import DateInputForStatLife
from Forms.EmailCheck import EmailCheck
from Forms.EnterInConsole import EnterForm
from Forms.FileChoose import FileChoose
from Forms.OsInput import OsInput
from Forms.Pc import Pc
from Forms.RecordListDisplay import RecordListDisplay
from Forms.Reg import Reg
from Forms.StatCount import StatCount
from Forms.StatLife import StatLife
from Forms.WordInput import WordInput


class MyApp(npyscreen.NPSAppManaged):

    def __init__(self, bl):
        super().__init__()
        self.bl = bl
        self.code = None
        self.user = None

    def onStart(self):
        self.addForm('MAIN', EnterForm, name='LazyDevEnter')
        self.addFormClass('Reg', Reg, name='Registration')
        self.addFormClass('Auth', Auth, name='Authorization')
        self.addFormClass('CodeCheck', EmailCheck, name='two-factor authentication')
        self.addForm('List', RecordListDisplay, name='List')
        self.addFormClass("DateInput", DateInput)
        self.addFormClass("OsInput", OsInput)
        self.addFormClass("WordInput", WordInput)
        self.addForm("Pc", Pc)
        self.addForm("StatLife", StatLife)
        self.addFormClass("DateInputForLife", DateInputForStatLife)
        self.addForm("StatCount", StatCount)
        self.addFormClass("DateInputForCount", DateInputForStatCount)
        self.addForm("FileChoose", FileChoose)

    def change_form(self, name):
        self.switchForm(name)
        self.resetHistory()