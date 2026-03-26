import logging
import os

from client_runtime import create_rest_api


def run_windows_service(config_path=None, service_name=None):
    if os.name != "nt":
        raise RuntimeError("Windows service mode is supported only on Windows")

    import servicemanager
    import win32event
    import win32service
    import win32serviceutil

    rest_api, conf, resolved_config_path = create_rest_api(
        config_path=config_path, auto_run=False
    )
    effective_service_name = (service_name or conf.ParseServiceName() or "ClientMachine").strip()
    logging.info(
        "Preparing Windows service: serviceName=%s, configPath=%s",
        effective_service_name,
        resolved_config_path,
    )

    class ClientMachineService(win32serviceutil.ServiceFramework):
        _svc_name_ = effective_service_name
        _svc_display_name_ = effective_service_name
        _svc_description_ = (
            "Remote Administration ClientMachine service"
        )

        def __init__(self, args):
            super().__init__(args)
            self.h_wait_stop = win32event.CreateEvent(None, 0, 0, None)

        def SvcStop(self):
            self.ReportServiceStatus(win32service.SERVICE_STOP_PENDING)
            try:
                logging.info("Windows service stop requested: serviceName=%s", effective_service_name)
                rest_api.stop()
            finally:
                win32event.SetEvent(self.h_wait_stop)

        def SvcDoRun(self):
            logging.info("Windows service starting: serviceName=%s", effective_service_name)
            servicemanager.LogInfoMsg(
                f"{effective_service_name} starting with config {resolved_config_path}"
            )
            rest_api.run()
            logging.info("Windows service stopped: serviceName=%s", effective_service_name)
            servicemanager.LogInfoMsg(f"{effective_service_name} stopped")

    servicemanager.Initialize()
    servicemanager.PrepareToHostSingle(ClientMachineService)
    servicemanager.StartServiceCtrlDispatcher()
