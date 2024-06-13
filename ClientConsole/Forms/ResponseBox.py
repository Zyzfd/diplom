import npyscreen

from Forms.ResponseList import ResponseList


class ResponseBox(npyscreen.BoxTitle):
    _contained_widget = ResponseList