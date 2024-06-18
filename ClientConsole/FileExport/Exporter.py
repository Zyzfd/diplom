from FileExport.AbstractFileExport import AbstractFileExport
from FileExport.PdfExport import PdfExport
from FileExport.TxtExport import TxtExport


class Exporter:
    def export(self, path, datas, title):
        try:
            exporter = AbstractFileExport()
            if path.endswith(".txt"):
                exporter = TxtExport()
            elif path.endswith(".pdf"):
                exporter = PdfExport()
            else:
                raise Exception("Unknown type file")
            exporter.export(datas, path, title)
        except Exception as e:
            raise Exception(f"Exporter error: {e}")