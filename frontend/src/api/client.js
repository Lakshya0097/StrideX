const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');

export function getStoredToken() {
  return localStorage.getItem('stridex_token');
}

export function setStoredToken(token) {
  if (token) {
    localStorage.setItem('stridex_token', token);
  } else {
    localStorage.removeItem('stridex_token');
  }
}

async function parseResponse(response) {
  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

  if (!response.ok) {
    const fieldDetails = data?.fieldErrors
      ? Object.entries(data.fieldErrors)
          .map(([k, v]) => `${k}: ${v}`)
          .join(', ')
      : '';
    const message = fieldDetails
      ? `${data.message} (${fieldDetails})`
      : data?.message || `Request failed (${response.status})`;
    const error = new Error(message);
    error.status = response.status;
    throw error;
  }

  return data;
}

function authHeaders(extra = {}) {
  const token = getStoredToken();
  return {
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...extra
  };
}

export async function registerAthlete(payload) {
  const res = await fetch(`${API_BASE_URL}/api/v1/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  return parseResponse(res);
}

export async function loginAthlete(payload) {
  const res = await fetch(`${API_BASE_URL}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  return parseResponse(res);
}

export async function fetchCurrentAthlete() {
  const res = await fetch(`${API_BASE_URL}/api/v1/athlete/me`, {
    headers: authHeaders()
  });
  return parseResponse(res);
}

export async function uploadGpxActivity(file, title) {
  const formData = new FormData();
  formData.append('file', file);
  if (title && title.trim()) {
    formData.append('title', title.trim());
  }
  const res = await fetch(`${API_BASE_URL}/api/v1/activities/upload`, {
    method: 'POST',
    headers: authHeaders(),
    body: formData
  });
  return parseResponse(res);
}

export async function fetchActivities({ page = 0, size = 10, sort = 'activityDate,desc' } = {}) {
  const params = new URLSearchParams({ page: String(page), size: String(size), sort });
  const res = await fetch(`${API_BASE_URL}/api/v1/activities?${params.toString()}`, {
    headers: authHeaders()
  });
  return parseResponse(res);
}

export async function fetchActivityById(id) {
  const res = await fetch(`${API_BASE_URL}/api/v1/activities/${id}`, {
    headers: authHeaders()
  });
  return parseResponse(res);
}

export async function deleteActivityById(id) {
  const res = await fetch(`${API_BASE_URL}/api/v1/activities/${id}`, {
    method: 'DELETE',
    headers: authHeaders()
  });
  return parseResponse(res);
}

export async function fetchHistoricalPredictions() {
  const res = await fetch(`${API_BASE_URL}/api/v1/athlete/me/predictions`, {
    headers: authHeaders()
  });
  return parseResponse(res);
}

export async function fetchPerformanceTrend() {
  const res = await fetch(`${API_BASE_URL}/api/v1/athlete/me/trend`, {
    headers: authHeaders()
  });
  return parseResponse(res);
}
