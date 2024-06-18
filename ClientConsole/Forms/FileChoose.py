from datetime import datetime

import npyscreen


class FileChoose(npyscreen.ActionPopup):

    def create(self):
        self.fileName = self.add(npyscreen.TitleFilenameCombo, name="Filename:")
        self.statistic = ""
        self.fileFormat = self.add(npyscreen.TitleSelectOne, max_height=3, value=[1, ], name="Pick format",
                                   values=[".pdf", ".txt"],  scroll_exit=True)

    def on_ok(self):
        try:
            if self.fileName.value.endswith(self.fileFormat.get_selected_objects()[0]):
                if self.statistic == "life":
                    self.parentApp.bl.exportFileLife(
                        datetime.strftime(self.parentApp.getForm('StatLife').dateStart, "%d-%m-%Y"),
                        datetime.strftime(self.parentApp.getForm('StatLife').dateEnd, "%d-%m-%Y"),
                        self.parentApp.getForm('StatLife').pcs,
                        self.fileName.value)
                elif self.statistic == "count":
                    self.parentApp.bl.exportFileCount(
                        datetime.strftime(self.parentApp.getForm('StatCount').dateStart, "%d-%m-%Y"),
                        self.parentApp.getForm('StatCount').pcs,
                        self.fileName.value)
                npyscreen.notify_confirm("Succeful export", title="Warning", wrap=True, wide=False, editw=1)
            else:
                npyscreen.notify_confirm(f"Invalid file format", title="Warning", wrap=True, wide=False, editw=1)
        except Exception as e:
            npyscreen.notify_confirm(f"Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)

    def on_cancel(self):
        self.fileName.value = ""
        self.fileFormat.value = [1, ]
        self.parentApp.switchFormPrevious()
