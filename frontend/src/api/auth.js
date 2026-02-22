import api from './http';

export const login = (credentials) =>
  api.post('/user/login', credentials).then((r) => r.data);

export const register = (payload) =>
  api.post('/user/create', payload).then((r) => r.data);

export const updateUser = (payload) =>
  api.put('/user/update', payload).then((r) => r.data);
