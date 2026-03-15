# -*- coding: utf-8 -*-
from AbstractConfigure import AbstractConfigure
from CommandShellAnalysis import CommandShellAnalysis
from DebianPc import DebianPc
from MintPc import MintPc
from CalculatePc import CalculatePc
from RestApiBackConnection import RestApi
from JsonConfigure import JsonConfigure
from WinPc import WinPc
from client_version import CLIENT_VERSION
import argparse
import os
import sys

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--version",
        action="version",
        version=CLIENT_VERSION,
    )
    parser.add_argument(
        "--config",
        dest="config_path",
        help="Path to conf.json",
    )
    args = parser.parse_args()

    conf = AbstractConfigure()
    checkOS = CommandShellAnalysis()

    config_path = args.config_path
    if config_path is None:
        default_config = f"{AbstractConfigure.address}conf.json"
        if os.path.isfile(default_config):
            config_path = default_config
    if config_path is None or not os.path.isfile(config_path):
        print("Don't find configuration file")
        sys.exit(1)

    conf = JsonConfigure(config_path)
    pc = None
    if checkOS.SetPlatform() == "Windows":
        pc = WinPc(conf)
    elif checkOS.SetPlatform() == "Mint":
        pc = MintPc(conf)
    elif checkOS.SetPlatform() == "Debian":
        pc = DebianPc(conf)
    elif checkOS.SetPlatform() == "Arch":
        pc = DebianPc(conf)
    elif checkOS.SetPlatform() == "Calculate":
        pc = CalculatePc(conf)
    if pc is None:
        print("Unknown OS")
        sys.exit(1)
    rest = RestApi(conf, pc)
