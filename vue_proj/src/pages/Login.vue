<script>
import 'axios';
import axios from "axios";
import User from "../models/User";
export default {
    data(){
        return{
            URL: "https://api.remote-administration.zyzf.space",
            form:{
                login: '',
                password: ''
            },
            user: new User()
        }
    },
    methods: {
        toRegistration(){
            this.$router.push("/registration");
        },
        login(event){
            event.preventDefault();
            axios.get(this.URL + "/user/login", {
                params: {
                    login: this.form.login,
                    password: this.form.password,
                }
            })
                    .then(response => {
                        this.user = response.data;
                    })
                    .catch(error => {
                        console.log(error);
                    });
                console.log(this.user);
                console.log(this.form.login);
                console.log(this.form.password);
        },
        sendEmail() {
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
                <h1>Логин</h1>
                <input type="text" size="20" v-model="form.login">
            </div>
            <div class="mx-1 my-2">
                <h1>Пароль</h1>
                <input type="text" size="20" v-model="form.password">
            </div>
            <div class="d-flex justify-content-between mx-1 my-3">
                <button class="btn btn-secondary mx-1" @click="toRegistration()">Регистрация</button>
                <button class="btn btn-success mx-1" @click="login($event)">Войти</button>
            </div>
      </form>
    </div>
</template>

<style scoped>
    input[type="text"] {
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