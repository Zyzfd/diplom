from FileExport.AbstractFileExport import AbstractFileExport
from fpdf import FPDF


class PdfExport(AbstractFileExport):

    def export(self, pcs, path, title):
        spacing = 2

        pdf = FPDF()
        pdf.set_font("Arial", size=12)
        pdf.add_page()

        widths = self.sizeCells(pcs)

        row_height = pdf.font_size * 1.5
        titles = title.split("\n")
        for x in titles:
            pdf.cell(txt=x)
            pdf.ln(row_height * spacing)

        for row in pcs:
            col = 0
            for item in row:
                pdf.cell(w=widths[col] * 2.7, h=row_height * spacing,
                         txt=item, border=1)
                col += 1
            pdf.ln(row_height * spacing)

        pdf.output(path)

    def sizeCells(self, pcs):
        widths = [0] * len(pcs[0])
        col = 0

        while col < len(pcs[0]):
            row = 0
            while row < len(pcs):
                if widths[col] < len(pcs[row][col]):
                    widths[col] = len(pcs[row][col])
                row += 1
            col += 1
        return widths