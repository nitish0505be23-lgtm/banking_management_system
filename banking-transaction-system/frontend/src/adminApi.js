import axios from "axios";

const api = axios.create({
  baseURL: (import.meta.env.VITE_API_BASE_URL || "/api").replace(/\/+$/, ""),
  withCredentials: true,
  headers: { Accept: "application/json" },
});

api.interceptors.request.use(async (config) => {
  if (["post", "patch", "put", "delete"].includes(config.method?.toLowerCase())) {
    const csrf = await api.get("/auth/csrf");
    config.headers["X-XSRF-TOKEN"] = csrf.data.token;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      error.message = "Your session has expired. Sign in again to continue.";
    } else if (error.response?.status === 403) {
      error.message = "Your account is not authorized to access the admin dashboard.";
    } else if (!error.response) {
      error.message = "The banking service could not be reached. Check the backend connection.";
    } else {
      error.message =
        error.response.data?.message || "The admin dashboard could not be loaded.";
    }
    return Promise.reject(error);
  },
);

export async function getAdminDashboard() {
  const response = await api.get("/admin/dashboard");
  return response.data;
}

export async function getAdminInFlightTransactionCount() {
  return (await api.get("/admin/transactions/in-flight")).data;
}

export async function getAdminUsers(params) {
  return (await api.get("/admin/users", { params })).data;
}

export async function getAdminUser(userId) {
  return (await api.get(`/admin/users/${encodeURIComponent(userId)}`)).data;
}

export async function updateAdminUserStatus(userId, enabled) {
  return (await api.patch(`/admin/users/${encodeURIComponent(userId)}/status`, { enabled })).data;
}

export async function getAdminAccounts(params) {
  return (await api.get("/admin/accounts", { params })).data;
}

export async function updateAdminAccountStatus(accountId, status) {
  return (await api.patch(`/admin/accounts/${encodeURIComponent(accountId)}/status`, { status })).data;
}

export async function getAdminAccountTransactions(accountId) {
  return (await api.get(`/admin/accounts/${encodeURIComponent(accountId)}/transactions`)).data;
}

export async function getAdminTransactions(params) {
  return (await api.get("/admin/transactions", { params })).data;
}

export async function getAdminAnalytics(days, minimumTransactions = 5) {
  return (await api.get("/admin/analytics", { params: { days, minimumTransactions } })).data;
}

export async function getAdminAuditLogs(params) {
  return (await api.get("/admin/audit-logs", { params })).data;
}

export async function getAdminProfile() {
  return (await api.get("/admin/profile")).data;
}

export async function changeAdminPassword(passwords) {
  return (await api.post("/admin/settings/password", passwords)).data;
}

export async function getAdminAccountApplications(params) {
  return (await api.get("/admin/account-applications", { params })).data;
}

export async function getAdminAccountApplication(applicationId) {
  return (await api.get(`/admin/account-applications/${encodeURIComponent(applicationId)}`)).data;
}

export async function updateAdminApplicationReview(applicationId) {
  return (await api.patch(`/admin/account-applications/${encodeURIComponent(applicationId)}/review`)).data;
}

export async function approveAdminAccountApplication(applicationId) {
  return (await api.patch(`/admin/account-applications/${encodeURIComponent(applicationId)}/approve`)).data;
}

export async function rejectAdminAccountApplication(applicationId, reason) {
  return (await api.patch(`/admin/account-applications/${encodeURIComponent(applicationId)}/reject`, { reason })).data;
}

export async function getAdminClosureRequests(params) {
  return (await api.get("/admin/closure-requests", { params })).data;
}

export async function getAdminClosureRequest(requestId) {
  return (await api.get(`/admin/closure-requests/${encodeURIComponent(requestId)}`)).data;
}

export async function approveAdminClosureRequest(requestId) {
  return (await api.patch(`/admin/closure-requests/${encodeURIComponent(requestId)}/approve`)).data;
}

export async function rejectAdminClosureRequest(requestId, reason) {
  return (await api.patch(`/admin/closure-requests/${encodeURIComponent(requestId)}/reject`, { reason })).data;
}
