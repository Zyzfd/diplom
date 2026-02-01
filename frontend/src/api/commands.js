import api from './http';

export const runCommand = (command, pcId) =>
  api
    .get('/command/', { params: { command, pcId } })
    .then((r) => r.data);

export const runCustomCommand = (command, pcId, userId) =>
  api
    .get('/command/custom', { params: { command, pcId, userId } })
    .then((r) => r.data);

export const runBatchCommand = (command, pcIds) =>
  api.post('/command/batch', { command, pcIds }).then((r) => r.data);

export const runBatchCustomCommand = (command, pcIds, userId) =>
  api
    .post('/command/batch/custom', { command, pcIds, userId })
    .then((r) => r.data);
