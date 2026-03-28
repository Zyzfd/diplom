import { defineStore } from 'pinia';
import { login as loginApi, register as registerApi } from '@/api/auth';
import {
  clearAuthSession,
  isSessionValid,
  loadAuthSession,
  saveAuthSession
} from '@/utils/authStorage';

export const useAuthStore = defineStore('auth', {
  state: () => ({
    session: loadAuthSession()
  }),
  getters: {
    isAuthenticated: (state) => isSessionValid(state.session),
    user: (state) => (isSessionValid(state.session) ? state.session.user : null),
    token: (state) => (isSessionValid(state.session) ? state.session.token : null)
  },
  actions: {
    async login(credentials) {
      const session = await loginApi(credentials);
      this.session = session;
      saveAuthSession(session);
      return session;
    },
    async register(payload) {
      await registerApi(payload);
      return this.login({ login: payload.login, password: payload.password });
    },
    logout() {
      this.session = null;
      clearAuthSession();
    }
  }
});
