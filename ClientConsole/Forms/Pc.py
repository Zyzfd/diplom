import asyncio

import npyscreen

from Forms.InputBox import InputBox
from Forms.ResponseBox import ResponseBox


class Pc(npyscreen.FormBaseNewWithMenus):
    def create(self):
        y, x = self.useable_space()
        self.id = None
        self.Response = self.add(ResponseBox, name="Response", max_height= y//2, value="" )
        self.Input = self.add(InputBox, name="Command" ,footer="input", max_height= y//4 )
        self.buttonCmd = self.add(npyscreen.ButtonPress, name="start command", when_pressed_function=self.cmd)
        self.buttonClear = self.add(npyscreen.ButtonPress, name="clear", when_pressed_function=self.clear)
        self.menu = self.add_menu("Main menu", shortcut='m')
        self.menu.addItem("turn off", self.turn_off, 't')
        self.menu.addItem("update", self.update, 'u')
        self.menu.addItem("programs", self.programs, 'p')
        self.menu.addItem("exit", self.exit, '^c')

    def cmd(self):
        try:
            self.Response.values += [f"cmd: {self.Input.value}"]
            self.Response.values += [f"response: "]
            mid = self.parentApp.bl.runCommand(self.id,self.Input.value,self.parentApp.user.getId())
            self.Response.values += mid.splitlines()
            self.Response.display()
        except Exception as e:
            self.Response.display()
            npyscreen.notify_confirm(f"Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)

    def clear(self):
        self.Input.value = ""
        self.Response.values = []
        self.Response.display()
        self.Input.display()
    def exit(self):
        self.Input.value = ""
        self.Response.values = []
        self.Response.display()
        self.Input.display()
        self.parentApp.change_form('List')

    def turn_off(self):
        try:
            self.parentApp.bl.runTurnOff(self.id)
            self.exit()
        except Exception as e:
            npyscreen.notify_confirm(f"Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)


    def update(self):
        try:
            self.Response.values += ["cmd: update"]
            self.Response.values += [f"update start"]
            asyncio.run(self.upd())
            # mid = self.parentApp.bl.runUpdate(self.id)
            # self.Response.values += mid.splitlines()
            self.Response.display()
        except Exception as e:
            self.Response.display()
            npyscreen.notify_confirm(f"Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)

    async def upd(self):
        task = asyncio.create_task(self.parentApp.bl.runUpdate(self.id))

    def programs(self):
        try:
            self.Response.values += ["cmd: programms"]
            self.Response.values += [f"response:"]
            mid = self.parentApp.bl.getProgramsForMachine(self.id)
            self.Response.values += mid.splitlines()
            self.Response.display()
        except Exception as e:
            self.Response.display()
            npyscreen.notify_confirm(f"Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)

