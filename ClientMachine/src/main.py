import argparse
import logging
import os
import sys

from WindowsService import run_windows_service
from client_runtime import create_rest_api
from client_version import CLIENT_VERSION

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
    parser.add_argument(
        "--service",
        action="store_true",
        help="Run ClientMachine as a Windows service",
    )
    parser.add_argument(
        "--service-name",
        dest="service_name",
        help="Explicit Windows service name override",
    )
    args = parser.parse_args()
    logging.info(
        "ClientMachine startup: serviceMode=%s, configPath=%s, serviceName=%s",
        args.service,
        args.config_path,
        args.service_name,
    )

    if args.service:
        if os.name != "nt":
            logging.error("Windows service mode is supported only on Windows")
            sys.exit(1)
        run_windows_service(args.config_path, args.service_name)
        sys.exit(0)

    try:
        create_rest_api(config_path=args.config_path, auto_run=True)
    except FileNotFoundError:
        logging.error("Configuration file not found")
        sys.exit(1)
    except RuntimeError as exc:
        logging.exception("ClientMachine startup failed: %s", exc)
        sys.exit(1)
