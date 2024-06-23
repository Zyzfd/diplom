import asyncio
import json
from aiohttp import ClientSession, web
from AbstractBackConnection import AbstractBackConnection
import logging

logging.basicConfig(level=logging.INFO, filename="log.log")


class RestApi(AbstractBackConnection):
    __users_path = {}

    def __init__(self, conf, pc):
        super().__init__(conf, pc)
        if "https" in conf.ParseIp():
            self.address_connection = conf.ParseIp()
        else:
            # добавь https вместо http после тестов!!!
            self.address_connection = f"http://{conf.ParseIp()}"

        mid = self.address_connection.split("/")
        if len(mid) > 3:
            mid[2] += f":{conf.ParsePort()}"
            self.address_connection = "/".join(mid)
        print(self.address_connection)
        self.machine_data = pc
        print("start LazyDev")
        asyncio.run(self.main())

    async def execute(self, request):
        try:
            cmd = request.rel_url.query['cmd']
            path = ""
            user = ""
            if 'user' in request.rel_url.query:
                user = request.rel_url.query['user']
                if self.__users_path.get(user) is None:
                    self.__users_path[user] = self.machine_data.getStartPath()
                    path = self.machine_data.getStartPath()
                else:
                    path = self.__users_path[user]
            logging.info(f"server_cmd: {cmd}")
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
            logging.info(f"pc_response: {result}")
            response = {'result': result}
            return web.json_response(text=json.dumps(response, ensure_ascii=False))
        except Exception as e:
            logging.error(f"catch error: {e}")

    async def health_check(self, request):
        try:
            logging.info(f"health_check")
            result = self.machine_data.getData()
            logging.info(f"machine_data: {result}")
            response = {'result': result}
            print(response)
            return web.json_response(text=json.dumps(response, ensure_ascii=False))
        except Exception as e:
            logging.error(f"catch error: {e}")

    async def register(self):
        try:
            # Сбор данных о пк
            data = self.machine_data.getData()
            # Создание сессии
            async with ClientSession() as session:
                # headers={'User-Agent': 'MyApp/1.0', 'Accept': 'application/json'}
                # передаем url или ip и данные о машине
                # + добавляем порт, но это потом
                async with await session.post(self.address_connection, data=json.dumps(data)) as response:
                    # тут был await
                    content = f"response: {await response.text()} status: {response.status}"
                    # логируем
                    logging.info(f"register: {content}")
                    print(data)
        except Exception as e:
            logging.error(f"catch error: {e}")

    async def start(self):
        app = web.Application()
        app.add_routes([web.get('/command', self.execute)])
        app.add_routes([web.get('/health', self.health_check)])
        runner = web.AppRunner(app)
        await runner.setup()
        site = web.TCPSite(runner, self.machine_data.getIp(), 8080)
        await site.start()

        while True:
            await asyncio.sleep(3600)

    async def main(self):
        task1 = asyncio.create_task(self.register())
        task2 = asyncio.create_task(self.start())

        await task1
        await task2
