<script setup>
import { ref } from 'vue'
import axios from 'axios'
import router from '../router'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Password from 'primevue/password'

const visible = ref(true)
const formLogin = ref('')
const formEmail = ref('')
const formPassword = ref('')
const formPasswordConfirm = ref('')
const formError = ref()

function Register() {
  axios
    .post('/user/create', {
      login: formLogin.value,
      email: formEmail.value,
      password: formPassword.value,
      anotherPassword: formPasswordConfirm.value,
    })
    .then((response) => {
      console.log(response.data)
      localStorage.setItem('userId', response.data.id)
      visible.value = false
      router.push('/')
    })
    .catch((error) => {
      console.log(error.response.data)
      formError.value = error.response.data
    })
}
</script>

<template>
  <Dialog v-model:visible="visible" modal header="Регистрация" :style="{ width: '32rem' }">
    <div class="flex">
      <label for="login" class="font-semibold">Логин</label>
      <InputText
        id="login"
        :invalid="formError"
        class="flex-end"
        autocomplete="off"
        v-model="formLogin"
      />
    </div>
    <div class="flex">
      <label for="email" class="font-semibold">Email</label>
      <InputText
        id="email"
        :invalid="formError"
        class="flex-end"
        autocomplete="off"
        v-model="formEmail"
      />
    </div>
    <div class="flex">
      <label for="password" class="font-semibold">Пароль</label>
      <Password
        :feedback="false"
        :invalid="formError"
        id="password"
        class="flex-end"
        v-model="formPassword"
      />
    </div>
    <div class="flex">
      <label for="passwordConfirm" class="font-semibold">Подтверждение пароля</label>
      <Password
        :feedback="false"
        :invalid="formError"
        id="passwordConfirm"
        class="flex-end"
        v-model="formPasswordConfirm"
      />
    </div>
    <div class="flex items-center">
      <Button
        type="button"
        label="Зарегистироваться"
        :style="{ width: '70%' }"
        @click="Register()"
      ></Button>
    </div>
    <div class="flex items-center">
      <p>Уже есть аккаунт? <Button label="Войти" variant="text" as="router-link" to="/login" /></p>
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
