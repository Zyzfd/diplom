<template>
  <div class="grid-2">
    <div class="card">
      <div class="card-head">
        <div>
          <div class="overline">Список</div>
          <h2>Все пользователи</h2>
        </div>
        <button class="btn secondary" @click="load">Обновить</button>
      </div>
      <table class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>Логин</th>
            <th>Email</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="user in users" :key="user.id">
            <td>{{ user.id }}</td>
            <td>{{ user.login }}</td>
            <td>{{ user.email }}</td>
          </tr>
          <tr v-if="!users.length">
            <td colspan="3" style="color: var(--muted);">Нет пользователей</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="card">
      <div class="card-head">
        <div>
          <div class="overline">Создание</div>
          <h2>Новый пользователь</h2>
        </div>
      </div>
      <form class="grid-2" @submit.prevent="create">
        <div class="field" style="grid-column: span 2;">
          <label>Логин</label>
          <input v-model="form.login" required />
        </div>
        <div class="field">
          <label>Email</label>
          <input v-model="form.email" required type="email" />
        </div>
        <div class="field">
          <label>Пароль</label>
          <input v-model="form.password" required type="password" />
        </div>
        <div class="field" style="grid-column: span 2;">
          <label>Повторите пароль</label>
          <input v-model="form.anotherPassword" required type="password" />
        </div>
        <button class="btn" type="submit" :disabled="loading">Создать</button>
      </form>
      <p v-if="formError" class="error">{{ formError }}</p>
      <p v-if="success" class="success">{{ success }}</p>
    </div>
  </div>
  <p v-if="error" class="error">{{ error }}</p>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { fetchUsers } from '@/api/users';
import { register as registerApi } from '@/api/auth';

const users = ref([]);
const error = ref('');
const formError = ref('');
const success = ref('');
const loading = ref(false);
const form = reactive({ login: '', password: '', anotherPassword: '', email: '' });

const load = async () => {
  error.value = '';
  try {
    users.value = await fetchUsers();
  } catch (e) {
    error.value = e.message || 'Не удалось загрузить пользователей';
  }
};

onMounted(load);

const create = async () => {
  formError.value = '';
  success.value = '';
  if (form.password !== form.anotherPassword) {
    formError.value = 'Пароли не совпадают';
    return;
  }
  loading.value = true;
  try {
    await registerApi(form);
    success.value = 'Пользователь создан';
    await load();
    form.login = form.email = form.password = form.anotherPassword = '';
  } catch (e) {
    formError.value = e.message || 'Не удалось создать пользователя';
  } finally {
    loading.value = false;
  }
};
</script>

<style scoped>
.error { color: var(--danger); }
.success { color: var(--success); }
</style>
