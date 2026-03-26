import api from './http';

export const fetchProgramDiffReport = (pcGroupId) =>
  api.get(`/program/report/group/${pcGroupId}`).then((r) => r.data);

export const fetchPcUptimeReport = (pcGroupId, dateFrom, dateTo) =>
  api.get(`/pc/report/uptime/group/${pcGroupId}`, { params: { dateFrom, dateTo } }).then((r) => r.data);

const extractFilename = (contentDisposition, fallback) => {
  if (!contentDisposition) return fallback;
  const utf8Match = contentDisposition.match(/filename\*=UTF-8''([^;]+)/i);
  if (utf8Match?.[1]) {
    return decodeURIComponent(utf8Match[1]);
  }
  const plainMatch = contentDisposition.match(/filename="?([^";]+)"?/i);
  return plainMatch?.[1] || fallback;
};

const downloadBlobResponse = async (requestPromise, fallbackFilename) => {
  const response = await requestPromise;
  const filename = extractFilename(response.headers['content-disposition'], fallbackFilename);
  const blob = response.data instanceof Blob ? response.data : new Blob([response.data]);
  const url = window.URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.URL.revokeObjectURL(url);
};

export const downloadProgramDiffReportXlsx = (pcGroupId, search, statusFilter) =>
  downloadBlobResponse(
    api.get(`/program/report/group/${pcGroupId}/xlsx`, {
      params: { search, statusFilter },
      responseType: 'blob'
    }),
    `program-report-group-${pcGroupId}.xlsx`
  );

export const downloadPcUptimeReportXlsx = (pcGroupId, dateFrom, dateTo) =>
  downloadBlobResponse(
    api.get(`/pc/report/uptime/group/${pcGroupId}/xlsx`, {
      params: { dateFrom, dateTo },
      responseType: 'blob'
    }),
    `pc-uptime-report-group-${pcGroupId}.xlsx`
  );
