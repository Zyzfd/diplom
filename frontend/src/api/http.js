import axios from 'axios';
import { clearAuthSession, loadAuthSession } from '@/utils/authStorage';

const runtimeApiUrl =
  typeof window !== 'undefined' ? window.__APP_CONFIG__?.VITE_API_URL : undefined;

const runtimeApiUrl =
  typeof window !== 'undefined' ? window.__APP_CONFIG__?.VITE_API_URL : undefined;

const api = axios.create({
  baseURL: runtimeApiUrl || import.meta.env.VITE_API_URL || 'http://localhost:8080',
  headers: { 'Content-Type': 'application/json' }
});

api.interceptors.request.use((config) => {
  const session = loadAuthSession();
  if (session?.token) {
    config.headers = config.headers || {};
    config.headers.Authorization = `Bearer ${session.token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error?.response?.status === 401) {
      clearAuthSession();
      if (typeof window !== 'undefined') {
        const isAuthPage = ['/login', '/register'].includes(window.location.pathname);
        if (!isAuthPage) {
          const redirect = encodeURIComponent(
            `${window.location.pathname}${window.location.search}${window.location.hash}`
          );
          window.location.assign(`/login?redirect=${redirect}`);
        }
      }
    }
    const responseData = error?.response?.data;
    const message = typeof responseData === 'string'
      ? responseData
      : responseData?.message || error.message;
    const method = error?.config?.method?.toUpperCase?.() || 'REQUEST';
    const url = error?.config?.url || 'unknown-url';
    const status = error?.response?.status;
    console.error(`[api] ${method} ${url} failed`, { status, message, responseData });
    return Promise.reject(new Error(message));
  }
);

export default api;
