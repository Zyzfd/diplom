<script setup>
import { ref } from 'vue'
import router from '../router'
import axios from 'axios'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Password from 'primevue/password'

const visible = ref(true)
const formLogin = ref('')
const formPassword = ref('')
const formError = ref()

function Login() {
  axios
    .post('/user/login', {
      login: formLogin.value,
      password: formPassword.value,
    })
    .then((response) => {
      console.log(response.data.id)
      localStorage.setItem('userId', response.data.id)
      visible.value = false
      router.go(-1)
    })
    .catch((error) => {
      console.log(error.response.data)
      formError.value = error.response.data
    })
}
</script>

<template>
  <Dialog v-model:visible="visible" modal header="Войти" :style="{ width: '32rem' }">
    <div class="flex">
      <label for="login" class="font-semibold">Логин</label>
      <InputText id="login" :invalid="formError" class="flex-end" autocomplete="off" v-model="formLogin" />
    </div>
    <div class="flex">
      <label for="password" class="font-semibold">Пароль</label>
      <Password :feedback="false" :invalid="formError" id="password" class="flex-end" v-model="formPassword" />
    </div>
    <div class="flex items-center">
      <Button type="button" label="Войти" :style="{ width: '70%' }" @click="Login()"></Button>
    </div>
    <div class="flex items-center">
      <p>
        Нет аккаунта?
        <Button label="Зарегистрироваться" variant="text" as="router-link" to="/register" />
      </p>
    </div>
  </Dialog>
</template>

<style scoped>
.flex {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
}

.items-center {
  justify-content: center;
  margin-bottom: 30px;
}
</style>
