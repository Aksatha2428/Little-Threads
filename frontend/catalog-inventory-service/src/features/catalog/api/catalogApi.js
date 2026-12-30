const API_BASE = `${import.meta.env.VITE_API_BASE_URL || ''}/api/v1`;

async function request(
  path,
  { method = 'GET', body, bearerToken = '', userId = '', includeUserHeader = false } = {}
) {
  const headers = {};
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (bearerToken && bearerToken.trim()) {
    headers['Authorization'] = `Bearer ${bearerToken.trim()}`;
  }
  if (includeUserHeader) {
    headers['X-User-Id'] = userId && userId.trim() ? userId.trim() : '1';
  }

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (res.status === 204) {
    return null;
  }

  const text = await res.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

  if (!res.ok) {
    const message = data?.message || data?.error || `Request failed with HTTP ${res.status}`;
    throw new Error(message);
  }
  return data;
}

export const formatInr = (amount) => {
  const num = Number(amount ?? 0);
  return `₹${Number.isFinite(num) ? num.toFixed(2) : '0.00'}`;
};

// Categories (Public & Admin)
export const getCategories = (auth) => request('/categories', auth);
export const getCategoryById = (id, auth) => request(`/categories/${id}`, auth);
export const createCategory = (payload, auth) =>
  request('/admin/categories', { ...auth, method: 'POST', body: payload });
export const updateCategory = (id, payload, auth) =>
  request(`/admin/categories/${id}`, { ...auth, method: 'PUT', body: payload });
export const deleteCategory = (id, auth) =>
  request(`/admin/categories/${id}`, { ...auth, method: 'DELETE' });

// Products (Public & Admin)
export const getProducts = ({ categoryId, genderGroup, search } = {}, auth) => {
  const params = new URLSearchParams();
  if (categoryId) params.set('categoryId', categoryId);
  if (genderGroup) params.set('genderGroup', genderGroup);
  if (search && search.trim()) params.set('search', search.trim());
  const qs = params.toString();
  return request(`/products${qs ? `?${qs}` : ''}`, auth);
};
export const getProductById = (id, auth) => request(`/products/${id}`, auth);
export const createProduct = (payload, auth) =>
  request('/admin/products', { ...auth, method: 'POST', body: payload });
export const updateProduct = (id, payload, auth) =>
  request(`/admin/products/${id}`, { ...auth, method: 'PUT', body: payload });
export const deleteProduct = (id, auth) =>
  request(`/admin/products/${id}`, { ...auth, method: 'DELETE' });

// Variants (Public & Admin)
export const getVariantsByProduct = (productId, auth) =>
  request(`/products/${productId}/variants`, auth);
export const getVariantById = (variantId, auth) => request(`/variants/${variantId}`, auth);
export const createVariant = (productId, payload, auth) =>
  request(`/admin/products/${productId}/variants`, { ...auth, method: 'POST', body: payload });
export const updateVariant = (variantId, payload, auth) =>
  request(`/admin/variants/${variantId}`, { ...auth, method: 'PUT', body: payload });
export const deleteVariant = (variantId, auth) =>
  request(`/admin/variants/${variantId}`, { ...auth, method: 'DELETE' });

// Inventory & Low Stock (Admin)
export const getInventoryByVariant = (variantId, auth) =>
  request(`/admin/inventory/${variantId}`, auth);
export const updateInventory = (variantId, payload, auth) =>
  request(`/admin/inventory/${variantId}`, { ...auth, method: 'PUT', body: payload });
export const getLowStockInventory = (auth) => request('/admin/inventory/low-stock', auth);

// Shopping Cart (Customer — requires X-User-Id header)
export const getCart = (auth) => request('/cart', { ...auth, includeUserHeader: true });
export const addCartItem = (variantId, quantity, auth) =>
  request('/cart/items', {
    ...auth,
    method: 'POST',
    body: { variantId, quantity },
    includeUserHeader: true,
  });
export const updateCartItem = (itemId, variantId, quantity, auth) =>
  request(`/cart/items/${itemId}`, {
    ...auth,
    method: 'PUT',
    body: { variantId, quantity },
    includeUserHeader: true,
  });
export const removeCartItem = (itemId, auth) =>
  request(`/cart/items/${itemId}`, { ...auth, method: 'DELETE', includeUserHeader: true });
export const clearCart = (auth) =>
  request('/cart', { ...auth, method: 'DELETE', includeUserHeader: true });
