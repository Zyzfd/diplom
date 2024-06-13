from Models.IUserData import IUserData


class UserData(IUserData):
    def __init__(self, id, login, email, password):
        self.id = id
        self.login = login
        self.email = email
        self.password = password

    def getId(self):
        return self.id

    def getLogin(self):
        return self.login

    def getEmail(self):
        return self.email

    def getPassword(self):
        return self.password
    def getData(self):
        return {"id":self.id,
        "login": self.login,
        "email": self.email,
        "password": self.password}