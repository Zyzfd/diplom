import api from './http';

export const fetchGroups = () => api.get('/statistic/groups').then((r) => r.data);
export const fetchPc = (id) => api.get(`/statistic/${id}`).then((r) => r.data);
export const fetchPrograms = (pcId) => api.get(`/pc/${pcId}/programs`).then((r) => r.data);
export const wakePc = (pcId) => api.post(`/pc/${pcId}/wake`).then((r) => r.data);
export const deletePc = (pcId) => api.delete(`/pc/${pcId}`).then((r) => r.data);
export const fetchRemoteDesktopSettings = (pcId) =>
  api.get(`/pc/${pcId}/remote-desktop`).then((r) => r.data);
export const updateRemoteDesktopSettings = (pcId, payload) =>
  api.put(`/pc/${pcId}/remote-desktop`, payload).then((r) => r.data);
export const createRemoteDesktopSession = (pcId) =>
  api.post(`/pc/${pcId}/remote-desktop/session`).then((r) => r.data);
