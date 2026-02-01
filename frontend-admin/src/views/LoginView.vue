<template>
  <AuthLayout>
    <h1>Вход</h1>
    <p class="tagline">Доступ к панели администрирования</p>
    <form class="grid-2" @submit.prevent="onSubmit">
      <div class="field" style="grid-column: span 2;">
        <label for="login">Логин</label>
        <input id="login" v-model="form.login" required autocomplete="username" />
      </div>
      <div class="field" style="grid-column: span 2;">
        <label for="password">Пароль</label>
        <input
          id="password"
          v-model="form.password"
          required
          type="password"
          autocomplete="current-password"
        />
      </div>
      <button class="btn" type="submit" :disabled="loading">Войти</button>
      <RouterLink to="/register" class="btn secondary" style="text-align:center;">
        Регистрация
      </RouterLink>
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
.error { color: var(--danger); margin-top: 12px; }
</style>
