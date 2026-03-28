import api from './http';

export const fetchSoftwarePackages = () =>
  api.get('/software-packages').then((r) => r.data);

export const fetchSoftwarePackage = (packageId) =>
  api.get(`/software-packages/${packageId}`).then((r) => r.data);

export const createWindowsArchivePackage = (name, archive) => {
  const formData = new FormData();
  formData.append('name', name);
  formData.append('archive', archive);
  return api.post('/software-packages/windows/archive', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  }).then((r) => r.data);
};

export const configureWindowsArchivePackage = (packageId, payload) =>
  api.put(`/software-packages/${packageId}/windows/archive-config`, payload).then((r) => r.data);

export const createWingetPackage = (payload) =>
  api.post('/software-packages/windows/winget', payload).then((r) => r.data);

export const createLinuxRepositoryPackage = (payload) =>
  api.post('/software-packages/linux/repository', payload).then((r) => r.data);

export const fetchSoftwareInstallJobs = ({ page = 0, size = 10 } = {}) =>
  api.get('/software-install/jobs', { params: { page, size } }).then((r) => r.data);

export const fetchSoftwareInstallJob = (jobId) =>
  api.get(`/software-install/jobs/${jobId}`).then((r) => r.data);

export const startSoftwareInstallJob = (payload) =>
  api.post('/software-install/jobs', payload).then((r) => r.data);

export const deleteSoftwareInstallJob = (jobId, force = false) =>
  api
    .delete(`/software-install/jobs/${jobId}`, {
      params: { force }
    })
    .then((r) => r.data);
