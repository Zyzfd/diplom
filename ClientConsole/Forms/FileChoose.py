import npyscreen


class FileChoose(npyscreen.ActionPopup):

    def create(self):
        self.pcs = []
        self.fileName = self.add(npyscreen.TitleFilenameCombo, name="Filename:")
        self.fileFormat = self.add(npyscreen.TitleSelectOne, max_height=3, value=[1, ], name="Pick format",
                                   values=[".pdf", ".txt"],  scroll_exit=True)

    def on_ok(self):
        try:
            if self.fileFormat.get_selected_objects()[0] == '.txt':
                if not self.fileName.value.endswith(self.fileFormat.get_selected_objects()[0]):
                    npyscreen.notify_confirm(f"Invalid file format", title="Warning", wrap=True, wide=False, editw=1)
                else:
                    pass
            print(self.fileFormat.get_selected_objects()[0])
        except Exception as e:
            npyscreen.notify_confirm(f"Ooops, try again: {e}", title="Warning", wrap=True, wide=False, editw=1)
            self.parentApp.switchFormPrevious()

    def on_cancel(self):
        pcs = []
        self.fileName.value = ""
        self.parentApp.switchFormPrevious()
