from Models.Decoders.AbstractDecoder import AbstractDecoder
from Models.PcData import PcData
from datetime import datetime
class StaticsDecoder(AbstractDecoder):
    def __init__(self):
        # set the custom object_hook method
        super().__init__(object_hook=self.object_hook)

    # class method containing the
    # custom parsing logic
    def object_hook(self, json_dict):

        new_pc = PcData(
            int(json_dict.get('id')),
            json_dict.get('name'),
            json_dict.get('ip'),
            json_dict.get('mac'),
            json_dict.get('os'),
            datetime.strptime(json_dict.get('registrationDate'), "%d-%m-%Y"),
            json_dict.get('isUpdate'),
            json_dict.get('alive'),
        )
        new_live = json_dict.get('aliveTime')
        return new_pc,new_live