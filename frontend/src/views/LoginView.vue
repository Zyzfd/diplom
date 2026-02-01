<template>
  <AuthLayout>
    <h1>Вход</h1>
    <p class="tagline">Доступ к панели администрирования</p>
    <form class="auth-form" @submit.prevent="onSubmit">
      <div class="field">
        <label for="login">Логин</label>
        <input id="login" v-model="form.login" required autocomplete="username" />
      </div>
      <div class="field">
        <label for="password">Пароль</label>
        <input
          id="password"
          v-model="form.password"
          required
          type="password"
          autocomplete="current-password"
        />
      </div>
      <div class="auth-actions">
        <button class="btn" type="submit" :disabled="loading">Войти</button>
        <RouterLink to="/register" class="btn secondary">
          Регистрация
        </RouterLink>
      </div>
    </form>
    <p v-if="error" class="error">{{ error }}</p>
  </AuthLayout>
</template>

<script setup>
import { reactive, ref } from 'vue';
import { useRouter, useRoute, RouterLink } from 'vue-router';
import AuthLayout from '@/layouts/AuthLayout.vue';
import { useAuthStore } from '@/stores/auth';

const router = useRouter();
const route = useRoute();
const auth = useAuthStore();

const form = reactive({ login: '', password: '' });
const loading = ref(false);
const error = ref('');

const onSubmit = async () => {
  loading.value = true;
  error.value = '';
  try {
    await auth.login(form);
    const redirect = route.query.redirect || '/computers';
    router.push(redirect);
  } catch (e) {
    error.value = e.message || 'Не удалось войти';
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
