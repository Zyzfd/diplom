<script>
import 'axios';
import axios from "axios";
  export default {
    data(){
        return{
            URL: "https://api.remote-administration.zyzf.space",
            login: localStorage.getItem("userLogin"),
            form:{
                email: '',
                password: '',
                anotherPassword: ''
            }
        }
    },
    beforeCreate() {
        if (localStorage.getItem("userLogin") == null) {
            this.$router.push("/login");
        }
    },
    methods: {
        logout(){
            localStorage.removeItem("userLogin");
        },
        async updateUser(event){
            event.preventDefault();
            try {
                const response = await axios.put(this.URL + '/user/update', {
                    email: this.form.email,
                    login: this.login,
                    password: this.form.password,
                    anotherPassword: this.form.anotherPassword,
                });
                console.log('Обновление пользователя прошло успешно', response);
            } catch (error) {
                console.error('Ошибка при обнолении', error);
            }
        }
    }
  }
</script>

<template>
    <div class="container mt-4">
        <div>
        <h1 class="text-danger mx-1 my-2">Управление аккаунтом</h1>
        </div>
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
                <input type="text" size="20" v-model="form.email">
                    <!-- error message -->
                <!-- <div class="input-errors" v-for="(error, index) of v$.form.email.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div> -->
            </div>
            <div class="mx-1 my-2">
                <h2>Изменить пароль:</h2>
                <input type="password" size="20" v-model="form.anotherPassword">
                    <!-- error message -->
                <!-- <div class="input-errors" v-for="(error, index) of v$.form.password.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div> -->
            </div>
            <div class="mx-1 my-2">
                <h2>Чтобы применить изменения</h2>
                <h2>нужно ввести действующий</h2>
                <h2>пароль:</h2>
                <input type="password" size="20" v-model="form.password">
                    <!-- error message -->
                <!-- <div class="input-errors" v-if="!passwordsMatch">
                    <div class="error-msg text-danger">Пароли не совпадают</div>
                </div> -->
            </div>
            <div class="mx-1 my-3">
                <button class="btn btn-success mx-1" @click="updateUser($event)">Применить изменения</button>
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