import axios from 'axios';

const USER_ID_KEY = 'lt_orders_user_id';
const USER_ROLE_KEY = 'lt_orders_user_role';

export const DEFAULT_USER_ID = import.meta.env.VITE_DEFAULT_USER_ID || 'school-b2b-1';
export const DEFAULT_USER_ROLE = import.meta.env.VITE_DEFAULT_USER_ROLE || 'B2B';

export function getUserSession() {
  const userId = localStorage.getItem(USER_ID_KEY);
  const userRole = localStorage.getItem(USER_ROLE_KEY);
  return {
    userId: userId !== null ? userId : DEFAULT_USER_ID,
    userRole: userRole || DEFAULT_USER_ROLE,
  };
}

export function setUserSession({ userId, userRole }) {
  localStorage.setItem(USER_ID_KEY, userId ?? '');
  localStorage.setItem(USER_ROLE_KEY, userRole || 'B2C');
}

const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
});

apiClient.interceptors.request.use((config) => {
  const { userId, userRole } = getUserSession();
  config.headers = config.headers || {};
  if (userId && userId.trim().length > 0) {
    config.headers['X-User-Id'] = userId.trim();
  } else {
    delete config.headers['X-User-Id'];
  }
  if (userRole) {
    config.headers['X-User-Role'] = userRole;
  }
  return config;
});

export function extractApiError(error) {
  if (error?.response?.data) {
    const data = error.response.data;
    const fieldErrors = data.fieldErrors || null;
    const fieldDetails = fieldErrors
      ? Object.entries(fieldErrors)
          .map(([field, msg]) => `${field}: ${msg}`)
          .join('; ')
      : '';
    const baseMessage = data.message || data.error || `Request failed (${error.response.status})`;
    return {
      status: error.response.status,
      message: fieldDetails ? `${baseMessage} (${fieldDetails})` : baseMessage,
      fieldErrors,
    };
  }
  return {
    status: error?.response?.status || 0,
    message: error?.message || 'Network error while communicating with orders-rfq-service',
    fieldErrors: null,
  };
}

export default apiClient;
