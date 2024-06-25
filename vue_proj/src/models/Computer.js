export default class Computer {
    constructor(data) {
        this.id = data?.id;
        this.alive = data?.alive;
        this.name = data?.name;
        this.ip = data?.ip;
        this.mac = data?.mac;
        this.os = data?.os;
        this.registrationDate = data?.registrationDate;
        this.isUpdate = data?.isUpdate;
    }
}