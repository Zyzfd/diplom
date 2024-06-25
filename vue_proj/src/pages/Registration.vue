<script>
import 'axios';
import axios from "axios";
import useVuelidate from '@vuelidate/core'
import { required, email, minLength, helpers } from '@vuelidate/validators'

const empty = helpers.withMessage(
    'Это поле обязательное',
    required
)

const minLengthLogin = helpers.withMessage(
    'Логин должен быть не менее 3 символов',
    minLength(3)
)

const minLengthPassword = helpers.withMessage(
    'Пароль должен быть не менее 6 символов',
    minLength(6)
)

const validEmail = helpers.withMessage(
    'Введите корректный email адрес',
    email
)

const uppercase = helpers.withMessage(
    'Пароль должен содержать хотя бы одну заглавную букву',
    value => /[A-Z]/.test(value)
)

const specialChar = helpers.withMessage(
    'Пароль должен содержать хотя бы один специальный символ',
    value => /[\x21-\x2F\x3A-\x40\x5B-\x60\x7B-\x7E]/.test(value)
)

export default {
    setup () {
        return { v$: useVuelidate() }
    },
    data(){
        return{
            URL: "https://api.remote-administration.zyzf.space",
            form:{
                login: '',
                password: '',
                passwordconf: '',
                email: ''
            }
        }
    },
    validations () {
        return {
        form:{
            login: { empty, minLengthLogin },
            password: { empty, minLengthPassword, uppercase, specialChar },
            passwordconf: { empty },
            email: { empty, validEmail }
        }
        }
    },
    computed: {
        passwordsMatch() {
            return this.form.password === this.form.passwordconf;
        }
    },
    methods: {
        toLogin(){
            this.$router.push("/login");
        },
        async register(event){
            event.preventDefault();
            try {
                    const response = await axios.post(this.URL + '/user/create', {
                        login: this.form.login,
                        password: this.form.password,
                        email: this.form.email,
                        anotherPassword: this.form.passwordconf,
                        notify: false
                    });
                    console.log('Регистрация прошла успешно', response);
                    this.toLogin();
                } catch (error) {
                    if (error.response.data === "User '" + this.form.login + "' already exists") {
                        alert('Пользователь с таким логином уже существует в системе.');
                    } else {
                        console.error('Ошибка при регистрации', error);
                    }
                }
        }
    }
}
</script>

<template>
    <div class="container mt-4">
        <div>
        <h1 class="text-danger mx-1 my-2">Регистрация</h1>
        </div>
	   <form>
            <div class="mx-1 my-2">
                <h1>Логин</h1>
                <input type="text" size="20" v-model="v$.form.login.$model">
                    <!-- error message -->
                <div class="input-errors" v-for="(error, index) of v$.form.login.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div>
            </div>
            <div class="mx-1 my-2">
                <h1>Почта</h1>
                <input type="text" size="20" v-model="v$.form.email.$model">
                    <!-- error message -->
                <div class="input-errors" v-for="(error, index) of v$.form.email.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div>
            </div>
            <div class="mx-1 my-2">
                <h1>Пароль</h1>
                <input type="password" size="20" v-model="v$.form.password.$model">
                    <!-- error message -->
                <div class="input-errors" v-for="(error, index) of v$.form.password.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div>
            </div>
            <div class="mx-1 my-2">
                <h1>Повторите пароль</h1>
                <input type="password" size="20" v-model="v$.form.passwordconf.$model">
                    <!-- error message -->
                <div class="input-errors" v-if="!passwordsMatch">
                    <div class="error-msg text-danger">Пароли не совпадают</div>
                </div>
            </div>
            <div class="d-flex justify-content-between mx-1 my-3">
                <button class="btn btn-secondary mx-1" @click="toLogin()">Войти</button>
                <button :disabled="v$.form.$invalid || !passwordsMatch" class="btn btn-success mx-1" @click="register($event)">Зарегистрироваться</button>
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