export const AUTH_STORAGE_KEY = 'admin-console-auth';

const parseSession = (raw) => {
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
};

export const isSessionValid = (session) => {
  if (!session?.token || !session?.user?.id) {
    return false;
  }
  if (!session.expiresAt) {
    return true;
  }
  const expiresAt = parseExpiresAt(session.expiresAt);
  return Number.isFinite(expiresAt) && expiresAt > Date.now();
};

const parseExpiresAt = (value) => {
  if (typeof value === 'number') {
    return value < 1_000_000_000_000 ? value * 1000 : value;
  }
  if (typeof value !== 'string') {
    return Number.NaN;
  }

  const numericValue = Number(value);
  if (Number.isFinite(numericValue)) {
    return numericValue < 1_000_000_000_000 ? numericValue * 1000 : numericValue;
  }

  return Date.parse(value);
};

export const loadAuthSession = () => {
  if (typeof window === 'undefined') {
    return null;
  }
  const session = parseSession(window.localStorage.getItem(AUTH_STORAGE_KEY));
  if (!isSessionValid(session)) {
    window.localStorage.removeItem(AUTH_STORAGE_KEY);
    return null;
  }
  return session;
};

export const saveAuthSession = (session) => {
  if (typeof window === 'undefined') {
    return;
  }
  window.localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(session));
};

export const clearAuthSession = () => {
  if (typeof window === 'undefined') {
    return;
  }
  window.localStorage.removeItem(AUTH_STORAGE_KEY);
};
