import asyncio
import json
import os

from BusinessLogic.BusinessLogic import BusinessLogic
from Connection.ApiBackConnection import ApiBackConnection
from Connection.Configuration.AbstractConfigure import AbstractConfigure
from Connection.Configuration.JsonConfigure import JsonConfigure
from Forms.MyApplication import MyApp
from Models.Decoders.Decoder import Decoder
from Models.Decoders.PcDataDecoder import PcDataDecoder

if __name__ == '__main__':
    conf = None
    if os.path.isfile(f"{AbstractConfigure.address}.json"):
        conf = JsonConfigure()
    if conf is None:
        print("Don't find configuration file")
        exit()
    api = ApiBackConnection(conf)
    bl = BusinessLogic(api, conf)
    app = MyApp(bl).run()
