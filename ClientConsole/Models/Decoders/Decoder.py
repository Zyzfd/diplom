import json

from Models.Decoders.IDecoder import IDecoder
from Models.Decoders.PcDataDecoder import PcDataDecoder
from Models.Decoders.StaticsDecoder import StaticsDecoder
from Models.Decoders.UserDataDecoder import UserDataDecoder


class Decoder(IDecoder):
    def decode(self, body, decode_type):
        if decode_type == "user":
            return json.loads(body, cls=UserDataDecoder)
        elif decode_type == "pc":
            return json.loads(body, cls=PcDataDecoder)
        elif decode_type == "stat":
            return json.loads(body, cls=StaticsDecoder)
        else:
            return None
