# async def register(self):
#
#     #—бор данных о пк
#     data = self.machine_data.getData()
#     # —оздание сессии
#     async with ClientSession() as session:
#          while (True):
#              #headers={'User-Agent': 'MyApp/1.0', 'Accept': 'application/json'}
#              #передаем url или ip и данные о машине
#              # + добавл€ем порт, но это потом
#             async with await session.post(self.adress_connection, data=data) as response:
#                 # тут был await
#                 content = response.status
#                 #логируем
#                 logging.info(f"health-check: {content}")
#                 print(data)
#                 await asyncio.sleep(self.timeouts)


 # async def main(self):
    #     task1 = asyncio.create_task(self.register())
    #     task2 = asyncio.create_task(self.listen())
    #
    #     await task1
    #     await task2