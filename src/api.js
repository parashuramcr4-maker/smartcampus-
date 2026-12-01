const API_BASE_URL = import.meta.env.VITE_API_BASE_URL === undefined
  ? 'http://localhost:8080'
  : import.meta.env.VITE_API_BASE_URL.trim().replace(/\/+$/, '');
const STORAGE_PREFIX = 'smart-campus-v1:';
const API_TOKEN_KEY = 'smart-campus-access-token';
export const apiConfigured = Boolean(API_BASE_URL);

export function readCollection(key, fallback) {
  try {
    const stored = localStorage.getItem(`${STORAGE_PREFIX}${key}`);
    if (!stored) return fallback;
    const parsed = JSON.parse(stored);
    if (Array.isArray(fallback)) return Array.isArray(parsed) ? parsed : fallback;
    if (fallback && typeof fallback === 'object') {
      return parsed && typeof parsed === 'object' && !Array.isArray(parsed) ? parsed : fallback;
    }
    return parsed ?? fallback;
  } catch (error) {
    console.error(`Unable to load ${key} from local storage.`, error);
    return fallback;
  }
}

export function writeCollection(key, value) {
  try {
    localStorage.setItem(`${STORAGE_PREFIX}${key}`, JSON.stringify(value));
  } catch (error) {
    console.error(`Unable to save ${key} to local storage.`, error);
    throw new Error('Unable to save changes. Check that browser storage is enabled and has space.');
  }
}

export async function apiRequest(path, options = {}) {
  if (!apiConfigured) throw new Error('Backend is not configured. Set VITE_API_BASE_URL to enable API requests.');
  const token = getApiAccessToken();
  const headers = { 'Content-Type': 'application/json', ...options.headers };
  if (token) headers.Authorization = `Bearer ${token}`;
  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers });
  } catch (error) {
    throw new Error(`Unable to connect to the campus backend at ${API_BASE_URL}. ${error.message}`);
  }
  if (!response.ok) {
    let message = `Campus API request failed (${response.status}).`;
    try {
      const error = await response.json();
      if (error && typeof error.message === 'string') message = error.message;
    } catch (error) {
      if (!(error instanceof SyntaxError)) throw error;
    }
    throw new Error(message);
  }
  return response.status === 204 ? null : response.json();
}

export function getApiAccessToken() {
  try {
    return sessionStorage.getItem(API_TOKEN_KEY) || localStorage.getItem(API_TOKEN_KEY);
  } catch (error) {
    console.error('Unable to read the API access token from browser storage.', error);
    throw new Error('Unable to access the API access token in browser storage.');
  }
}

export function hasApiAccessToken() {
  return Boolean(getApiAccessToken());
}

export function saveApiAccessToken(token, remember = false) {
  try {
    const target = remember ? localStorage : sessionStorage;
    const other = remember ? sessionStorage : localStorage;
    other.removeItem(API_TOKEN_KEY);
    target.setItem(API_TOKEN_KEY, token);
  } catch (error) {
    throw new Error('Unable to save the API access token. Check browser storage settings.');
  }
}

export function clearApiAccessToken() {
  try {
    localStorage.removeItem(API_TOKEN_KEY);
    sessionStorage.removeItem(API_TOKEN_KEY);
  } catch (error) {
    console.error('Unable to remove the API access token from browser storage.', error);
    throw new Error('Unable to clear the API access token from browser storage.');
  }
}

export const moduleApi = {
  list: (module, search = '') => apiRequest(`/api/${module}${search ? `?search=${encodeURIComponent(search)}` : ''}`),
  get: (module, id) => apiRequest(`/api/${module}/${encodeURIComponent(id)}`),
  create: (module, record) => apiRequest(`/api/${module}`, { method: 'POST', body: JSON.stringify(record) }),
  update: (module, id, record) => apiRequest(`/api/${module}/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(record) }),
  remove: (module, id) => apiRequest(`/api/${module}/${encodeURIComponent(id)}`, { method: 'DELETE' }),
};

export const studentApi = {
  ...moduleApi,
  list: () => apiRequest('/api/students'),
  search: (name) => apiRequest(`/api/students/search?name=${encodeURIComponent(name)}`),
  get: (id) => apiRequest(`/api/students/${encodeURIComponent(id)}`),
  create: (record) => apiRequest('/api/students', { method: 'POST', body: JSON.stringify(record) }),
  update: (id, record) => apiRequest(`/api/students/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(record) }),
  remove: (id) => apiRequest(`/api/students/${encodeURIComponent(id)}`, { method: 'DELETE' }),
};

export const facultyApi = {
  ...moduleApi,
  list: () => apiRequest('/api/faculty'),
  get: (id) => apiRequest(`/api/faculty/${encodeURIComponent(id)}`),
  create: (record) => apiRequest('/api/faculty', { method: 'POST', body: JSON.stringify(record) }),
  update: (id, record) => apiRequest(`/api/faculty/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(record) }),
  remove: (id) => apiRequest(`/api/faculty/${encodeURIComponent(id)}`, { method: 'DELETE' }),
};

export const eventApi = {
  ...moduleApi,
  register: (id) => apiRequest(`/api/events/${encodeURIComponent(id)}/register`, { method: 'POST' }),
};

export const bookingApi = {
  list: () => apiRequest('/api/bookings'),
  resources: () => apiRequest('/api/bookings/resources'),
  create: (record) => apiRequest('/api/bookings', { method: 'POST', body: JSON.stringify(record) }),
  update: (id, record) => apiRequest(`/api/bookings/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(record) }),
  remove: (id) => apiRequest(`/api/bookings/${encodeURIComponent(id)}`, { method: 'DELETE' }),
  cancel: (id) => apiRequest(`/api/bookings/${encodeURIComponent(id)}/cancel`, { method: 'POST' }),
  approve: (id) => apiRequest(`/api/bookings/${encodeURIComponent(id)}/approve`, { method: 'POST' }),
  reject: (id) => apiRequest(`/api/bookings/${encodeURIComponent(id)}/reject`, { method: 'POST' }),
  availability: (query) => apiRequest(`/api/bookings/availability?${new URLSearchParams(query)}`),
};

export const authApi = {
  register: async (details, remember = false) => {
    const response = await apiRequest('/api/auth/register', { method: 'POST', body: JSON.stringify(details) });
    saveApiAccessToken(response.accessToken, remember);
    return response;
  },
  login: async (credentials, remember = false) => {
    const response = await apiRequest('/api/auth/login', { method: 'POST', body: JSON.stringify(credentials) });
    saveApiAccessToken(response.accessToken, remember);
    return response;
  },
  currentUser: () => apiRequest('/api/auth/me'),
  logout: async () => {
    const result = await apiRequest('/api/auth/logout', { method: 'POST' });
    clearApiAccessToken();
    return result;
  },
};

export const insightsApi = {
  dashboard: () => apiRequest('/api/dashboard'),
  report: (period = 'month') => apiRequest(`/api/reports?period=${encodeURIComponent(period)}`),
  createExport: (period = 'month') => apiRequest(`/api/reports/exports?period=${encodeURIComponent(period)}`, { method: 'POST' }),
  exportStatus: (id) => apiRequest(`/api/reports/exports/${encodeURIComponent(id)}`),
  downloadExport: async (id) => {
    const token = getApiAccessToken();
    const headers = token ? { Authorization: `Bearer ${token}` } : {};
    let response;
    try {
      response = await fetch(`${API_BASE_URL}/api/reports/exports/${encodeURIComponent(id)}/file`, { headers });
    } catch (error) {
      throw new Error(`Unable to download the report from the campus backend. ${error.message}`);
    }
    if (!response.ok) {
      let message = `Report download failed (${response.status}).`;
      try {
        const error = await response.json();
        if (typeof error?.message === 'string') message = error.message;
      } catch (error) {
        if (!(error instanceof SyntaxError)) throw error;
      }
      throw new Error(message);
    }
    const disposition = response.headers.get('Content-Disposition') || '';
    const filename = disposition.match(/filename="?([^";]+)"?/i)?.[1] || 'campus-report.json';
    return { blob: await response.blob(), filename };
  },
};

export const createId = () => globalThis.crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(16).slice(2)}`;
