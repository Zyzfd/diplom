<script>
import 'axios';
import axios from "axios";
import useVuelidate from '@vuelidate/core'
import {  required, email, minLength, maxLength, helpers, or } from '@vuelidate/validators'

const empty = helpers.withMessage(
    'Это поле обязательное',
    required
)

const minLengthPassword = helpers.withMessage(
    'Пароль должен быть не менее 6 символов',
    or(minLength(6), maxLength(0))
)

const validEmail = helpers.withMessage(
    'Введите корректный email адрес',
    or(email, maxLength(0))
)

const uppercase = helpers.withMessage(
    'Пароль должен содержать хотя бы одну заглавную букву',
    or(value => /[A-Z]/.test(value), maxLength(0))
)

const specialChar = helpers.withMessage(
    'Пароль должен содержать хотя бы один специальный символ',
    or(value => /[\x21-\x2F\x3A-\x40\x5B-\x60\x7B-\x7E]/.test(value), maxLength(0))
)

  export default {
    setup () {
        return { v$: useVuelidate() }
    },
    data(){
        return{
            URL: "https://api.remote-administration.zyzf.space",
            login: localStorage.getItem("userLogin"),
            form:{
                email: '',
                password: '',
                anotherPassword: '',
                checked: localStorage.getItem("notify")
            }
        }
    },
    validations () {
        return {
        form:{
            password: { empty },
            anotherPassword: { minLengthPassword, uppercase, specialChar },
            email: { validEmail }
        }
        }
    },
    beforeCreate() {
        if (localStorage.getItem("code") == null) {
            this.$router.push("/login");
        }
    },
    methods: {
        logout(){
            this.$router.push("/login");
            localStorage.clear();
        },
        async updateUser(event){
            event.preventDefault();
            console.log(this.form.checked);
            try {
                const response = await axios.put(this.URL + '/user/update', {
                    email: this.form.email,
                    login: this.login,
                    password: this.form.password,
                    anotherPassword: this.form.anotherPassword,
                    notify: this.form.checked
                });
                localStorage.setItem("notify", response.data.notify);
                console.log('Обновление пользователя прошло успешно', response);
                alert('Данные пользователя успешно обновлены');
            } catch (error) {
                if (error.response.data.includes("is not found")) {
                    alert('Неверный пароль');
                } else {
                    console.error('Ошибка при обнолении', error);
                }
            }
        }
    }
  }
</script>

<template>
    <div class="container mt-4">
        <h1 class="text-danger mx-1 my-2">Управление аккаунтом</h1>
	   <form>
            <div class="mx-1 my-2">
                <h1>Пользователь {{ this.login }}</h1>
            </div>
            <div class="d-flex flex-row mx-1 my-2">
                <h2>Завершить сессию:&nbsp;</h2>
                <button class="btn btn-danger mx-1" @click="logout()">Выйти</button>
            </div>
            <div class="mx-1 my-2">
                <h2>Изменить почту:</h2>
                <input type="text" size="20" v-model="v$.form.email.$model">
                    <!-- error message -->
                <div class="input-errors" v-for="(error, index) of v$.form.email.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div>
            </div>
            <div class="mx-1 my-2">
                <h2>Изменить пароль:</h2>
                <input type="password" size="20" v-model="v$.form.anotherPassword.$model">
                    <!-- error message -->
                <div class="input-errors" v-for="(error, index) of v$.form.anotherPassword.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div>
            </div>
            <div class="d-flex flex-row mx-1 my-2">
                <h2>Получать уведомления:&nbsp;</h2>
                <input type="checkbox" id="large-checkbox" v-model="form.checked" class="large-checkbox mt-2">
            </div>
            <div class="mx-1 my-2">
                <h2>Чтобы применить изменения</h2>
                <h2>нужно ввести действующий</h2>
                <h2>пароль:</h2>
                <input type="password" size="20" v-model="v$.form.password.$model">
                    <!-- error message -->
                <div class="input-errors" v-for="(error, index) of v$.form.password.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div>
            </div>
            <div class="mx-1 my-3">
                <button :disabled="v$.form.$invalid" class="btn btn-success mx-1" @click="updateUser($event)">Применить изменения</button>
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
    
    .large-checkbox {
        width: 25px;
        height: 25px;
    }
</style>