import api from './http';

const GUACAMOLE_BASE_PATH = '/guacamole/';

export const fetchGroups = () => api.get('/statistic/groups').then((r) => r.data);
export const fetchPc = (id) => api.get(`/statistic/${id}`).then((r) => r.data);
export const fetchPrograms = (pcId) => api.get(`/pc/${pcId}/programs`).then((r) => r.data);
export const wakePc = (pcId) => api.post(`/pc/${pcId}/wake`).then((r) => r.data);
export const autoConfigureWakeOnLan = (pcId, payload) =>
  api.post(`/pc/${pcId}/wol/auto-setup`, payload).then((r) => r.data);
export const fetchWakeOnLanAutoSetupJob = (pcId, jobId) =>
  api.get(`/pc/${pcId}/wol/auto-setup/${jobId}`).then((r) => r.data);
export const updatePcMetadata = (pcId, payload) => api.put(`/pc/${pcId}`, payload).then((r) => r.data);
export const fetchClientUpdateStatus = (pcId) =>
  api.get(`/pc/${pcId}/client-update`).then((r) => r.data);
export const triggerClientUpdate = (pcId) =>
  api.post(`/pc/${pcId}/client-update`).then((r) => r.data);
export const deletePc = (pcId) => api.delete(`/pc/${pcId}`).then((r) => r.data);
export const deleteGroup = (groupId) => api.delete(`/pc/groups/${groupId}`).then((r) => r.data);
export const fetchRemoteDesktopSettings = (pcId) =>
  api.get(`/pc/${pcId}/remote-desktop`).then((r) => r.data);
export const updateRemoteDesktopSettings = (pcId, payload) =>
  api.put(`/pc/${pcId}/remote-desktop`, payload).then((r) => r.data);
export const createRemoteDesktopSession = (pcId) =>
  api.post(`/pc/${pcId}/remote-desktop/session`).then((r) => r.data);
export const autoConfigureRemoteDesktop = (pcId, payload) =>
  api.post(`/pc/${pcId}/remote-desktop/auto-setup`, payload).then((r) => r.data);
export const fetchRemoteDesktopAutoSetupJob = (pcId, jobId) =>
  api.get(`/pc/${pcId}/remote-desktop/auto-setup/${jobId}`).then((r) => r.data);

const parseGuacamoleError = async (response) => {
  const text = await response.text();
  if (!text) {
    return `Guacamole request failed with HTTP ${response.status}`;
  }
  try {
    const json = JSON.parse(text);
    if (json.message) {
      return json.message;
    }
    if (json.error) {
      return json.error;
    }
  } catch (_e) {
    // plain text response
  }
  return text;
};

const requestGuacamoleToken = async (authData) => {
  const body = new URLSearchParams();
  body.set('data', authData);

  const response = await fetch(`${GUACAMOLE_BASE_PATH}api/tokens`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'
    },
    body: body.toString()
  });

  if (!response.ok) {
    throw new Error(await parseGuacamoleError(response));
  }

  return response.json();
};

const fetchGuacamoleConnections = async (authToken, dataSource) => {
  const url = `${GUACAMOLE_BASE_PATH}api/session/data/${encodeURIComponent(dataSource)}/connections?token=${encodeURIComponent(authToken)}`;
  const response = await fetch(url);

  if (!response.ok) {
    throw new Error(await parseGuacamoleError(response));
  }

  const data = await response.json();
  return Object.values(data || {});
};

const buildGuacamoleSessionUrl = (authToken) => {
  const query = new URLSearchParams({ token: authToken });
  return `${GUACAMOLE_BASE_PATH}#/?${query.toString()}`;
};

export const createGuacamoleLaunchUrl = async (authData) => {
  if (!authData) {
    throw new Error('Remote desktop launch payload is empty');
  }

  const tokenResponse = await requestGuacamoleToken(authData);
  const authToken = tokenResponse?.authToken;
  const dataSource = tokenResponse?.dataSource;

  if (!authToken || !dataSource) {
    throw new Error('Guacamole did not return authToken/dataSource');
  }

  const connections = await fetchGuacamoleConnections(authToken, dataSource);
  if (connections.length === 0) {
    throw new Error('Guacamole session has no available connections');
  }

  return buildGuacamoleSessionUrl(authToken);
};
