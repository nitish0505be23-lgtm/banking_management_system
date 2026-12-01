const API_BASE = `${(import.meta.env.VITE_API_BASE_URL || "/api").replace(/\/+$/, "")}/auth`;

export async function getCsrfToken() {
  const response = await fetch(`${API_BASE}/csrf`, {
    credentials: "include",
  });
  if (!response.ok) {
    throw new Error("Could not prepare a secure sign-in request. Please try again.");
  }
  const data = await response.json();
  return data.token;
}

async function sendAuthRequest(path, body) {
  const csrfToken = await getCsrfToken();
  const response = await fetch(`${API_BASE}/${path}`, {
    method: "POST",
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      "X-XSRF-TOKEN": csrfToken,
    },
    body: JSON.stringify(body),
  });
  const data = response.status === 204 ? null : await response.json();
  if (!response.ok) {
    throw new Error(data?.message || "Your request could not be completed.");
  }
  return data;
}

export function signIn(credentials) {
  return sendAuthRequest("login", credentials);
}

export function signUp(details) {
  return sendAuthRequest("signup", details);
}

export async function signOut() {
  return sendAuthRequest("logout");
}

export async function getCurrentUser() {
  const response = await fetch(`${API_BASE}/me`, {
    credentials: "include",
  });
  if (response.status === 401) {
    return null;
  }
  if (!response.ok) {
    throw new Error("Could not check the current sign-in session.");
  }
  return response.json();
}
