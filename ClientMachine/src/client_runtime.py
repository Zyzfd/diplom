import logging
import os

from AbstractConfigure import AbstractConfigure
from ArchPc import ArchPc
from CalculatePc import CalculatePc
from CommandShellAnalysis import CommandShellAnalysis
from DebianPc import DebianPc
from JsonConfigure import JsonConfigure
from MintPc import MintPc
from RestApiBackConnection import RestApi
from WinPc import WinPc


def resolve_config_path(config_path=None):
    resolved = config_path
    if resolved is None:
        default_config = f"{AbstractConfigure.address}conf.json"
        if os.path.isfile(default_config):
            resolved = default_config
    if resolved is None or not os.path.isfile(resolved):
        raise FileNotFoundError("Don't find configuration file")
    logging.info("Resolved client config path: %s", resolved)
    return resolved


def create_runtime(config_path=None):
    resolved_config_path = resolve_config_path(config_path)
    conf = JsonConfigure(resolved_config_path)
    pc = build_pc(conf)
    logging.info("Client runtime created: configPath=%s, pcClass=%s", resolved_config_path, pc.__class__.__name__)
    return conf, pc, resolved_config_path


def build_pc(conf):
    platform_name = CommandShellAnalysis().SetPlatform()
    logging.info("Detected client platform: %s", platform_name)
    if platform_name == "Windows":
        return WinPc(conf)
    if platform_name == "Mint":
        return MintPc(conf)
    if platform_name == "Debian":
        return DebianPc(conf)
    if platform_name == "Arch":
        return ArchPc(conf)
    if platform_name == "Calculate":
        return CalculatePc(conf)
    raise RuntimeError("Unknown OS")


def create_rest_api(config_path=None, auto_run=True):
    conf, pc, resolved_config_path = create_runtime(config_path)
    rest_api = RestApi(conf, pc, auto_run=auto_run)
    logging.info("REST API created: configPath=%s, autoRun=%s", resolved_config_path, auto_run)
    return rest_api, conf, resolved_config_path
