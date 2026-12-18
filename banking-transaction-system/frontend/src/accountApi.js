import { getCsrfToken } from "./authApi.js";

const API_BASE = (import.meta.env.VITE_API_BASE_URL || "/api").replace(/\/+$/, "");

async function request(path, { method = "GET", body } = {}) {
  const headers = {};
  if (body !== undefined) {
    headers["Content-Type"] = "application/json";
    headers["X-XSRF-TOKEN"] = await getCsrfToken();
  }

  const response = await fetch(`${API_BASE}${path}`, {
    method,
    credentials: "include",
    headers,
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
  });

  if (response.status === 401) {
    throw new Error("Your session has expired. Please sign in again.");
  }

  const data = response.status === 204 ? null : await response.json();
  if (!response.ok) {
    throw new Error(data?.message || "The banking request could not be completed.");
  }

  return data;
}

export function getMyAccounts() {
  return request("/accounts");
}

export function getAccount(accountId) {
  return request(`/accounts/${encodeURIComponent(accountId)}`);
}

export function getAccountTransactions(accountId) {
  return request(`/accounts/${encodeURIComponent(accountId)}/transactions`);
}

export function getMyAccountApplications() {
  return request("/account-applications/my");
}

export function getMyAccountApplication(applicationId) {
  return request(`/account-applications/${encodeURIComponent(applicationId)}`);
}

export function submitAccountApplication(application) {
  return request("/account-applications", { method: "POST", body: application });
}

export function cancelAccountApplication(applicationId) {
  return request(`/account-applications/${encodeURIComponent(applicationId)}/cancel`, { method: "PATCH" });
}

export function getMyClosureRequests() {
  return request("/accounts/my-closure-requests");
}

export function requestAccountClosure(accountId, reason) {
  return request(`/accounts/${encodeURIComponent(accountId)}/closure-requests`, {
    method: "POST",
    body: { reason },
  });
}

export function depositToAccount(accountId, amount) {
  return request(`/accounts/${encodeURIComponent(accountId)}/deposit`, {
    method: "POST",
    body: { amount },
  });
}

export function withdrawFromAccount(accountId, amount) {
  return request(`/accounts/${encodeURIComponent(accountId)}/withdraw`, {
    method: "POST",
    body: { amount },
  });
}

export function sendMoney(transfer) {
  return request("/transfers", { method: "POST", body: transfer });
}

async function requestProfilePhoto({ method = "GET", body } = {}) {
  const headers = {};
  if (method !== "GET") {
    headers["X-XSRF-TOKEN"] = await getCsrfToken();
  }

  const response = await fetch(`${API_BASE}/profile/photo`, {
    method,
    credentials: "include",
    headers,
    ...(body === undefined ? {} : { body }),
  });

  if (response.status === 404 && method === "GET") {
    return null;
  }
  if (response.status === 401) {
    throw new Error("Your session has expired. Please sign in again.");
  }
  if (!response.ok) {
    let message = response.status === 413
      ? "Profile photos must be 2 MB or smaller."
      : "The profile photo request could not be completed.";
    if ((response.headers.get("content-type") || "").includes("json")) {
      const data = await response.json();
      message = data?.message || message;
    }
    throw new Error(message);
  }

  return method === "GET" ? response.blob() : null;
}

export function getMyProfilePhoto() {
  return requestProfilePhoto();
}

export function saveMyProfilePhoto(file) {
  const body = new FormData();
  body.append("file", file);
  return requestProfilePhoto({ method: "POST", body });
}

export function deleteMyProfilePhoto() {
  return requestProfilePhoto({ method: "DELETE" });
}
