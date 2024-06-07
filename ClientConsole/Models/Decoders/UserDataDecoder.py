from Models.Decoders.AbstractDecoder import AbstractDecoder
from Models.UserData import UserData


class UserDataDecoder(AbstractDecoder):
    def __init__(self):
        # set the custom object_hook method
        super().__init__(object_hook=self.object_hook)

    # class method containing the
    # custom parsing logic
    def object_hook(self, json_dict):
        new_data = UserData(
            int(json_dict.get('id')),
            json_dict.get('login'),
            json_dict.get('email'),
            json_dict.get('password'),
        )

        return new_data
