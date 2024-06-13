export default class Computer {
    constructor(data) {
        this.id = data?.id;
        this.status = data?.status;
        this.name = data?.name;
        this.ip = data?.ip;
        this.mac = data?.mac;
        this.os = data?.os;
        this.date = data?.date;
    }
}