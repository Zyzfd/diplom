import api from './http';

export const fetchProgramDiffReport = (pcGroupId) =>
  api.get(`/program/report/group/${pcGroupId}`).then((r) => r.data);
