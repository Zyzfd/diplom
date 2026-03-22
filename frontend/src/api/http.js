import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080',
  headers: { 'Content-Type': 'application/json' }
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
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
