import apiClient from './apiClient';

export async function listCatalogSkus() {
  const { data } = await apiClient.get('/orders/catalog/skus');
  return data;
}

export async function checkoutOrder(payload) {
  const { data } = await apiClient.post('/orders/checkout', payload);
  return data;
}

export async function getMyOrders() {
  const { data } = await apiClient.get('/orders');
  return data;
}

export async function getAllOrdersAdmin() {
  const { data } = await apiClient.get('/orders/admin/all');
  return data;
}

export async function getOrderById(orderId) {
  const { data } = await apiClient.get(`/orders/${orderId}`);
  return data;
}

export async function cancelOrder(orderId) {
  const { data } = await apiClient.post(`/orders/${orderId}/cancel`);
  return data;
}

export async function confirmOrderPayment(orderId, payload) {
  const { data } = await apiClient.post(`/orders/${orderId}/payment-confirm`, payload);
  return data;
}

export async function getOrderTracking(orderId) {
  const { data } = await apiClient.get(`/orders/${orderId}/tracking`);
  return data;
}

export async function advanceOrderTracking(orderId, payload) {
  const { data } = await apiClient.post(`/orders/${orderId}/tracking`, payload);
  return data;
}
