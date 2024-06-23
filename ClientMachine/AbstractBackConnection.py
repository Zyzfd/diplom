from AbstractPc import AbstractPc


class AbstractBackConnection:
    address_connection = ""

    machine_data = AbstractPc()

    def __init__(self, conf, pc):
        pass

    def health_check(self, request):
        pass

    def register(self):
        pass

    def execute(self, request):
        pass
