import asyncio
import base64
import certifi
import json
import logging
import os
import ssl
from pathlib import Path

from aiohttp import ClientSession, TCPConnector, web

from AbstractBackConnection import AbstractBackConnection


def _build_additional_log_path():
    if os.name == "nt":
        return Path(os.environ.get("ProgramData", r"C:\ProgramData")) / "ClientMachine" / "clientmachine.log"
    preferred = Path("/var/log/remote-administration/clientmachine.log")
    try:
        preferred.parent.mkdir(parents=True, exist_ok=True)
        with preferred.open("a", encoding="utf-8"):
            pass
        return preferred
    except OSError:
        fallback = Path("/tmp/remote-administration-client.log")
        fallback.parent.mkdir(parents=True, exist_ok=True)
        return fallback


def _configure_logging():
    root_logger = logging.getLogger()
    if getattr(root_logger, "_clientmachine_logging_configured", False):
        return
    formatter = logging.Formatter("%(asctime)s - %(levelname)s - %(message)s")
    log_paths = [Path("log.log"), _build_additional_log_path()]
    root_logger.handlers.clear()
    root_logger.setLevel(logging.INFO)
    seen_paths = set()
    for path in log_paths:
        normalized_path = str(path)
        if normalized_path in seen_paths:
            continue
        seen_paths.add(normalized_path)
        try:
            path.parent.mkdir(parents=True, exist_ok=True)
            handler = logging.FileHandler(path, encoding="utf-8")
            handler.setFormatter(formatter)
            root_logger.addHandler(handler)
        except OSError:
            continue
    if not root_logger.handlers:
        stream_handler = logging.StreamHandler()
        stream_handler.setFormatter(formatter)
        root_logger.addHandler(stream_handler)
    root_logger._clientmachine_logging_configured = True


def _create_ssl_context():
    return ssl.create_default_context(cafile=certifi.where())


_configure_logging()


class RestApi(AbstractBackConnection):
    __users_path = {}

    def __init__(self, conf, pc, auto_run=True):
        super().__init__()
        self.conf = conf
        self.address_connection = conf.ParseIp()
        self.machine_data = pc
        self._shutdown_event = None
        self._loop = None
        logging.info(
            "ClientMachine REST API initialized: serverAddress=%s, autoRun=%s",
            self.address_connection,
            auto_run,
        )
        if auto_run:
            self.run()

    def run(self):
        asyncio.run(self.main())

    def stop(self):
        if self._loop is None or self._shutdown_event is None:
            return
        self._loop.call_soon_threadsafe(self._shutdown_event.set)

    async def _read_command_request(self, request):
        cmd = None
        user = None
        if request.method == "POST":
            try:
                payload = await request.json()
            except Exception:
                payload = {}
            cmd = payload.get("cmd")
            user = payload.get("user")
        else:
            cmd = request.rel_url.query.get("cmd")
            user = request.rel_url.query.get("user")
        if not cmd:
            raise web.HTTPBadRequest(text="Missing cmd")
        return cmd, user

    async def execute(self, request):
        cmd, user = await self._read_command_request(request)
        logging.info(
            "Command request received: method=%s, cmdLength=%s, user=%s",
            request.method,
            len(cmd) if cmd else 0,
            user,
        )
        try:
            internal_result = self._handle_internal_command(cmd)
            if internal_result is not None:
                response = {"result": internal_result}
                logging.info("Internal client command completed: cmdLength=%s", len(cmd))
                return web.json_response(response)
        except Exception as e:
            logging.exception("Internal client command failed: cmdLength=%s", len(cmd))
            return web.json_response({"error": str(e)}, status=500)
        path = ""
        if user is not None:
            if self.__users_path.get(user) is None:
                self.__users_path[user] = self.machine_data.getStartPath()
                path = self.machine_data.getStartPath()
            else:
                path = self.__users_path[user]
        logging.info("Executing shell command: user=%s, context=%s", user, path or None)
        if len(path) != 0:
            if self.machine_data.getGoingCommand() in cmd:
                result = self.machine_data.run_command(cmd, path, True)
                self.__users_path[user] = result.splitlines()[-1].split()[0]
                mid = result.splitlines()
                mid.pop(-1)
                result = "".join(mid)
            else:
                result = self.machine_data.run_command(cmd, path)
        else:
            result = self.machine_data.run_command(cmd)
        logging.info("Shell command completed: user=%s, responseLength=%s", user, len(result))
        response = {"result": result}
        return web.json_response(response)

    def _handle_internal_command(self, cmd):
        winget_payload = self._extract_json_payload(cmd, "__software_install_winget__ ")
        if winget_payload is not None:
            return self.machine_data.install_winget_package(
                winget_payload.get("packageId"),
                winget_payload.get("version"),
                winget_payload.get("source"),
                winget_payload.get("overrideArgs"),
            )

        archive_payload = self._extract_json_payload(
            cmd, "__software_install_windows_archive__ "
        )
        if archive_payload is not None:
            return self.machine_data.install_windows_archive_msi(
                archive_payload.get("archiveUrl"),
                archive_payload.get("msiPath"),
                archive_payload.get("mstPaths"),
                archive_payload.get("properties"),
                archive_payload.get("additionalArgs"),
            )

        linux_payload = self._extract_json_payload(
            cmd, "__software_install_linux_packages__ "
        )
        if linux_payload is not None:
            return self.machine_data.install_linux_packages(
                linux_payload.get("manager"), linux_payload.get("packages")
            )

        return None

    def _extract_json_payload(self, cmd, prefix):
        if not cmd.startswith(prefix):
            return None
        encoded_payload = cmd[len(prefix) :].strip()
        if not encoded_payload:
            raise ValueError("Internal command payload is empty")
        padded = encoded_payload + "=" * (-len(encoded_payload) % 4)
        decoded = base64.urlsafe_b64decode(padded.encode("ascii")).decode("utf-8")
        return json.loads(decoded)

    async def health_check(self, request):
        result = self.machine_data.getData()
        logging.info(
            "Health check requested: name=%s, ip=%s, os=%s, group=%s",
            result.get("name"),
            result.get("ip"),
            result.get("os"),
            result.get("pcGroup"),
        )
        return web.json_response(result)

    async def register(self):

        # Сбор данных о пк
        try:
            data = self.machine_data.getData()
            logging.info(
                "Registering client on server: address=%s, name=%s, ip=%s, os=%s, group=%s",
                self.address_connection,
                data.get("name"),
                data.get("ip"),
                data.get("os"),
                data.get("pcGroup"),
            )
            ssl_context = _create_ssl_context()
            logging.info("Using certifi CA bundle for registration: cafile=%s", certifi.where())
            # Создание сессии
            async with ClientSession(connector=TCPConnector(ssl=ssl_context)) as session:
                # headers={'User-Agent': 'MyApp/1.0', 'Accept': 'application/json'}
                # передаем url или ip и данные о машине
                # + добавляем порт, но это потом
                async with await session.post(
                    self.address_connection + "/registration/",
                    data=json.dumps(data),
                    headers={"content-type": "application/json"},
                ) as response:
                    # тут был await
                    content = (
                        f"response: {await response.text()} status: {response.status}"
                    )
                    # логируем
                    logging.info(f"register: {content}")
        except Exception as e:
            logging.exception("Error registration on server")

    async def start(self):
        app = web.Application()
        app.add_routes([web.get("/command", self.execute)])
        app.add_routes([web.post("/command", self.execute)])
        app.add_routes([web.get("/health", self.health_check)])
        runner = web.AppRunner(app)
        await runner.setup()
        try:
            site = web.TCPSite(runner, None, int(self.conf.ParsePort()))
            logging.info("Starting HTTP server: port=%s", self.conf.ParsePort())
            await site.start()
            await self._shutdown_event.wait()
        finally:
            logging.info("Stopping HTTP server")
            await runner.cleanup()

    async def main(self):
        self._loop = asyncio.get_running_loop()
        self._shutdown_event = asyncio.Event()
        logging.info("ClientMachine main loop started")
        task1 = asyncio.create_task(self.register())
        task2 = asyncio.create_task(self.start())

        await task1
        try:
            await task2
        finally:
            logging.info("ClientMachine main loop stopped")
            self._loop = None
            self._shutdown_event = None
