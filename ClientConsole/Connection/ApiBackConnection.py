import os

from aiohttp import ClientSession

from Connection.Configuration.AbstractConfigure import AbstractConfigure
from Connection.Configuration.JsonConfigure import JsonConfigure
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
        if "https" in conf.ParseIp():
            self.address = f"{conf.ParseIp()}:{conf.ParsePort()}"
        else:
            self.address = f"http://{conf.ParseIp()}:{conf.ParsePort()}"

    async def getMachines(self):
        decoder = Decoder()
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/machines") as response:
                    content = decoder.decode(await response.text(), "pc")
                    return content
        except Exception as e:
            raise Exception(f"We have error: {e}")
    async def getMachine(self, id):
        decoder = Decoder()
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/machine", params={"id": id}) as response:
                    content = decoder.decode(await response.text(), "pc")
                    return content
        except Exception as e:
            raise Exception(f"We have error: {e}")
    async def getProgramsForMachine(self, id):
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/programs", params={"id": id}) as response:
                    content = await response.json()
                    return content['result']
        except Exception as e:
            raise Exception(f"We have error: {e}")
    async def runUpdate(self, id):
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/update", params={"id": id}) as response:
                    content = await response.json()
                    return content['result']
        except Exception as e:
            raise Exception(f"We have error: {e}")
    async def runTurnOff(self, id):
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/turnOff", params={"id": id}) as response:
                    content = await response.json()
                    return content
        except Exception as e:
            raise Exception(f"We have error: {e}")
    async def runCommand(self, id, cmd, user=""):
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/command",
                                             params={"id": id, "cmd": cmd, "user": user}) as response:
                    content = await response.json()
                    return content['result']
        except Exception as e:
            raise Exception(f"We have error: {e}")
    async def auth(self, login, password):
        decoder = Decoder()
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/auth",
                                             params={"login": login, "password": password}) as response:
                    content = decoder.decode(await response.text(), "user")
                    return content
        except Exception as e:
            raise Exception(f"We have error: {e}")

    async def register(self, login, password, email):
        decoder = Decoder()
        try:
            async with ClientSession() as session:
                async with await session.post(f"{self.address}/reg",
                                             params={"login": login, "password": password, "email": email}) as response:
                    print(await response.text())
                    content = decoder.decode(await response.text(), "user")
                    return content
        except Exception as e:
            raise Exception(f"We have error: {e}")
    async def getStaticsTimeLive(self, start, end):
        decoder = Decoder()
        try:
            async with ClientSession() as session:
                async with await session.get(f"{self.address}/staticsLive",
                                             params={"start": start, "end": end}) as response:
                    content = decoder.decode(await response.text(), "pc")
                    return content
        except Exception as e:
            raise Exception(f"We have error: {e}")