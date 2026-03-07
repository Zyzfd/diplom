import api from './http';

export const fetchProvisioningCredentials = () =>
  api.get('/provisioning/credentials/').then((r) => r.data);

export const createProvisioningCredential = (payload) =>
  api.post('/provisioning/credentials/', payload).then((r) => r.data);

export const setProvisioningCredentialEnabled = (id, enabled) =>
  api
    .patch(`/provisioning/credentials/${id}/enabled`, null, { params: { enabled } })
    .then((r) => r.data);

export const fetchProvisioningJobs = () =>
  api.get('/provisioning/jobs/').then((r) => r.data);

export const fetchProvisioningJobById = (id) =>
  api.get(`/provisioning/jobs/${id}`).then((r) => r.data);

export const startProvisioningJob = (payload) =>
  api.post('/provisioning/jobs/', payload).then((r) => r.data);
