import json
import os

from aiohttp import ClientSession

from Connection.IBackConnect import IBackConnect
from Models.Decoders.Decoder import Decoder


class ApiBackConnection(IBackConnect):
    _instance = None

    def __new__(cls, *args, **kwargs):
        if not isinstance(cls._instance, cls):
            cls._instance = object.__new__(cls)
        return cls._instance

    def __init__(self, conf):
        conf = conf
        self.address = conf.ParseIp()

    async def getMachines(self):
        decoder = Decoder()
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/statistic/") as response:
                    content = decoder.decode(await response.text(), "pc")
                    return content
        except Exception as e:
            raise Exception(f"We have error: {e}")

    async def getMachine(self, id):
        decoder = Decoder()
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/statistic/{id}") as response:
                    content = decoder.decode(await response.text(), "pc")
                    return content
        except Exception as e:
            raise Exception(f"We have error: {e}")

    async def getProgramsForMachine(self, id):
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/command/",
                                             params={"command": "getApplications", "pcId": id},
                                             headers={"content-type": 'application/json'}) as response:
                    content = await response.json()
                    return content['result']
        except Exception as e:
            raise Exception(f"We have error: {e}")

    async def runUpdate(self, id):
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/command/",
                                             params={"command": "update", "pcId": id},
                                             headers={"content-type": 'application/json'}) as response:
                    content = await response.json()
                    return content['result']
        except Exception as e:
            raise Exception(f"We have error: {e}")

    async def runTurnOff(self, id):
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/command/",
                                             params={"command": "poweroff", "pcId": id},
                                             headers={"content-type": 'application/json'}) as response:
                    content = await response.json()
                    return content
        except Exception as e:
            raise Exception(f"We have error: {e}")

    async def runCommand(self, id, cmd, user=""):
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/command/custom",
                                             params={"command": cmd, "pcId": id, "userId": user},
                                             headers={"content-type": 'application/json'}) as response:
                    content = await response.json()
                    return content['result']
        except Exception as e:
            raise Exception(f"We have error: {e}")

    async def auth(self, login, password):
        try:
            decoder = Decoder()
            async with ClientSession() as session:
                async with await session.post(f"{self.address}/user/login",
                                             data=json.dumps({"login": login, "password": password},
                                                             ensure_ascii=False),
                                              headers={"content-type": 'application/json'}) as response:
                    content = decoder.decode(await response.text(), "user")
                    if isinstance(content, str):
                        raise Exception("User with that login not exist")
                    return content
        except Exception as e:
            raise Exception(f"Error auth")

    async def register(self, login, password, anotherPassword, email):
        try:
            decoder = Decoder()
            async with ClientSession() as session:
                async with await session.post(f"{self.address}/user/create",
                                              data=json.dumps({"email": email, "login": login, "password": password,
                                                               "anotherPassword": anotherPassword}),
                                              headers={"content-type": 'application/json'}) as response:
                    print(await response.text())
                    content = decoder.decode(await response.text(), "user")
                    if isinstance(content, str):
                        raise Exception("User with that login already exist")
                    return content
        except Exception as e:
            raise Exception(f"Error register {e}")

    async def update(self, login, password, anotherPassword, email):
        try:
            decoder = Decoder()
            async with ClientSession() as session:
                async with await session.put(f"{self.address}/user/update",
                                             data=json.dumps({"login": login, "password": password, "email": email,
                                                              "anotherPassword": anotherPassword}),
                                              headers={"content-type": 'application/json'}) as response:
                    content = decoder.decode(await response.text(), "user")
                    return content
        except Exception as e:
            raise Exception(f"Error update: {e}")

    async def getStaticsTimeLive(self, start, end):
        decoder = Decoder()
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/statistic/alive",
                                             params={"dateFrom": start, "dateTo": end}) as response:
                    content = decoder.decode(await response.text(), "stat")
                    return content
        except Exception as e:
            raise Exception(f"We have error: {e}")
