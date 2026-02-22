<template>
  <AuthLayout>
    <h1>Регистрация</h1>
    <p class="tagline">Создайте учетную запись администратора</p>
    <form class="auth-form" @submit.prevent="onSubmit">
      <div class="field">
        <label for="login">Логин</label>
        <input id="login" v-model="form.login" required autocomplete="username" />
      </div>
      <div class="field">
        <label for="email">Email</label>
        <input id="email" v-model="form.email" required type="email" autocomplete="email" />
      </div>
      <div class="field">
        <label for="password">Пароль</label>
        <input id="password" v-model="form.password" required type="password" autocomplete="new-password" />
      </div>
      <div class="field">
        <label for="confirm">Повторите пароль</label>
        <input id="confirm" v-model="form.anotherPassword" required type="password" autocomplete="new-password" />
      </div>
      <div class="auth-actions">
        <button class="btn" type="submit" :disabled="loading">Зарегистрироваться</button>
        <RouterLink to="/login" class="btn secondary">У меня есть аккаунт</RouterLink>
      </div>
    </form>
    <p v-if="error" class="error">{{ error }}</p>
  </AuthLayout>
</template>

<script setup>
import { reactive, ref } from 'vue';
import { useRouter, RouterLink } from 'vue-router';
import AuthLayout from '@/layouts/AuthLayout.vue';
import { useAuthStore } from '@/stores/auth';

const router = useRouter();
const auth = useAuthStore();

const form = reactive({
  login: '',
  password: '',
  anotherPassword: '',
  email: ''
});
const loading = ref(false);
const error = ref('');

const onSubmit = async () => {
  if (form.password !== form.anotherPassword) {
    error.value = 'Пароли не совпадают';
    return;
  }
  loading.value = true;
  error.value = '';
  try {
    await auth.register(form);
    router.push('/computers');
  } catch (e) {
    error.value = e.message || 'Не удалось зарегистрироваться';
  } finally {
    loading.value = false;
  }
};
</script>

<style scoped>
.auth-form {
  display: grid;
  gap: 14px;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
}
.auth-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.auth-actions .btn {
  flex: 1 1 180px;
  text-align: center;
}
.error { color: var(--danger); margin-top: 12px; }
</style>
