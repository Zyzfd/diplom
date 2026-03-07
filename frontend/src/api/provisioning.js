import api from './http';

export const fetchProvisioningCredentials = () =>
  api.get('/provisioning/credentials/').then((r) => r.data);

export const createProvisioningCredential = (payload) =>
  api.post('/provisioning/credentials/', payload).then((r) => r.data);

export const deleteProvisioningCredential = (id, deleteJobs = false) =>
  api
    .delete(`/provisioning/credentials/${id}`, {
      params: { deleteJobs }
    })
    .then((r) => r.data);

export const fetchProvisioningJobs = () =>
  api.get('/provisioning/jobs/').then((r) => r.data);

export const fetchProvisioningJobById = (id) =>
  api.get(`/provisioning/jobs/${id}`).then((r) => r.data);

export const startProvisioningJob = (payload) =>
  api.post('/provisioning/jobs/', payload).then((r) => r.data);

export const deleteProvisioningJob = (id, force = false) =>
  api
    .delete(`/provisioning/jobs/${id}`, {
      params: { force }
    })
    .then((r) => r.data);
