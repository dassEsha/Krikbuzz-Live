export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '');
export const WS_URL = (
  import.meta.env.VITE_WS_URL || API_URL.replace(/^http/, 'ws')
).replace(/\/$/, '');

const TOKEN_KEY = 'krikbuzz_token';

export function getStoredToken() {
  try {
    return localStorage.getItem(TOKEN_KEY) || '';
  } catch {
    return '';
  }
}

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

export async function apiRequest(path, { method = 'GET', body, token } = {}) {
  const headers = {};
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  const activeToken = token !== undefined ? token : getStoredToken();
  if (activeToken) {
    headers.Authorization = `Bearer ${activeToken}`;
  }

  let response;
  try {
    response = await fetch(`${API_URL}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(0, 'Cannot reach the Krikbuzz server. Make sure the backend is running on port 8080.');
  }

  const contentType = response.headers.get('content-type') || '';
  const data = contentType.includes('application/json')
    ? await response.json().catch(() => null)
    : null;

  if (!response.ok) {
    const fallback =
      response.status === 401 || response.status === 403
        ? 'Please log in with an authorized account to continue.'
        : response.status === 404
          ? 'The requested resource was not found.'
          : `Request failed (${response.status})`;
    const message = data?.error || data?.message || fallback;
    throw new ApiError(response.status, message);
  }

  return data;
}

export const api = {
  health: () => apiRequest('/api/health', { token: '' }),
  signup: (payload) => apiRequest('/api/auth/signup', { method: 'POST', body: payload, token: '' }),
  login: (payload) => apiRequest('/api/auth/login', { method: 'POST', body: payload, token: '' }),
  getMatches: () => apiRequest('/api/matches', { token: '' }),
  getLiveMatches: () => apiRequest('/api/live-matches', { token: '' }),
  refreshLiveMatches: () => apiRequest('/api/live-matches/refresh', { method: 'POST' }),
  getBalls: (matchId, since = 0) =>
    apiRequest(`/api/matches/${encodeURIComponent(matchId)}/balls?since=${since}`, { token: '' }),
  getLeaderboard: (matchId) =>
    apiRequest(`/api/matches/${encodeURIComponent(matchId)}/leaderboard`, { token: '' }),
  predict: (matchId, payload) =>
    apiRequest(`/api/matches/${encodeURIComponent(matchId)}/predictions`, {
      method: 'POST',
      body: payload,
    }),
  getChatHistory: (matchId) =>
    apiRequest(`/api/matches/${encodeURIComponent(matchId)}/chat`),
  postChat: (matchId, text) =>
    apiRequest(`/api/matches/${encodeURIComponent(matchId)}/chat`, {
      method: 'POST',
      body: { text },
    }),
  askMatch: (matchId, question) =>
    apiRequest(`/api/matches/${encodeURIComponent(matchId)}/ask`, {
      method: 'POST',
      body: { question },
    }),
  simulateBall: (matchId) =>
    apiRequest(`/api/matches/${encodeURIComponent(matchId)}/simulate`, {
      method: 'POST',
    }),
};
