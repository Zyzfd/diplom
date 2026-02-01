import { defineStore } from 'pinia';
import { login as loginApi, register as registerApi } from '@/api/auth';

const STORAGE_KEY = 'admin-console-user';

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null')
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.user?.id)
  },
  actions: {
    async login(credentials) {
      const user = await loginApi(credentials);
      this.user = user;
      localStorage.setItem(STORAGE_KEY, JSON.stringify(user));
      return user;
    },
    async register(payload) {
      const user = await registerApi(payload);
      this.user = user;
      localStorage.setItem(STORAGE_KEY, JSON.stringify(user));
      return user;
    },
    logout() {
      this.user = null;
      localStorage.removeItem(STORAGE_KEY);
    }
  }
});
