# -*- coding: utf-8 -*-
from AbstractConfigure import AbstractConfigure
from CommandShellAnalysis import CommandShellAnalysis
from DebianPc import DebianPc
from MintPc import MintPc
from RestApiBackConnection import RestApi
from JsonConfigure import JsonConfigure
from WinPc import WinPc
import os

if __name__ == "__main__":
    conf = AbstractConfigure()
    checkOS = CommandShellAnalysis()

    if os.path.isfile(f"{AbstractConfigure.address}conf.json"):
        conf = JsonConfigure()
    if conf is None:
        print("Don't find configuration file")
        exit()

    conf = JsonConfigure()
    pc = None
    if checkOS.SetPlatform() == "Windows":
        pc = WinPc(conf)
    elif checkOS.SetPlatform() == "Mint":
        pc = MintPc(conf)
    elif checkOS.SetPlatform() == "Debian":
        pc = DebianPc(conf)
    elif checkOS.SetPlatform() == "Arch":
        pc = DebianPc(conf)
    if pc is None:
        print("Unknown OS")
        exit()
    rest = RestApi(conf, pc)
