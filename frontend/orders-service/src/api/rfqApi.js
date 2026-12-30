import apiClient from './apiClient';

export async function uploadRfqDesign(file) {
  const formData = new FormData();
  formData.append('file', file);
  const { data } = await apiClient.post('/rfq/designs/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return data;
}

export function resolveDesignUrl(fileUrl) {
  if (!fileUrl) return '';
  if (fileUrl.startsWith('http://') || fileUrl.startsWith('https://')) {
    return fileUrl;
  }
  return fileUrl.startsWith('/') ? fileUrl : `/${fileUrl}`;
}

export async function createRfq(payload) {
  const { data } = await apiClient.post('/rfq', payload);
  return data;
}

export async function getMyRfqs() {
  const { data } = await apiClient.get('/rfq');
  return data;
}

export async function getAllRfqsAdmin() {
  const { data } = await apiClient.get('/rfq/admin/all');
  return data;
}

export async function getRfqById(rfqId) {
  const { data } = await apiClient.get(`/rfq/${rfqId}`);
  return data;
}

export async function submitRfqQuote(rfqId, payload) {
  const { data } = await apiClient.post(`/rfq/${rfqId}/quote`, payload);
  return data;
}

export async function acceptRfqQuote(rfqId, payload) {
  const { data } = await apiClient.post(`/rfq/${rfqId}/accept`, payload || {});
  return data;
}

export async function rejectRfqQuote(rfqId, payload) {
  const { data } = await apiClient.post(`/rfq/${rfqId}/reject`, payload || {});
  return data;
}
