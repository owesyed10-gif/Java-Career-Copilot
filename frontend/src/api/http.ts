export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
}

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '/api';
const CSRF_COOKIE = 'XSRF-TOKEN';
const CSRF_HEADER = 'X-XSRF-TOKEN';

function readCookie(name: string): string | undefined {
  const prefix = `${encodeURIComponent(name)}=`;
  const entry = document.cookie.split('; ').find((cookie) => cookie.startsWith(prefix));
  return entry ? decodeURIComponent(entry.slice(prefix.length)) : undefined;
}

function mutationHeaders(): HeadersInit {
  const headers: Record<string, string> = { 'Content-Type': 'application/json' };
  const csrfToken = readCookie(CSRF_COOKIE);
  if (csrfToken) headers[CSRF_HEADER] = csrfToken;
  return headers;
}

function csrfHeaders(): HeadersInit {
  const headers: Record<string, string> = {};
  const csrfToken = readCookie(CSRF_COOKIE);
  if (csrfToken) headers[CSRF_HEADER] = csrfToken;
  return headers;
}

async function refreshCsrf(): Promise<void> {
  const response = await fetch(`${API_BASE}/auth/csrf`, {
    credentials: 'include',
  });
  if (!response.ok) {
    throw new Error('Unable to refresh CSRF token');
  }
}

async function mutationRequest(
  path: string,
  method: 'POST' | 'PATCH' | 'PUT',
  body: BodyInit | undefined,
  isJson: boolean,
  retry = true,
): Promise<Response> {
  const response = await fetch(`${API_BASE}${path}`, {
    method,
    headers: isJson ? mutationHeaders() : csrfHeaders(),
    credentials: 'include',
    body,
  });
  if (response.status === 403 && retry) {
    await refreshCsrf();
    return mutationRequest(path, method, body, isJson, false);
  }
  return response;
}

export async function apiGet<T>(path: string): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    credentials: 'include',
  });
  const payload = (await response.json()) as ApiResponse<T>;
  if (!response.ok || payload.code !== 0) {
    throw new Error(payload.message || '请求失败，请稍后重试');
  }
  return payload.data;
}

export async function apiPost<T>(path: string, body?: unknown): Promise<T> {
  const response = await mutationRequest(
    path, 'POST', body === undefined ? undefined : JSON.stringify(body), true,
  );
  const payload = (await response.json()) as ApiResponse<T>;
  if (!response.ok || payload.code !== 0) {
    throw new Error(payload.message || '请求失败，请稍后重试');
  }
  return payload.data;
}

export async function apiPostForm<T>(path: string, body: FormData): Promise<T> {
  const response = await mutationRequest(path, 'POST', body, false);
  const payload = (await response.json()) as ApiResponse<T>;
  if (!response.ok || payload.code !== 0) {
    throw new Error(payload.message || '请求失败，请稍后重试');
  }
  return payload.data;
}

export async function apiPatch<T>(path: string, body?: unknown): Promise<T> {
  const response = await mutationRequest(
    path, 'PATCH', body === undefined ? undefined : JSON.stringify(body), true,
  );
  const payload = (await response.json()) as ApiResponse<T>;
  if (!response.ok || payload.code !== 0) {
    throw new Error(payload.message || '请求失败，请稍后重试');
  }
  return payload.data;
}

export async function apiPut<T>(path: string, body?: unknown): Promise<T> {
  const response = await mutationRequest(
    path, 'PUT', body === undefined ? undefined : JSON.stringify(body), true,
  );
  const payload = (await response.json()) as ApiResponse<T>;
  if (!response.ok || payload.code !== 0) {
    throw new Error(payload.message || '请求失败，请稍后重试');
  }
  return payload.data;
}

export function buildSseUrl(path: string): string {
  return `${API_BASE}${path}`;
}
