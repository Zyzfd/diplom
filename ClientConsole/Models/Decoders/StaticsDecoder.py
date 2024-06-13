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
            json_dict.get('id'),
            json_dict.get('name'),
            json_dict.get('ip'),
            json_dict.get('mac_address'),
            json_dict.get('os'),
            json_dict.get('date_registration'),
            json_dict.get('status'),
        )
        new_live = json_dict.get('live')
        return new_pc