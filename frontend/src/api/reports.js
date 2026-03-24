import api from './http';

export const fetchProgramDiffReport = (pcGroupId) =>
  api.get(`/program/report/group/${pcGroupId}`).then((r) => r.data);

export const fetchPcUptimeReport = (pcGroupId, dateFrom, dateTo) =>
  api.get(`/pc/report/uptime/group/${pcGroupId}`, { params: { dateFrom, dateTo } }).then((r) => r.data);
