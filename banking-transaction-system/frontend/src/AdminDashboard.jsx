import { useEffect, useMemo, useRef, useState } from "react";
import { Link, NavLink, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import {
  Activity,
  ArrowDownRight,
  ArrowUpRight,
  Banknote,
  Bell,
  ChevronDown,
  CircleHelp,
  Clock3,
  Download,
  FileText,
  LayoutDashboard,
  LogOut,
  Menu,
  Search,
  Settings,
  ShieldCheck,
  Users,
  WalletCards,
  X,
} from "lucide-react";
import {
  Area,
  AreaChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import {
  getAdminAccounts,
  getAdminAuditLogs,
  getAdminDashboard,
  getAdminInFlightTransactionCount,
  getAdminTransactions,
  getAdminUsers,
} from "./adminApi.js";
import { getCurrentUser, signOut } from "./authApi.js";
import ThemeToggle from "./ThemeToggle.jsx";
import { useTheme } from "./useTheme.js";
import {
  AccountsPage,
  AnalyticsPage,
  AuditLogsPage,
  AccountApplicationsPage,
  ClosureRequestsPage,
  SettingsPage,
  TransactionsPage,
  UsersPage,
} from "./AdminModules.jsx";

const navigation = [
  { label: "Dashboard", path: "/admin", icon: LayoutDashboard, end: true },
  { label: "Users", path: "/admin/users", icon: Users },
  { label: "Accounts", path: "/admin/accounts", icon: WalletCards },
  { label: "Account applications", path: "/admin/account-applications", icon: FileText },
  { label: "Closure requests", path: "/admin/closure-requests", icon: Clock3 },
  { label: "Transactions", path: "/admin/transactions", icon: Activity },
  { label: "Analytics & Reports", path: "/admin/analytics", icon: Banknote },
  { label: "Audit Logs", path: "/admin/audit-logs", icon: ShieldCheck },
  { label: "Settings", path: "/admin/settings", icon: CircleHelp },
];

const currency = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
  maximumFractionDigits: 0,
});
const number = new Intl.NumberFormat("en-US");

function formatCurrency(value) {
  return value == null ? "—" : currency.format(Number(value));
}

function formatDate(value) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("en-US", { month: "short", day: "numeric" }).format(
    new Date(value),
  );
}

function initials(name = "Admin") {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join("")
    .toUpperCase();
}

function Sidebar({ user, mobileOpen, onClose }) {
  return (
    <>
      {mobileOpen && (
        <button
          aria-label="Close navigation"
          className="admin-scrim lg:hidden"
          onClick={onClose}
          type="button"
        />
      )}
      <aside className={`admin-sidebar ${mobileOpen ? "admin-sidebar-open" : ""}`}>
        <div className="flex h-[76px] items-center justify-between border-b border-white/10 px-6">
          <Link className="flex items-center gap-3" to="/admin">
            <span className="grid h-9 w-9 place-items-center rounded-xl bg-emerald-400 text-[#0b1b2b]">
              <Banknote size={19} strokeWidth={2.2} />
            </span>
            <span>
              <span className="block text-[13px] font-extrabold tracking-[0.12em] text-white">BANKFLOW</span>
              <span className="mt-0.5 block text-[10px] font-medium tracking-wide text-slate-400">ADMIN CONSOLE</span>
            </span>
          </Link>
          <button
            aria-label="Close navigation"
            className="rounded-lg p-2 text-slate-400 hover:bg-white/10 lg:hidden"
            onClick={onClose}
            type="button"
          >
            <X size={18} />
          </button>
        </div>

        <div className="px-4 pt-7">
          <p className="px-3 text-[10px] font-bold uppercase tracking-[0.16em] text-slate-500">Workspace</p>
          <nav aria-label="Admin navigation" className="mt-3 space-y-1">
            {navigation.map(({ label, path, icon: Icon, end }) => (
              <NavLink
                className={({ isActive }) =>
                  `admin-nav-item ${isActive ? "admin-nav-item-active" : ""}`
                }
                end={end}
                key={path}
                onClick={onClose}
                to={path}
              >
                <Icon size={17} strokeWidth={1.8} />
                <span>{label}</span>
                {label === "Transactions" && <span className="ml-auto rounded-full bg-white/10 px-2 py-0.5 text-[10px] text-slate-300">Live</span>}
              </NavLink>
            ))}
          </nav>
        </div>

        <div className="mt-auto p-4">
          <div className="rounded-2xl border border-white/10 bg-white/[0.045] p-4">
            <div className="flex items-center gap-2 text-emerald-300">
              <span className="h-2 w-2 rounded-full bg-emerald-400" />
              <span className="text-[11px] font-semibold">Secure environment</span>
            </div>
            <p className="mt-2 text-[10px] leading-5 text-slate-400">
              Admin access is verified by the banking service.
            </p>
          </div>
          <div className="mt-4 flex items-center gap-3 border-t border-white/10 px-2 pt-4">
            <span className="grid h-9 w-9 shrink-0 place-items-center rounded-full bg-slate-700 text-xs font-bold text-white">
              {initials(user.fullName)}
            </span>
            <span className="min-w-0 flex-1">
              <span className="block truncate text-xs font-semibold text-white">{user.fullName}</span>
              <span className="mt-0.5 block truncate text-[10px] text-slate-400">{user.email}</span>
            </span>
            <ShieldCheck className="text-emerald-300" size={16} />
          </div>
        </div>
      </aside>
    </>
  );
}

function Header({ user, onMenuClick, onSignOut, theme, onToggleTheme }) {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const current = navigation.find((item) => item.path === pathname);
  const title = current?.label || "Admin";
  const searchInput = useRef(null);
  const [searchTerm, setSearchTerm] = useState("");
  const [searchResults, setSearchResults] = useState(null);
  const [searchError, setSearchError] = useState("");
  const [searching, setSearching] = useState(false);
  const [notificationsOpen, setNotificationsOpen] = useState(false);
  const [notificationsLoading, setNotificationsLoading] = useState(false);
  const [notificationsError, setNotificationsError] = useState("");
  const [notifications, setNotifications] = useState(null);
  const [profileMenuOpen, setProfileMenuOpen] = useState(false);
  const profileMenuRef = useRef(null);
  const profileMenuButtonRef = useRef(null);

  useEffect(() => {
    function focusSearch(event) {
      if (event.key !== "/" || event.ctrlKey || event.metaKey || event.altKey) return;
      const target = event.target;
      if (target instanceof HTMLElement && (target.isContentEditable || /INPUT|TEXTAREA|SELECT/.test(target.tagName))) return;
      event.preventDefault();
      searchInput.current?.focus();
    }
    window.addEventListener("keydown", focusSearch);
    return () => window.removeEventListener("keydown", focusSearch);
  }, []);

  useEffect(() => {
    if (!profileMenuOpen) return undefined;

    function dismissProfileMenu(event) {
      if (event.type === "keydown" && event.key === "Escape") {
        setProfileMenuOpen(false);
        profileMenuButtonRef.current?.focus();
      } else if (event.type === "pointerdown" && !profileMenuRef.current?.contains(event.target)) {
        setProfileMenuOpen(false);
      }
    }

    document.addEventListener("pointerdown", dismissProfileMenu);
    document.addEventListener("keydown", dismissProfileMenu);
    return () => {
      document.removeEventListener("pointerdown", dismissProfileMenu);
      document.removeEventListener("keydown", dismissProfileMenu);
    };
  }, [profileMenuOpen]);

  useEffect(() => {
    setProfileMenuOpen(false);
  }, [pathname]);

  async function submitSearch(event) {
    event.preventDefault();
    const query = searchTerm.trim();
    if (!query) {
      setSearchResults(null);
      setSearchError("");
      return;
    }
    setSearching(true);
    setSearchError("");
    setSearchResults(null);
    try {
      const [users, accounts, transactions, auditLogs] = await Promise.all([
        getAdminUsers({ search: query, page: 0, size: 4 }),
        getAdminAccounts({ search: query, page: 0, size: 4 }),
        getAdminTransactions({ search: query, page: 0, size: 4 }),
        getAdminAuditLogs({ search: query, page: 0, size: 4 }),
      ]);
      const transactionRows = [
        ...(transactions.successful?.content || []),
        ...(transactions.failed?.content || []),
      ];
      setSearchResults([
        {
          title: "Users",
          path: "/admin/users",
          items: (users.content || []).map((item) => ({
            key: `user-${item.id}`,
            title: item.fullName,
            detail: item.email,
          })),
        },
        {
          title: "Accounts",
          path: "/admin/accounts",
          items: (accounts.content || []).map((item) => ({
            key: `account-${item.id}`,
            title: item.accountNumber,
            detail: `${item.holder} · ${item.type}`,
          })),
        },
        {
          title: "Transactions",
          path: "/admin/transactions",
          items: transactionRows.map((item) => ({
            key: `transaction-${item.status}-${item.id}`,
            title: item.id,
            detail: `${item.type} · ${item.status} · ${item.sender || item.senderAccount || "—"}`,
          })),
        },
        {
          title: "Audit logs",
          path: "/admin/audit-logs",
          items: (auditLogs.content || []).map((item) => ({
            key: `audit-${item.id}`,
            title: item.action,
            detail: `${item.actor} · ${item.description}`,
          })),
        },
      ]);
    } catch (requestError) {
      setSearchError(requestError.message);
    } finally {
      setSearching(false);
    }
  }

  async function toggleNotifications() {
    const shouldOpen = !notificationsOpen;
    setNotificationsOpen(shouldOpen);
    setSearchResults(null);
    if (!shouldOpen) return;
    setNotificationsLoading(true);
    setNotificationsError("");
    try {
      const [transactions, auditLogs, inFlight] = await Promise.all([
        getAdminTransactions({ status: "FAILED", page: 0, size: 3 }),
        getAdminAuditLogs({ page: 0, size: 3 }),
        getAdminInFlightTransactionCount(),
      ]);
      setNotifications({
        failed: transactions.failed?.content || [],
        audit: auditLogs.content || [],
        inFlight,
      });
    } catch (requestError) {
      setNotificationsError(requestError.message);
    } finally {
      setNotificationsLoading(false);
    }
  }

  function navigateToSearch(path) {
    navigate(`${path}?search=${encodeURIComponent(searchTerm.trim())}`);
    setSearchResults(null);
  }

  function navigateToNotification(path, query) {
    navigate(query ? `${path}?search=${encodeURIComponent(query)}` : path);
    setNotificationsOpen(false);
  }

  return (
    <header className="admin-header">
      <div className="flex min-w-0 items-center gap-3">
        <button
          aria-label="Open navigation"
          className="rounded-xl border border-slate-200 bg-white p-2.5 text-slate-600 lg:hidden"
          onClick={onMenuClick}
          type="button"
        >
          <Menu size={18} />
        </button>
        <div className="min-w-0">
          <p className="text-[10px] font-semibold uppercase tracking-[0.14em] text-slate-400">BankFlow / Admin</p>
          <h1 className="mt-1 truncate text-lg font-bold tracking-tight text-slate-900">{title}</h1>
        </div>
      </div>
      <div className="flex items-center gap-2 sm:gap-4">
        <ThemeToggle compact onToggle={onToggleTheme} theme={theme} />
        <div className="relative hidden md:block">
          <form className="flex h-10 items-center gap-2 rounded-xl border border-slate-200 bg-white px-3 text-slate-400" onSubmit={submitSearch}>
            <Search size={15} />
            <input
              aria-label="Search users, accounts, transactions and audit logs"
              className="w-36 bg-transparent text-xs outline-none placeholder:text-slate-400"
              onChange={(event) => { setSearchTerm(event.target.value); setSearchResults(null); setSearchError(""); }}
              placeholder="Search..."
              ref={searchInput}
              value={searchTerm}
            />
            <button aria-label="Run search" className="rounded border border-slate-200 px-1.5 py-0.5 text-[9px]" disabled={searching} type="submit">/</button>
          </form>
          {(searchResults || searchError || searching) && <div className="admin-popover right-0 w-[min(90vw,390px)]">
            {searching ? <p className="p-4 text-xs text-slate-500">Searching admin records…</p>
              : searchError ? <p className="p-4 text-xs text-rose-600" role="alert">{searchError}</p>
                : <div className="max-h-[70vh] overflow-y-auto p-2">
                  <div className="flex items-center justify-between px-2 py-1"><p className="text-[10px] font-semibold uppercase tracking-wide text-slate-400">Search results</p><button className="text-[10px] text-slate-500 hover:text-slate-900" onClick={() => setSearchResults(null)} type="button">Close</button></div>
                  {searchResults?.every((group) => group.items.length === 0) && <p className="p-3 text-xs text-slate-500">No matching records found.</p>}
                  {searchResults?.map((group) => group.items.length > 0 && <div className="mt-1" key={group.title}>
                    <p className="px-2 py-1.5 text-[10px] font-bold uppercase tracking-wide text-slate-400">{group.title}</p>
                    {group.items.map((item) => <button className="admin-popover-item" key={item.key} onClick={() => navigateToSearch(group.path)} type="button">
                      <span className="block truncate text-xs font-semibold text-slate-800">{item.title}</span><span className="mt-0.5 block truncate text-[10px] text-slate-500">{item.detail}</span>
                    </button>)}
                  </div>)}
                </div>}
          </div>}
        </div>
        <div className="relative">
          <button aria-expanded={notificationsOpen} aria-label="Notifications" className="relative rounded-xl border border-slate-200 bg-white p-2.5 text-slate-500 hover:bg-slate-50" onClick={toggleNotifications} type="button">
            <Bell size={17} />
            {(notifications?.failed.length > 0 || notifications?.inFlight > 0) && <span className="absolute -right-1 -top-1 min-w-4 rounded-full bg-rose-500 px-1 text-center text-[9px] font-bold leading-4 text-white">{Math.min(notifications.failed.length + notifications.inFlight, 99)}</span>}
          </button>
          {notificationsOpen && <div className="admin-popover right-0 w-[min(90vw,360px)]">
            <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3"><h2 className="text-xs font-bold text-slate-800">Notifications</h2><button className="text-[10px] text-slate-500 hover:text-slate-900" onClick={toggleNotifications} type="button">Close</button></div>
            {notificationsLoading ? <p className="p-4 text-xs text-slate-500">Loading recent events…</p>
              : notificationsError ? <p className="p-4 text-xs text-rose-600" role="alert">{notificationsError}</p>
                : <div className="max-h-[65vh] overflow-y-auto p-2">
                  {notifications?.inFlight > 0 && <button className="admin-popover-item" onClick={() => navigateToNotification("/admin/transactions")} type="button">
                    <span className="block text-xs font-semibold text-amber-700">{notifications.inFlight} transaction{notifications.inFlight === 1 ? "" : "s"} processing</span><span className="mt-0.5 block text-[10px] text-slate-500">Currently in progress on this backend instance</span>
                  </button>}
                  {notifications?.failed.map((item) => <button className="admin-popover-item" key={`${item.id}-${item.timestamp}`} onClick={() => navigateToNotification("/admin/transactions")} type="button">
                    <span className="block text-xs font-semibold text-rose-700">Failed transaction · {item.id}</span><span className="mt-0.5 block truncate text-[10px] text-slate-500">{item.reason || item.type} · {new Date(item.timestamp).toLocaleString()}</span>
                  </button>)}
                  {notifications?.audit.map((item) => <button className="admin-popover-item" key={item.id} onClick={() => navigateToNotification("/admin/audit-logs", item.action)} type="button">
                    <span className="block text-xs font-semibold text-slate-800">{item.action}</span><span className="mt-0.5 block truncate text-[10px] text-slate-500">{item.actor} · {item.description}</span>
                  </button>)}
                  {notifications && notifications.inFlight === 0 && notifications.failed.length === 0 && notifications.audit.length === 0 && <p className="p-3 text-xs text-slate-500">No recent notifications.</p>}
                  {notifications && <button className="m-2 w-[calc(100%-1rem)] rounded-lg bg-slate-50 px-3 py-2 text-[10px] font-semibold text-slate-600 hover:bg-slate-100" onClick={() => navigateToNotification("/admin/audit-logs")} type="button">View audit log</button>}
                </div>}
          </div>}
        </div>
        <div className="relative border-l border-slate-200 pl-2 sm:pl-4" ref={profileMenuRef}>
          <button
            aria-expanded={profileMenuOpen}
            aria-haspopup="menu"
            aria-label={`Administrator menu for ${user.fullName}`}
            className="admin-profile-trigger"
            onClick={() => setProfileMenuOpen((open) => !open)}
            ref={profileMenuButtonRef}
            type="button"
          >
            <span aria-hidden="true" className="admin-profile-avatar">{initials(user.fullName)}</span>
            <span className="hidden text-right sm:block">
              <span className="block max-w-36 truncate text-xs font-semibold">{user.fullName}</span>
              <span className="mt-0.5 block text-[10px] opacity-70">Administrator</span>
            </span>
            <ChevronDown aria-hidden="true" className={`admin-profile-chevron ${profileMenuOpen ? "admin-profile-chevron-open" : ""}`} size={14} />
          </button>
          {profileMenuOpen && (
            <div className="admin-popover admin-profile-menu right-0 w-[min(90vw,280px)] p-2" role="menu">
              <div className="admin-profile-menu-summary">
                <span aria-hidden="true" className="admin-profile-avatar admin-profile-avatar-large">{initials(user.fullName)}</span>
                <span className="min-w-0">
                  <span className="block truncate text-xs font-bold">{user.fullName}</span>
                  <span className="mt-1 block truncate text-[10px] opacity-70">{user.email}</span>
                  <span className="admin-profile-role"><ShieldCheck aria-hidden="true" size={12} /> Administrator account</span>
                </span>
              </div>
              <div className="admin-profile-menu-actions">
                <Link
                  className="admin-profile-menu-item"
                  onClick={() => setProfileMenuOpen(false)}
                  role="menuitem"
                  to="/admin/settings"
                >
                  <Settings aria-hidden="true" size={15} /> Profile &amp; security
                </Link>
                <button
                  className="admin-profile-menu-item admin-profile-signout"
                  onClick={() => { setProfileMenuOpen(false); onSignOut(); }}
                  role="menuitem"
                  type="button"
                >
                  <LogOut aria-hidden="true" size={15} /> Sign out
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}

function MetricCard({ title, value, note, icon: Icon, change, unavailable = false }) {
  return (
    <article className="admin-card p-5 sm:p-6">
      <div className="flex items-start justify-between gap-3">
        <span className="text-xs font-medium text-slate-500">{title}</span>
        <span className="grid h-9 w-9 place-items-center rounded-xl bg-slate-50 text-slate-500">
          <Icon size={17} strokeWidth={1.8} />
        </span>
      </div>
      <p className={`mt-4 text-[25px] font-bold tracking-tight ${unavailable ? "text-slate-400" : "text-slate-900"}`}>
        {value}
      </p>
      <div className="mt-2 flex min-h-5 items-center gap-1.5 text-[10px]">
        {change && (
          <span className={`inline-flex items-center gap-0.5 font-semibold ${change.positive ? "text-emerald-700" : "text-rose-600"}`}>
            {change.positive ? <ArrowUpRight size={12} /> : <ArrowDownRight size={12} />}
            {change.value}
          </span>
        )}
        <span className="text-slate-400">{note}</span>
      </div>
    </article>
  );
}

function ChartTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-xl border border-slate-100 bg-white px-3 py-2.5 shadow-lg">
      <p className="text-[10px] font-medium text-slate-400">{label}</p>
      <p className="mt-1 text-xs font-bold text-slate-800">{number.format(payload[0].value)} transactions</p>
      <p className="mt-0.5 text-[10px] text-slate-500">{formatCurrency(payload[0].payload.volume)} volume</p>
    </div>
  );
}

function DashboardOverview({ user }) {
  const [data, setData] = useState(null);
  const [pendingTransactions, setPendingTransactions] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    getAdminDashboard()
      .then((result) => {
        if (active) setData(result);
      })
      .catch((requestError) => {
        if (active) setError(requestError.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    let active = true;
    const refreshInFlightCount = () => {
      getAdminInFlightTransactionCount()
        .then((count) => { if (active) setPendingTransactions(count); })
        .catch((requestError) => { if (active) setError(requestError.message); });
    };
    refreshInFlightCount();
    const intervalId = window.setInterval(refreshInFlightCount, 1000);
    return () => {
      active = false;
      window.clearInterval(intervalId);
    };
  }, []);

  const successFailure = useMemo(() => {
    if (!data) return [];
    return [
      { name: "Successful", value: data.successfulTransactions, color: "#0d9b72" },
      { name: "Failed", value: data.failedTransactions, color: "#e47772" },
    ].filter((item) => item.value > 0);
  }, [data]);

  function exportTransactions() {
    const records = data?.recentTransactions || [];
    const headers = ["Transaction ID", "Type", "Sender", "Receiver", "Amount", "Timestamp", "Status"];
    const rows = records.map((item) => [
      item.transactionId,
      item.type,
      item.sender || "",
      item.receiver || "",
      item.amount,
      item.createdAt,
      item.status,
    ]);
    const csv = [headers, ...rows]
      .map((row) => row.map((field) => `"${String(field ?? "").replaceAll('"', '""')}"`).join(","))
      .join("\r\n");
    const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
    const link = document.createElement("a");
    link.href = url;
    link.download = "bankflow-recent-transactions.csv";
    link.click();
    URL.revokeObjectURL(url);
  }

  if (loading) {
    return <div className="admin-card flex min-h-64 items-center justify-center text-sm text-slate-500">Loading live banking metrics...</div>;
  }

  if (error) {
    return (
      <div className="admin-card p-8">
        <p className="text-sm font-semibold text-rose-700">Dashboard data is unavailable</p>
        <p className="mt-2 max-w-xl text-sm leading-6 text-slate-500">{error}</p>
        <p className="mt-3 text-xs leading-5 text-slate-400">
          No sample figures are shown. Configure the admin API and backend URL to view live data.
        </p>
        <button className="admin-secondary-button mt-5" onClick={() => window.location.reload()} type="button">Retry</button>
      </div>
    );
  }

  const metrics = [
    { title: "Registered users", value: number.format(data.totalUsers), note: "All customer profiles", icon: Users },
    { title: "Bank accounts", value: number.format(data.totalAccounts), note: "Across all customers", icon: WalletCards },
    { title: "Total transactions", value: number.format(data.totalTransactions), note: `${number.format(data.successfulTransactions)} successful`, icon: Activity },
    { title: "Transaction volume", value: formatCurrency(data.transactionVolume), note: "Successful transaction value", icon: Banknote },
    { title: "Active users", value: data.activeUsers == null ? "Not tracked" : number.format(data.activeUsers), note: data.activeUsers == null ? "Not available" : "Enabled, not suspended", icon: Users, unavailable: data.activeUsers == null },
    { title: "Pending transactions", value: pendingTransactions == null ? number.format(data.pendingTransactions || 0) : number.format(pendingTransactions), note: "Currently being processed", icon: Clock3 },
  ];

  return (
    <div className="admin-dashboard space-y-6">
      <section className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <p className="text-xs font-medium text-slate-500">Welcome back, {user.fullName.split(" ")[0]}</p>
          <h2 className="mt-1 text-[25px] font-bold tracking-tight text-slate-900">Banking overview</h2>
          <p className="mt-1.5 text-xs text-slate-500">Live operational metrics from the banking platform.</p>
        </div>
        <button className="admin-secondary-button" onClick={exportTransactions} type="button">
          <Download size={15} /> Export recent transactions
        </button>
      </section>

      <section aria-label="Banking metrics" className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {metrics.map((metric) => <MetricCard key={metric.title} {...metric} />)}
      </section>

      <section className="grid gap-5 xl:grid-cols-[1.65fr_1fr]">
        <article className="admin-card p-5 sm:p-6">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h3 className="text-sm font-bold text-slate-900">Transaction activity</h3>
              <p className="mt-1 text-[11px] text-slate-500">Daily transaction count and processed volume</p>
            </div>
            <span className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-[10px] font-semibold text-slate-600">Last 7 days</span>
          </div>
          <div className="mt-6 h-[250px]">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={data.transactionOverview} margin={{ top: 8, right: 6, left: -20, bottom: 0 }}>
                <defs>
                  <linearGradient id="transactionFill" x1="0" x2="0" y1="0" y2="1">
                    <stop offset="0%" stopColor="#0d9b72" stopOpacity={0.18} />
                    <stop offset="100%" stopColor="#0d9b72" stopOpacity={0.01} />
                  </linearGradient>
                </defs>
                <CartesianGrid stroke="#eef1f5" strokeDasharray="3 5" vertical={false} />
                <XAxis axisLine={false} dataKey="date" tickFormatter={formatDate} tickLine={false} tick={{ fill: "#98a2b3", fontSize: 10 }} />
                <YAxis allowDecimals={false} axisLine={false} tickLine={false} tick={{ fill: "#98a2b3", fontSize: 10 }} />
                <Tooltip content={<ChartTooltip />} />
                <Area dataKey="transactionCount" fill="url(#transactionFill)" name="Transactions" stroke="#0d9b72" strokeWidth={2.5} type="monotone" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </article>

        <article className="admin-card p-5 sm:p-6">
          <h3 className="text-sm font-bold text-slate-900">Transaction outcomes</h3>
          <p className="mt-1 text-[11px] text-slate-500">Successful and failed recorded transactions</p>
          <div className="relative mt-3 h-[185px]">
            {successFailure.length ? (
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={successFailure} dataKey="value" innerRadius={56} outerRadius={78} paddingAngle={4} stroke="none">
                    {successFailure.map((entry) => <Cell fill={entry.color} key={entry.name} />)}
                  </Pie>
                  <Tooltip formatter={(value, name) => [number.format(value), name]} />
                </PieChart>
              </ResponsiveContainer>
            ) : <div className="grid h-full place-items-center text-xs text-slate-400">No transaction outcomes recorded</div>}
            <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center">
              <span className="text-2xl font-bold text-slate-900">{number.format(data.totalTransactions)}</span>
              <span className="mt-0.5 text-[10px] text-slate-400">total recorded</span>
            </div>
          </div>
          <div className="mt-2 space-y-3">
            {[
              ["Successful", data.successfulTransactions, "#0d9b72"],
              ["Failed", data.failedTransactions, "#e47772"],
            ].map(([label, count, color]) => (
              <div className="flex items-center justify-between" key={label}>
                <span className="flex items-center gap-2 text-[11px] text-slate-500"><span className="h-2 w-2 rounded-full" style={{ backgroundColor: color }} />{label}</span>
                <span className="text-xs font-semibold text-slate-800">{number.format(count)}</span>
              </div>
            ))}
          </div>
        </article>
      </section>

      <section className="grid gap-5 xl:grid-cols-[1.6fr_1fr]">
        <article className="admin-card overflow-hidden">
          <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4 sm:px-6">
            <div>
              <h3 className="text-sm font-bold text-slate-900">Recent transactions</h3>
              <p className="mt-1 text-[10px] text-slate-500">Latest successful activity</p>
            </div>
            <Link className="text-[11px] font-semibold text-emerald-700 hover:text-emerald-800" to="/admin/transactions">View all</Link>
          </div>
          <div className="overflow-x-auto">
            <table className="admin-table min-w-[650px]">
              <thead><tr><th>Transaction</th><th>Type</th><th>Customer</th><th>Amount</th><th>Status</th></tr></thead>
              <tbody>
                {data.recentTransactions.length ? data.recentTransactions.map((transaction) => (
                  <tr key={transaction.transactionId}>
                    <td><span className="font-semibold text-slate-800">{transaction.transactionId}</span><span className="mt-1 block text-[10px] text-slate-400">{formatDate(transaction.createdAt)}</span></td>
                    <td>{transaction.type}</td>
                    <td>{transaction.sender || transaction.receiver || "—"}</td>
                    <td className="font-semibold text-slate-800">{formatCurrency(transaction.amount)}</td>
                    <td><span className="admin-status-success">{transaction.status}</span></td>
                  </tr>
                )) : <tr><td className="py-9 text-center text-slate-400" colSpan="5">No transactions recorded yet.</td></tr>}
              </tbody>
            </table>
          </div>
        </article>

        <article className="admin-card overflow-hidden">
          <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
            <div>
              <h3 className="text-sm font-bold text-slate-900">New customers</h3>
              <p className="mt-1 text-[10px] text-slate-500">Latest registrations</p>
            </div>
            <Link className="text-[11px] font-semibold text-emerald-700 hover:text-emerald-800" to="/admin/users">View all</Link>
          </div>
          <div className="divide-y divide-slate-100">
            {data.recentUsers.length ? data.recentUsers.map((customer) => (
              <div className="flex items-center gap-3 px-5 py-3.5" key={customer.id}>
                <span className="grid h-9 w-9 shrink-0 place-items-center rounded-full bg-slate-100 text-[10px] font-bold text-slate-600">{initials(customer.fullName)}</span>
                <span className="min-w-0 flex-1">
                  <span className="block truncate text-xs font-semibold text-slate-800">{customer.fullName}</span>
                  <span className="mt-1 block truncate text-[10px] text-slate-400">{customer.email}</span>
                </span>
                <span className="shrink-0 text-[10px] text-slate-400">{formatDate(customer.registeredAt)}</span>
              </div>
            )) : <p className="px-5 py-8 text-center text-xs text-slate-400">No customers registered yet.</p>}
          </div>
        </article>
      </section>
    </div>
  );
}

export function AdminRoute() {
  const { theme, toggleTheme } = useTheme();
  const [user, setUser] = useState(null);
  const [checking, setChecking] = useState(true);
  const [error, setError] = useState("");
  const [switchingAccount, setSwitchingAccount] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();

  useEffect(() => {
    let active = true;
    getCurrentUser()
      .then((currentUser) => {
        if (!active) return;
        if (!currentUser) {
          navigate("/admin/login", { replace: true, state: { from: location.pathname } });
        } else if (currentUser.role !== "ADMIN") {
          setError("This signed-in account does not have administrator access.");
        } else {
          setUser(currentUser);
        }
      })
      .catch((sessionError) => {
        if (active) setError(sessionError.message);
      })
      .finally(() => {
        if (active) setChecking(false);
      });
    return () => {
      active = false;
    };
  }, [location.pathname, navigate]);

  async function switchAccount() {
    setSwitchingAccount(true);
    try {
      await signOut();
      navigate("/admin/login", { replace: true });
    } catch (signOutError) {
      setError(signOutError instanceof Error ? signOutError.message : "Could not sign out.");
      setSwitchingAccount(false);
    }
  }

  if (checking) return <div className="admin-gate">Verifying administrator session…</div>;
  if (error) {
    return (
      <main className="admin-gate">
        <section className="admin-card max-w-lg p-8 text-center">
          <ShieldCheck className="mx-auto text-rose-600" size={30} />
          <h1 className="mt-4 text-lg font-bold text-slate-900">Admin access unavailable</h1>
          <p className="mt-2 text-sm leading-6 text-slate-500">{error}</p>
          <p className="mt-3 text-xs leading-5 text-slate-500">
            Sign-in is shared across tabs in this browser. Switching accounts here will also sign out the other tabs.
          </p>
          <button
            className="admin-primary-button mx-auto mt-5"
            disabled={switchingAccount}
            onClick={switchAccount}
            type="button"
          >
            {switchingAccount ? "Opening sign-in..." : "Sign out and sign in as admin"}
          </button>
          <Link className="admin-secondary-button mx-auto mt-5" to="/">Return to BankFlow</Link>
        </section>
      </main>
    );
  }
  if (!user) return null;

  async function handleSignOut() {
    try {
      await signOut();
      navigate("/", { replace: true });
    } catch (signOutError) {
      setError(signOutError.message);
    }
  }

  return (
    <div className="admin-layout">
      <Sidebar mobileOpen={mobileOpen} onClose={() => setMobileOpen(false)} user={user} />
      <div className="admin-main">
        <Header
          onMenuClick={() => setMobileOpen(true)}
          onSignOut={handleSignOut}
          onToggleTheme={toggleTheme}
          theme={theme}
          user={user}
        />
        <main className="admin-content">
          <Routes>
            <Route element={<DashboardOverview user={user} />} index />
            <Route element={<UsersPage />} path="users" />
            <Route element={<AccountsPage />} path="accounts" />
            <Route element={<AccountApplicationsPage />} path="account-applications" />
            <Route element={<ClosureRequestsPage />} path="closure-requests" />
            <Route element={<TransactionsPage />} path="transactions" />
            <Route element={<AnalyticsPage />} path="analytics" />
            <Route element={<AuditLogsPage />} path="audit-logs" />
            <Route element={<SettingsPage />} path="settings" />
            <Route element={<p className="admin-card p-6 text-sm text-slate-500">Admin page not found.</p>} path="*" />
          </Routes>
        </main>
        <footer className="admin-footer">
          <div className="admin-footer-inner">
            <p>© {new Date().getFullYear()} BankFlow <span className="mx-1.5 text-slate-300">·</span> Admin Console</p>
            <p className="flex items-center gap-1.5">
              <ShieldCheck aria-hidden="true" className="text-emerald-600" size={14} />
              Protected banking operations
            </p>
          </div>
        </footer>
      </div>
    </div>
  );
}
