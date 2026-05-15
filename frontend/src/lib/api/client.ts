import { getAccessToken, setAccessToken } from "../auth/token-store";

const API_BASE = import.meta.env.VITE_API_BASE_URL || "/api";

type RequestOptions = RequestInit & {
  retryOnAuth?: boolean;
};

export async function apiFetch<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const accessToken = getAccessToken();
  const headers = new Headers(options.headers);
  if (!headers.has("Content-Type") && !(options.body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
  }
  if (accessToken) {
    headers.set("Authorization", `Bearer ${accessToken}`);
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
    credentials: "include"
  });

  if (response.status === 401 && options.retryOnAuth !== false && Boolean(accessToken)) {
    const refreshed = await tryRefresh();
    if (refreshed) {
      return apiFetch<T>(path, { ...options, retryOnAuth: false });
    }
  }

  if (!response.ok) {
    const payload = await safeJson(response);
    throw new Error(payload?.message || `Request failed with status ${response.status}`);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

async function tryRefresh() {
  const response = await fetch(`${API_BASE}/auth/refresh`, {
    method: "POST",
    credentials: "include"
  });
  if (!response.ok) {
    setAccessToken(null);
    return false;
  }
  const json = await response.json();
  setAccessToken(json.accessToken);
  return true;
}

async function safeJson(response: Response) {
  try {
    return await response.json();
  } catch {
    return null;
  }
}
