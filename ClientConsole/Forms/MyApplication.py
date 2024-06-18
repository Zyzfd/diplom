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
from Forms.Profile import Profile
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
        self.addFormClass('Prof', Profile, name='Profile')
        self.addForm('CodeCheck', EmailCheck, name='two-factor authentication')
        self.addForm('List', RecordListDisplay, name='List pcs')
        self.addFormClass("DateInput", DateInput, name='Input Date')
        self.addFormClass("OsInput", OsInput, name='Input Os-es')
        self.addFormClass("WordInput", WordInput, name='Input word')
        self.addForm("Pc", Pc, name='Machine')
        self.addForm("StatLife", StatLife, name='Statistic of life machines')
        self.addFormClass("DateInputForLife", DateInputForStatLife)
        self.addForm("StatCount", StatCount, name='Statistic of count register machines')
        self.addFormClass("DateInputForCount", DateInputForStatCount)
        self.addForm("FileChoose", FileChoose, name='Choose a file for statistic')

    def change_form(self, name):
        self.switchForm(name)
        self.resetHistory()