<script setup>
import { ref, onMounted } from 'vue'
import router from '../router'
import axios from 'axios'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Password from 'primevue/password'

const user = ref()
const userId = ref(localStorage.getItem('userId'))

const visible = ref(true)
const login = ref(user.login)
const email = ref(user.email)
const password = ref()
const newPassword = ref()

onMounted(() => {
  if (localStorage.getItem('userId') == null) {
    router.push('/login')
  }
  axios.get('/user/' + userId.value).then((response) => {
    user.value = response.data
    login.value = response.data.login
    email.value = response.data.email
    console.log(response.data)
  })
})

function Update() {
  axios
    .put('/user/update', {
      login: this.login,
      email: this.email,
      anotherPassword: this.newPassword,
      password: this.password,
    })
    .then((response) => {
      console.log(response.data)
      visible.value = false
      router.go(-1)
    })
}
</script>

<template>
  <Dialog
    v-model:visible="visible"
    modal
    header="Изменить данные пользователя"
    :style="{ width: '32rem' }"
  >
    <div class="flex">
      <label for="login" class="font-semibold">Логин</label>
      <InputText id="login" :invalid="!login" class="flex-end" autocomplete="off" v-model="login" />
    </div>
    <div class="flex">
      <label for="email" class="font-semibold">Email</label>
      <InputText id="email" :invalid="!email" class="flex-end" autocomplete="off" v-model="email" />
    </div>
    <div class="flex">
      <label for="password" class="font-semibold">Текущий пароль</label>
      <Password
        :feedback="false"
        :invalid="!password"
        id="password"
        class="flex-end"
        v-model="password"
      />
    </div>
    <div class="flex">
      <label for="newPassword" class="font-semibold">Новый пароль</label>
      <Password
        :feedback="false"
        :invalid="!newPassword"
        id="newPassword"
        class="flex-end"
        v-model="newPassword"
      />
    </div>
    <div class="flex items-center">
      <Button
        type="button"
        label="Зарегистироваться"
        :style="{ width: '70%' }"
        @click="Update()"
      ></Button>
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
