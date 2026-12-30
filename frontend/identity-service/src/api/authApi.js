const BASE_URL = import.meta.env.VITE_API_BASE_URL || '/auth';

/**
 * Normalizes backend error responses (from GlobalExceptionHandler or Spring Security)
 * into a human-readable Error with HTTP status attached.
 */
async function request(path, { method = 'GET', body, token } = {}) {
  const headers = {
    Accept: 'application/json',
  };

  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${BASE_URL}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  const contentType = response.headers.get('content-type') || '';
  const isJson = contentType.includes('application/json');
  const data = isJson ? await response.json().catch(() => null) : await response.text().catch(() => null);

  if (!response.ok) {
    const message =
      (data && typeof data === 'object' && (data.message || data.error)) ||
      (response.status === 401
        ? 'Invalid credentials or expired session'
        : response.status === 403
          ? 'Access denied: insufficient role permissions'
          : `Request failed with status ${response.status}`);
    const error = new Error(message);
    error.status = response.status;
    error.payload = data;
    throw error;
  }

  return { status: response.status, data };
}

export const authApi = {
  /** POST /register -> 201 { token } (assigns ROLE_B2C) */
  registerB2C(email, password) {
    return request('/register', { method: 'POST', body: { email, password } });
  },

  /** POST /register/b2b -> 201 { token } (assigns ROLE_B2B) */
  registerB2B(email, password) {
    return request('/register/b2b', { method: 'POST', body: { email, password } });
  },

  /** POST /login -> 200 { token } */
  login(email, password) {
    return request('/login', { method: 'POST', body: { email, password } });
  },

  /** POST /logout -> 200 { message } (blacklists current JWT) */
  logout(token) {
    return request('/logout', { method: 'POST', token });
  },

  /** GET /validate -> 200 OK or 401 Unauthorized */
  validateToken(token) {
    return request('/validate', { method: 'GET', token });
  },

  /** GET /me -> 200 { id, email, role } */
  getMe(token) {
    return request('/me', { method: 'GET', token });
  },

  /** GET /b2c/profile -> 200 { message, email } (B2C only) */
  getB2CProfile(token) {
    return request('/b2c/profile', { method: 'GET', token });
  },

  /** GET /b2b/dashboard -> 200 { message, email } (B2B only) */
  getB2BDashboard(token) {
    return request('/b2b/dashboard', { method: 'GET', token });
  },

  /** GET /admin/users -> 200 UserResponseDTO[] (ADMIN only) */
  getAdminUsers(token) {
    return request('/admin/users', { method: 'GET', token });
  },

  /** POST /admin/register-admin -> 201 { token } (ADMIN only) */
  registerAdmin(email, password, token) {
    return request('/admin/register-admin', {
      method: 'POST',
      body: { email, password },
      token,
    });
  },
};
