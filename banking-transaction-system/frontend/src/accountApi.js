import { getCsrfToken } from "./authApi.js";

const API_BASE = "/api";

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

export function createAccount(accountType) {
  return request("/accounts", { method: "POST", body: { accountType } });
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
