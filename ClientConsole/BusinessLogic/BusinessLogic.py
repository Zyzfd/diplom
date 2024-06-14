import asyncio
import random
import re
from datetime import datetime
from email.mime.text import MIMEText
from BusinessLogic.IBusinessLogic import IBusinessLogic
import smtplib

from Models.IUserData import IUserData


class BusinessLogic(IBusinessLogic):
    def __init__(self, api, conf):
        self.api = api
        self.conf = conf
        try:
            self.smtpObj = smtplib.SMTP('smtp.gmail.com', 587)
            self.smtpObj.starttls()
            self.smtpObj.login(self.conf.ParseEmail(), self.conf.ParseEmailPassword())
        except Exception as e:
            raise Exception(f"We have a problem with email server: {e}")

    def getMachines(self):
        try:
            pcs = asyncio.run(self.api.getMachines())
            result = sorted(pcs, key=lambda pc: pc.getId())
            return result
        except Exception as e:
            raise Exception(e)

    def getMachine(self, id):
        try:
            pc = asyncio.run(self.api.getMachine(id))
            return pc
        except Exception as e:
            raise Exception(e)

    def getProgramsForMachine(self, id):
        try:
            programs = asyncio.run(self.api.getProgramsForMachine(id))
            return programs
        except Exception as e:
            raise Exception(e)

    def runUpdate(self, id):
        try:
            response = asyncio.run(self.api.runUpdate(id))
            return response
        except Exception as e:
            raise Exception(e)

    def runTurnOff(self, id):
        try:
            response = asyncio.run(self.api.runTurnOff(id))
            return response
        except Exception as e:
            raise Exception(e)

    def runCommand(self, id, cmd, user=None):
        try:
            response = asyncio.run(self.api.runCommand(id, cmd, user))
            return response
        except Exception as e:
            raise Exception(e)

    def auth(self, login, password):
        try:
            user = asyncio.run(self.api.auth(login, password))
            code = f"{random.randint(0, 9)}{random.randint(0, 9)}{random.randint(0, 9)}{random.randint(0, 9)}"
            mess = MIMEText(f"code to enter in LazyDev console: {code}", 'html')
            mess['From'] = self.conf.ParseEmail()
            mess['To'] = user.getEmail()
            mess['Subject'] = "LazyDev"
            self.smtpObj.sendmail(self.conf.ParseEmail(), user.getEmail(), mess.as_string())
            return user, code
        except Exception as e:
            raise Exception(e)

    def register(self, login, password, email):
        try:
            new_user = None
            if len(login) == 0 or len(password) == 0:
                raise Exception("Invalide login or password")
            if re.search(r'^[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)+$', email):
                new_user = asyncio.run(self.api.register(login, password, email))
            else:
                raise Exception("Invalide email")
            if new_user is None:
                raise Exception("user with that login already exist")
            code = f"{random.randint(0, 9)}{random.randint(0, 9)}{random.randint(0, 9)}{random.randint(0, 9)}"
            mess = MIMEText(f"code to enter in LazyDev console: {code}", 'html')
            mess['From'] = self.conf.ParseEmail()
            mess['To'] = new_user.getEmail()
            mess['Subject'] = "LazyDev"
            self.smtpObj.sendmail(self.conf.ParseEmail(), new_user.getEmail(), mess.as_string())
            return new_user, code
        except Exception as e:
            raise Exception(e)

    def getStaticsTimeLive(self, start, end):
        try:
            date_start = datetime.strptime(start, "%Y-%m-%d")
            date_end = datetime.strptime(end, "%Y-%m-%d")
            return asyncio.run(self.api.getStaticsTimeLive(start, end))
        except ValueError as e:
            raise Exception("Error: Invalide format date. PS: date have format year-month-day")
        except Exception as e:
            raise Exception(e)

    def getStaticsCoutReg(self, start):
        try:
            pcs = asyncio.run(self.api.getMachines())
            date_start = datetime.strptime(start, "%Y-%m-%d")
            result = []
            for pc in pcs:
                if pc.getDateRegistration() == date_start:
                    result.append(pc)
            return result
        except ValueError as e:
            raise Exception("Error: Invalide format date. PS: date have format year-month-day")
        except Exception as e:
            raise Exception(e)

    def filter_by_date(self, start, end):
        try:
            pcs = asyncio.run(self.api.getMachines())
            date_start = datetime.strptime(start, "%Y-%m-%d")
            date_end = datetime.strptime(end, "%Y-%m-%d")
            result = []
            for pc in pcs:
                if date_start <= pc.getDateRegistration() <= date_end:
                    result.append(pc)
            return result
        except ValueError as e:
            raise Exception("Error: Invalide format date. PS: date have format year-month-day")
        except Exception as e:
            raise Exception(e)

    def filter_by_os(self, os):
        try:
            pcs = asyncio.run(self.api.getMachines())
            result = []
            for pc in pcs:
                if pc.getOs() in os:
                    result.append(pc)
            return result
        except Exception as e:
            raise Exception(e)

    def sort_by_name(self, sort=False):
        try:
            pcs = asyncio.run(self.api.getMachines())
            result = sorted(pcs, key=lambda pc: pc.getName().lower(), reverse=sort)
            return result
        except Exception as e:
            raise Exception(e)

    def sort_by_date(self, sort=False):
        try:
            pcs = asyncio.run(self.api.getMachines())
            result = sorted(pcs, key=lambda pc: pc.getDateRegistration(), reverse=sort)
            return result
        except Exception as e:
            raise Exception(e)

    def find(self, filter):
        try:
            pcs = asyncio.run(self.api.getMachines())
            result = []
            for pc in pcs:
                if filter.lower() in pc.getOs().lower() or filter.lower() in pc.getName().lower():
                    result.append(pc)
            return result
        except Exception as e:
            raise Exception(e)
