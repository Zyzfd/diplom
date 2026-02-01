import api from './http';

export const fetchUsers = () => api.get('/user/').then((r) => r.data);
