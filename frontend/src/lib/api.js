import { toast, toastSuccess } from "./toast";

const AUTH_KEY = "eventbrite.auth";

export function loadStoredAuth() {
  try {
    const raw = window.localStorage.getItem(AUTH_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function persistAuth(auth) {
  window.localStorage.setItem(AUTH_KEY, JSON.stringify(auth));
}

export function clearStoredAuth() {
  window.localStorage.removeItem(AUTH_KEY);
}

export async function apiRequest(path, options = {}, auth = null) {
  const headers = {
    "Content-Type": "application/json",
    ...(options.headers || {})
  };

  if (auth?.accessToken) {
    headers.Authorization = `Bearer ${auth.accessToken}`;
  }

  const response = await fetch(path, {
    method: options.method || "GET",
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body)
  });

  const text = await response.text();
  const payload = text ? safeJson(text) : null;

  if (!response.ok) {
    const message = payload?.message || `HTTP ${response.status}`;
    const error = new Error(message);
    error.status = response.status;
    error.payload = payload;

    if (Array.isArray(payload?.data)) {
      payload.data.forEach((msg) => toast(msg, "error"));
    } else {
      toast(message || "Une erreur s'est produite", "error");
    }

    throw error;
  }

  if (payload?.message && payload?.success === true) {
    toastSuccess(payload.message);
  }

  return payload;
}

function safeJson(value) {
  try {
    return JSON.parse(value);
  } catch {
    return { raw: value };
  }
}
