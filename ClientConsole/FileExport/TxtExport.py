from FileExport.AbstractFileExport import AbstractFileExport


class TxtExport(AbstractFileExport):

    def export(self, pcs, path, title):
        my_file = open(path,"w")
        my_file.write(title)
        my_file.write("\n")
        widths = self.sizeTab(pcs)
        for pc in pcs:
            col = 0
            for data in pc:
                size = int(widths[col]/8) - int(len(data)/8)
                tab = "\t" * size
                my_file.write(f"{data}\t{tab}")
                col += 1
            my_file.write("\n")
        my_file.close()

    def sizeTab(self, pcs):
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