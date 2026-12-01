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
