export type Session = {
  username: string;
  fullName: string;
  tenantId: string;
  employeeCode?: string | null;
  roles: string[];
  permissions: string[];
};

export type JsonRecord = Record<string, any>;

const API_BASE = import.meta.env.VITE_API_BASE || '';
const SESSION_ENDPOINT = '/api/auth/session';
const moneyFormatter = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 0
});
const dateFormatter = new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium' });
const dateTimeFormatter = new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeStyle: 'short' });
const numberFormatter = new Intl.NumberFormat('en-IN');
let sessionCache: Session | null | undefined;

function normalizeSession(value: unknown): Session | null {
  if (!value || typeof value !== 'object') return null;
  const candidate = value as Partial<Session>;
  if (typeof candidate.username !== 'string' || !candidate.username) return null;
  return {
    username: candidate.username,
    fullName: typeof candidate.fullName === 'string' ? candidate.fullName : candidate.username,
    tenantId: typeof candidate.tenantId === 'string' ? candidate.tenantId : 'DEFAULT',
    employeeCode: typeof candidate.employeeCode === 'string' ? candidate.employeeCode : null,
    roles: Array.isArray(candidate.roles) ? candidate.roles.filter((role): role is string => typeof role === 'string') : [],
    permissions: Array.isArray(candidate.permissions)
      ? candidate.permissions.filter((permission): permission is string => typeof permission === 'string')
      : []
  };
}

function readCookie(name: string): string | null {
  const prefix = `${name}=`;
  const part = document.cookie.split(';').map((item) => item.trim()).find((item) => item.startsWith(prefix));
  return part ? decodeURIComponent(part.slice(prefix.length)) : null;
}

export function loadSession(): Session | null {
  return sessionCache ?? null;
}

export function saveSession(session: Session): void {
  sessionCache = normalizeSession(session);
}

export function clearSession(): void {
  sessionCache = null;
}

export async function bootstrapSession(): Promise<Session | null> {
  const response = await fetch(`${API_BASE}${SESSION_ENDPOINT}`, {
    credentials: 'include',
    headers: { Accept: 'application/json' }
  });
  if (response.status === 401) {
    sessionCache = null;
    return null;
  }
  if (!response.ok) {
    throw new Error(`Unable to load session (${response.status}).`);
  }
  const session = normalizeSession(await response.json());
  sessionCache = session;
  return session;
}

export async function api<T = any>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set('Accept', 'application/json');
  if (init.body) headers.set('Content-Type', 'application/json');
  if (init.method && !['GET', 'HEAD', 'OPTIONS'].includes(init.method.toUpperCase())) {
    const csrfToken = readCookie('XSRF-TOKEN');
    if (csrfToken) headers.set('X-XSRF-TOKEN', csrfToken);
  }

  const response = await fetch(`${API_BASE}${path}`, { ...init, headers, credentials: 'include' });
  if (response.status === 401) {
    clearSession();
    if (window.location.pathname !== '/login') window.location.assign('/login');
    throw new Error('Session expired. Sign in again to continue.');
  }

  const text = await response.text();
  let payload: any = null;
  if (text) {
    try {
      payload = JSON.parse(text);
    } catch {
      payload = text;
    }
  }

  if (!response.ok) {
    const detail = typeof payload === 'string' ? payload : payload?.message || payload?.error;
    throw new Error(detail ? `${detail} Check the value and try again.` : `Request failed with status ${response.status}. Check the value and try again.`);
  }
  return payload as T;
}

export function loginUrl(): string {
  return `${API_BASE}/oauth2/authorization/keycloak`;
}

export async function logout(): Promise<void> {
  const csrfToken = readCookie('XSRF-TOKEN');
  try {
    await fetch(`${API_BASE}/api/auth/logout`, {
      method: 'POST',
      credentials: 'include',
      headers: csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : undefined
    });
  } finally {
    clearSession();
  }
}

export function formatMoney(value: unknown): string {
  const number = Number(value || 0);
  return Number.isFinite(number) ? moneyFormatter.format(number) : String(value);
}

export function formatNumber(value: unknown): string {
  const number = Number(value || 0);
  return Number.isFinite(number) ? numberFormatter.format(number) : String(value);
}

export function formatDate(value: unknown): string {
  if (!value) return '-';
  const date = new Date(String(value));
  return Number.isNaN(date.getTime()) ? String(value) : dateFormatter.format(date);
}

export function formatDateTime(value: unknown): string {
  if (!value) return '-';
  const date = new Date(String(value));
  return Number.isNaN(date.getTime()) ? String(value) : dateTimeFormatter.format(date);
}

export function initials(value: unknown): string {
  const text = String(value || '').trim();
  if (!text) return 'U';
  return text.slice(0, 2).toUpperCase();
}
