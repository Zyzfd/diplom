<script>
import 'axios';
import axios from "axios";
export default {
    data(){
        return{
            URL: "https://api.remote-administration.zyzf.space",
            URL2: "https://mail.remote-administration.zyzf.space",
            form:{
                login: '',
                password: '',
                codeEnter: ''
            },
            codeGenerate: '',
        }
    },
    methods: {
        toRegistration(){
            this.$router.push("/registration");
        },
        async sendCode(emailForSend) {
            this.codeGenerate = Math.floor(1000 + Math.random() * 9000).toString();
            try {
                const response = await axios.post(this.URL2 + '/send-code', { code: this.codeGenerate, email: emailForSend });
                alert('Код отправлен на почту: ' + emailForSend);
            } catch (error) {
                alert('Ошибка при отправке кода: ' + error.message);
            }
        },
        async getCode(event){
            event.preventDefault();
            try {
                const response = await axios.post(this.URL + '/user/login', {
                    login: this.form.login,
                    password: this.form.password
                });
                localStorage.setItem("email", response.data.email);
                localStorage.setItem("userLogin", response.data.login);
                localStorage.setItem("userId", response.data.id);
                localStorage.setItem("notify", response.data.notify);
                this.sendCode(response.data.email);
                console.log('1 этап аутентификации прошел успешно', response);
            } catch (error) {
                if (error.response.data.includes("is not found")) {
                    alert('Неверный логин или пароль');
                } else {
                    console.error('Ошибка при входе', error);
                }
            }
        },
        login(){
            if(this.codeGenerate == this.form.codeEnter){
                localStorage.setItem("code", this.codeEnter);
                this.$router.push("/index");
                console.log('Был успешно произведен вход в систему');
            }
            else{
                alert('Неверный код');
                console.log('Был введен неправильный код ' + this.codeEnter);
            }
        },
        sendEmail(event) {
            event.preventDefault();
            Email.send({
                Host: "smtp.elasticemail.com",
                Port: "2525",
                Username: "labwork7turner@gmail.com",
                Password: "A92A590466FC6DDE9D29918DF62356A9B433",
                To: 'labwork7turner@gmail.com',
                From: "labwork7turner@gmail.com",
                Subject: "Sending Email using javascript",
                Body: "Well that wasn`t easy!!",
            })
                .then(message => alert(message));
        }
    }
}
</script>

<template>
    <div class="container mt-4">
        <div>
        <h1 class="text-danger mx-1 my-2">Вход</h1>
        </div>
	   <form>
            <div class="mx-1 my-2">
                <h1 class="my-1">Логин</h1>
                <input type="text" size="20" v-model="form.login">
            </div>
            <div class="mx-1 my-2">
                <h1 class="my-1">Пароль</h1>
                <input type="password" size="20" v-model="form.password">
            </div>
            <div class="mx-1 my-2">
                <div class="d-flex justify-content-between my-1">
                    <h1>Код</h1>
                    <button class="btn btn-success mx-1" @click="getCode($event)">Получить код</button>
                </div>
                <input type="password" size="20" v-model="form.codeEnter">
            </div>
            <div class="d-flex justify-content-between mx-1 my-3">
                <button class="btn btn-secondary mx-1" @click="toRegistration()">Регистрация</button>
                <button class="btn btn-success mx-1" :disabled="codeGenerate.length == 0" @click="login()">Войти</button>
            </div>
      </form>
    </div>
</template>

<style scoped>
    input{
        font-size: 32px;
        padding: 0 10px;
    }
    .container {
            display: flex;
            flex-direction: column;
            justify-content: center;
            align-items: center;
    }
</style>