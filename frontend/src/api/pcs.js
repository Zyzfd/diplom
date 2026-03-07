import api from './http';

export const fetchGroups = () => api.get('/statistic/groups').then((r) => r.data);
export const fetchPc = (id) => api.get(`/statistic/${id}`).then((r) => r.data);
export const fetchPrograms = (pcId) => api.get(`/pc/${pcId}/programs`).then((r) => r.data);
export const wakePc = (pcId) => api.post(`/pc/${pcId}/wake`).then((r) => r.data);
export const deletePc = (pcId) => api.delete(`/pc/${pcId}`).then((r) => r.data);
