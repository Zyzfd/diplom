export default class User {
    constructor(data) {
        this.id = data?.id;
        this.login = data?.login;
        this.password = data?.password;
        this.email = data?.email;
        this.notify = data?.notify;
    }
}