import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { Download, Eye, LockKeyhole, RefreshCw, Search, ShieldCheck, UnlockKeyhole } from "lucide-react";
import {
  Bar, BarChart, CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from "recharts";
import {
  changeAdminPassword,
  getAdminAccounts,
  getAdminAccountTransactions,
  getAdminAccountApplication,
  getAdminAccountApplications,
  getAdminClosureRequest,
  getAdminClosureRequests,
  getAdminAnalytics,
  getAdminAuditLogs,
  getAdminProfile,
  getAdminTransactions,
  getAdminUser,
  getAdminUsers,
  approveAdminAccountApplication,
  approveAdminClosureRequest,
  rejectAdminAccountApplication,
  rejectAdminClosureRequest,
  updateAdminApplicationReview,
  updateAdminAccountStatus,
  updateAdminUserStatus,
} from "./adminApi.js";

const money = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 2 });
const dateTime = (value) => value ? new Date(value).toLocaleString() : "—";
const dateOnly = (value) => value ? new Date(value).toLocaleDateString() : "—";

function PageFrame({ title, description, children }) {
  return <section className="space-y-5"><div><h2 className="text-xl font-bold text-slate-900">{title}</h2><p className="mt-1 text-xs text-slate-500">{description}</p></div>{children}</section>;
}

function DataTable({ title, description, load, columns, filterOptions, dateFilters = false, actions, renderDetails }) {
  const [searchParams] = useSearchParams();
  const routeSearch = searchParams.get("search") || "";
  const [search, setSearch] = useState(routeSearch);
  const [filter, setFilter] = useState("");
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [page, setPage] = useState(0);
  const [refresh, setRefresh] = useState(0);
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [selected, setSelected] = useState(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    setSearch(routeSearch);
    setPage(0);
  }, [routeSearch]);

  useEffect(() => {
    let active = true;
    setLoading(true);
    const selectedFilter = filterOptions?.find((option) => option.value === filter);
    load({
      search: search || undefined,
      status: selectedFilter?.kind === "type" ? undefined : filter || undefined,
      type: selectedFilter?.kind === "type" ? filter : undefined,
      from: from || undefined,
      to: to || undefined,
      page,
      size: 10,
    })
      .then((data) => { if (active) { setResult(data); setError(""); } })
      .catch((requestError) => { if (active) setError(requestError.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [filter, from, load, page, refresh, search, to]);

  const rows = result?.content || [];
  const totalPages = result?.totalPages || 0;
  async function performAction(item) {
    if (!actions || busy) return;
    setBusy(true);
    try {
      await actions.run(item);
      setRefresh((value) => value + 1);
    } catch (actionError) {
      setError(actionError.message);
    } finally {
      setBusy(false);
    }
  }

  function closeDetails() {
    setSelected(null);
    setRefresh((value) => value + 1);
  }

  return (
    <PageFrame title={title} description={description}>
      <div className="admin-card overflow-hidden">
        <div className="flex flex-col gap-3 border-b border-slate-100 p-4 lg:flex-row lg:items-center lg:justify-between">
          <label className="flex h-10 items-center gap-2 rounded-lg border border-slate-200 px-3 text-slate-400 lg:w-72">
            <Search size={15} /><input className="w-full text-xs text-slate-700 outline-none" onChange={(event) => { setSearch(event.target.value); setPage(0); }} placeholder="Search records..." value={search} />
          </label>
          <div className="flex flex-wrap gap-2">
            {filterOptions?.length > 0 && <select className="admin-filter" onChange={(event) => { setFilter(event.target.value); setPage(0); }} value={filter}><option value="">All {title.toLowerCase()}</option>{filterOptions.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}</select>}
            {dateFilters && <><input aria-label="From date" className="admin-filter" onChange={(event) => { setFrom(event.target.value); setPage(0); }} type="date" value={from} /><input aria-label="To date" className="admin-filter" onChange={(event) => { setTo(event.target.value); setPage(0); }} type="date" value={to} /></>}
            <button aria-label="Refresh" className="admin-secondary-button" onClick={() => setRefresh((value) => value + 1)} type="button"><RefreshCw size={14} /></button>
          </div>
        </div>
        {error && <p className="m-4 rounded-lg bg-rose-50 px-3 py-2 text-xs text-rose-700" role="alert">{error}</p>}
        <div className="overflow-x-auto">
          <table className="admin-table min-w-[700px]">
            <thead><tr>{columns.map((column) => <th key={column.label}>{column.label}</th>)}{(actions || renderDetails) && <th>Actions</th>}</tr></thead>
            <tbody>
              {loading ? <tr><td className="py-12 text-center text-slate-400" colSpan={columns.length + 1}>Loading records…</td></tr>
                : rows.length ? rows.map((item) => <tr key={item.id}>
                  {columns.map((column) => <td key={column.label}>{column.render(item)}</td>)}
                  {(actions || renderDetails) && <td><div className="flex items-center gap-2">
                    {renderDetails && <button className="admin-action-button" onClick={() => setSelected(item)} type="button"><Eye size={14} /> View</button>}
                    {actions && <button className="admin-action-button" disabled={busy} onClick={() => performAction(item)} type="button">{actions.label(item)}</button>}
                  </div></td>}
                </tr>) : <tr><td className="py-12 text-center text-slate-400" colSpan={columns.length + 1}>No matching records.</td></tr>}
            </tbody>
          </table>
        </div>
        <div className="flex items-center justify-between border-t border-slate-100 px-4 py-3 text-[11px] text-slate-500">
          <span>{numberText(result?.totalElements || 0)} records</span>
          <div className="flex items-center gap-2"><button className="admin-action-button" disabled={page === 0 || loading} onClick={() => setPage((value) => value - 1)} type="button">Previous</button><span>Page {page + 1} of {Math.max(totalPages, 1)}</span><button className="admin-action-button" disabled={page + 1 >= totalPages || loading} onClick={() => setPage((value) => value + 1)} type="button">Next</button></div>
        </div>
      </div>
      {selected && renderDetails && <div className="fixed inset-0 z-50 grid place-items-center bg-slate-950/40 p-4" onMouseDown={(event) => { if (event.target === event.currentTarget) closeDetails(); }}>
        <div className="admin-card max-h-[85vh] w-full max-w-3xl overflow-auto p-5 sm:p-7">
          <div className="flex items-center justify-between"><h3 className="font-bold text-slate-900">Record details</h3><button className="admin-action-button" onClick={closeDetails} type="button">Close</button></div>
          {renderDetails(selected, closeDetails)}
        </div>
      </div>}
    </PageFrame>
  );
}

const numberText = (value) => new Intl.NumberFormat().format(value);

function UserDetails({ user }) {
  const [details, setDetails] = useState(null);
  const [error, setError] = useState("");
  useEffect(() => { getAdminUser(user.id).then(setDetails).catch((requestError) => setError(requestError.message)); }, [user.id]);
  if (error) return <p className="mt-4 text-sm text-rose-600">{error}</p>;
  if (!details) return <p className="mt-4 text-sm text-slate-500">Loading linked accounts and activity…</p>;
  return <div className="mt-5 space-y-5 text-xs">
    <p>{details.user.fullName} · {details.user.email} · {details.user.status} · Registered {dateOnly(details.user.registeredAt)}</p>
    <div><h4 className="font-bold">Linked accounts</h4><div className="mt-2 space-y-2">{details.accounts.map((account) => <p className="rounded-lg bg-slate-50 p-3" key={account.id}>{account.accountNumber} · {account.type} · {money.format(account.balance)} · {account.status}</p>)}</div></div>
    <div><h4 className="font-bold">Transactions</h4><div className="mt-2 space-y-2">{details.transactions.map((transaction) => <p className="rounded-lg bg-slate-50 p-3" key={`${transaction.id}-${transaction.timestamp}`}>{transaction.id} · {transaction.type} · {money.format(transaction.amount)} · {transaction.status} · {dateTime(transaction.timestamp)}</p>)}</div></div>
  </div>;
}

export function UsersPage() {
  return <DataTable title="Users" description="Search, review and suspend customer accounts." load={getAdminUsers}
    filterOptions={[{ value: "ACTIVE", label: "Active" }, { value: "SUSPENDED", label: "Suspended" }]}
    columns={[
      { label: "Customer", render: (item) => <><b>{item.fullName}</b><span className="block text-[10px] text-slate-400">{item.email}</span></> },
      { label: "User ID", render: (item) => item.id },
      { label: "Role", render: (item) => item.role },
      { label: "Accounts", render: (item) => item.accounts },
      { label: "Registered", render: (item) => dateOnly(item.registeredAt) },
      { label: "Status", render: (item) => <span className={item.status === "ACTIVE" ? "admin-status-success" : "admin-status-failed"}>{item.status}</span> },
    ]}
    actions={{ label: (item) => item.status === "ACTIVE" ? <><LockKeyhole size={13} /> Suspend</> : <><UnlockKeyhole size={13} /> Activate</>, run: (item) => updateAdminUserStatus(item.id, item.status !== "ACTIVE") }}
    renderDetails={(item) => <UserDetails user={item} />}
  />;
}

export function AccountsPage() {
  const [transactions, setTransactions] = useState(null);
  return <DataTable title="Accounts" description="Review balances, account types and account status." load={getAdminAccounts}
    filterOptions={[{ value: "ACTIVE", label: "Active" }, { value: "BLOCKED", label: "Frozen" }, { value: "SAVINGS", label: "Savings", kind: "type" }, { value: "CURRENT", label: "Current", kind: "type" }]}
    columns={[
      { label: "Account", render: (item) => <><b>{item.accountNumber}</b><span className="block text-[10px] text-slate-400">ID {item.id}</span></> },
      { label: "Holder", render: (item) => <>{item.holder}<span className="block text-[10px] text-slate-400">{item.email}</span></> },
      { label: "Type", render: (item) => item.type },
      { label: "Balance", render: (item) => money.format(item.balance) },
      { label: "Status", render: (item) => item.status },
      { label: "Opened", render: (item) => dateOnly(item.openedAt) },
    ]}
    actions={{ label: (item) => item.status === "BLOCKED" ? <><UnlockKeyhole size={13} /> Unfreeze</> : <><LockKeyhole size={13} /> Freeze</>, run: (item) => updateAdminAccountStatus(item.id, item.status === "BLOCKED" ? "ACTIVE" : "BLOCKED") }}
    renderDetails={(item) => <AccountTransactions account={item} />}
  />;
}

function AccountTransactions({ account }) {
  const [rows, setRows] = useState(null);
  const [error, setError] = useState("");
  useEffect(() => { getAdminAccountTransactions(account.id).then(setRows).catch((requestError) => setError(requestError.message)); }, [account.id]);
  return <div className="mt-4"><h4 className="font-semibold">{account.accountNumber} transaction history</h4>{error ? <p className="mt-2 text-rose-600">{error}</p> : rows ? rows.map((row) => <p className="mt-2 rounded-lg bg-slate-50 p-3" key={`${row.id}-${row.timestamp}`}>{row.type} · {money.format(row.amount)} · {row.status} · {dateTime(row.timestamp)}</p>) : <p className="mt-2 text-slate-500">Loading…</p>}</div>;
}

function AccountApplicationDetails({ application, onComplete }) {
  const [details, setDetails] = useState(null);
  const [rejectionReason, setRejectionReason] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  useEffect(() => { getAdminAccountApplication(application.id).then(setDetails).catch((requestError) => setError(requestError.message)); }, [application.id]);
  async function runAction(operation, keepOpen = false) {
    setError("");
    setBusy(true);
    try { await operation(); if (!keepOpen) onComplete(); }
    catch (requestError) { setError(requestError.message); }
    finally { setBusy(false); }
  }
  if (error && !details) return <p className="mt-4 text-sm text-rose-600" role="alert">{error}</p>;
  if (!details) return <p className="mt-4 text-sm text-slate-500">Loading application and KYC details…</p>;
  return <div className="mt-5 space-y-5 text-xs">
    <dl className="grid gap-3 sm:grid-cols-2">
      <div><dt className="text-slate-400">Applicant</dt><dd className="mt-1 font-semibold">{details.fullName} · {details.email} · ID {details.applicantId}</dd></div>
      <div><dt className="text-slate-400">Application</dt><dd className="mt-1 font-semibold">#{details.id} · {details.status.replaceAll("_", " ")} · {details.accountType}</dd></div>
      <div><dt className="text-slate-400">Submitted</dt><dd className="mt-1">{dateTime(details.submittedAt)}</dd></div>
      <div><dt className="text-slate-400">Date of birth / phone</dt><dd className="mt-1">{details.dateOfBirth} · {details.phoneNumber}</dd></div>
      <div><dt className="text-slate-400">Occupation / annual income</dt><dd className="mt-1">{details.occupation} · {money.format(details.annualIncome)}</dd></div>
      <div><dt className="text-slate-400">Address</dt><dd className="mt-1">{details.residentialAddress}</dd></div>
    </dl>
    <details className="rounded-lg border border-amber-200 bg-amber-50 p-3">
      <summary className="cursor-pointer font-semibold text-amber-900">Review sensitive KYC information</summary>
      <dl className="mt-3 grid gap-2 sm:grid-cols-2"><div><dt className="text-amber-800">PAN</dt><dd className="mt-1 font-mono">{details.panNumber}</dd></div><div><dt className="text-amber-800">Aadhaar</dt><dd className="mt-1 font-mono">{details.aadhaarNumber}</dd></div></dl>
    </details>
    {details.rejectionReason && <p className="rounded-lg bg-rose-50 p-3 text-rose-700">Rejection reason: {details.rejectionReason}</p>}
    <div><h4 className="font-bold">Application history</h4>{details.history.map((entry, index) => <p className="mt-2 rounded-lg bg-slate-50 p-3" key={`${entry.status}-${entry.changedAt}-${index}`}>{entry.status.replaceAll("_", " ")} · {entry.actorEmail || "System"} · {dateTime(entry.changedAt)}{entry.note ? ` · ${entry.note}` : ""}</p>)}</div>
    {error && <p className="text-rose-600" role="alert">{error}</p>}
    {details.status === "PENDING" && <button className="admin-primary-button" disabled={busy} onClick={() => runAction(async () => { setDetails(await updateAdminApplicationReview(details.id)); }, true)} type="button">{busy ? "Updating…" : "Mark under review"}</button>}
    {details.status === "UNDER_REVIEW" && <div className="flex flex-wrap items-end gap-3">
      <button className="admin-primary-button" disabled={busy} onClick={() => { if (window.confirm("Approve this application and create an active bank account?")) runAction(() => approveAdminAccountApplication(details.id)); }} type="button">{busy ? "Processing…" : "Approve application"}</button>
      <label className="min-w-56 flex-1 text-xs font-medium text-slate-600">Rejection reason<input className="admin-text-input" maxLength={500} onChange={(event) => setRejectionReason(event.target.value)} required value={rejectionReason} /></label>
      <button className="admin-action-button text-rose-700" disabled={busy || !rejectionReason.trim()} onClick={() => runAction(() => rejectAdminAccountApplication(details.id, rejectionReason.trim()))} type="button">Reject</button>
    </div>}
  </div>;
}

function ClosureRequestDetails({ request, onComplete }) {
  const [details, setDetails] = useState(null);
  const [rejectionReason, setRejectionReason] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  useEffect(() => { getAdminClosureRequest(request.id).then(setDetails).catch((requestError) => setError(requestError.message)); }, [request.id]);
  async function runAction(operation) {
    setError("");
    setBusy(true);
    try { await operation(); onComplete(); }
    catch (requestError) { setError(requestError.message); }
    finally { setBusy(false); }
  }
  if (error && !details) return <p className="mt-4 text-sm text-rose-600" role="alert">{error}</p>;
  if (!details) return <p className="mt-4 text-sm text-slate-500">Loading closure request…</p>;
  return <div className="mt-5 space-y-4 text-xs">
    <dl className="grid gap-3 sm:grid-cols-2"><div><dt className="text-slate-400">Request</dt><dd className="mt-1 font-semibold">#{details.id} · {details.status}</dd></div><div><dt className="text-slate-400">Account</dt><dd className="mt-1 font-semibold">{details.accountNumber} · #{details.accountId}</dd></div><div><dt className="text-slate-400">Holder / balance</dt><dd className="mt-1">{details.accountHolder} · {money.format(details.balance)}</dd></div><div><dt className="text-slate-400">Requested</dt><dd className="mt-1">{dateTime(details.requestedAt)}</dd></div></dl>
    <p className="rounded-lg bg-slate-50 p-3"><b>Reason:</b> {details.reason}</p>
    {details.rejectionReason && <p className="rounded-lg bg-rose-50 p-3 text-rose-700">Rejection reason: {details.rejectionReason}</p>}
    {error && <p className="text-rose-600" role="alert">{error}</p>}
    {details.status === "PENDING" && <div className="flex flex-wrap items-end gap-3">
      <button className="admin-primary-button" disabled={busy || Number(details.balance) !== 0} onClick={() => { if (window.confirm("Approve closure and permanently disable this account?")) runAction(() => approveAdminClosureRequest(details.id)); }} type="button">{busy ? "Processing…" : "Approve closure"}</button>
      <label className="min-w-56 flex-1 text-xs font-medium text-slate-600">Rejection reason<input className="admin-text-input" maxLength={500} onChange={(event) => setRejectionReason(event.target.value)} required value={rejectionReason} /></label>
      <button className="admin-action-button text-rose-700" disabled={busy || !rejectionReason.trim()} onClick={() => runAction(() => rejectAdminClosureRequest(details.id, rejectionReason.trim()))} type="button">Reject</button>
    </div>}
  </div>;
}

export function AccountApplicationsPage() {
  return <DataTable title="Account applications" description="Review customer KYC and approve or reject account applications." load={getAdminAccountApplications} dateFilters
    filterOptions={[{ value: "PENDING", label: "Pending" }, { value: "UNDER_REVIEW", label: "Under review" }, { value: "APPROVED", label: "Approved" }, { value: "REJECTED", label: "Rejected" }, { value: "CANCELLED", label: "Cancelled" }]}
    columns={[
      { label: "Applicant", render: (item) => <><b>{item.fullName}</b><span className="block text-[10px] text-slate-400">{item.email}</span></> },
      { label: "Application", render: (item) => `#${item.id}` },
      { label: "Type", render: (item) => item.accountType },
      { label: "Submitted", render: (item) => dateTime(item.submittedAt) },
      { label: "Status", render: (item) => <span className={item.status === "APPROVED" ? "admin-status-success" : item.status === "REJECTED" || item.status === "CANCELLED" ? "admin-status-failed" : "admin-status-pending"}>{item.status.replaceAll("_", " ")}</span> },
    ]}
    renderDetails={(item, onComplete) => <AccountApplicationDetails application={item} onComplete={onComplete} />}
  />;
}

export function ClosureRequestsPage() {
  return <DataTable title="Closure requests" description="Check account balances and process customer account closure requests." load={getAdminClosureRequests}
    filterOptions={[{ value: "PENDING", label: "Pending" }, { value: "APPROVED", label: "Approved" }, { value: "REJECTED", label: "Rejected" }]}
    columns={[
      { label: "Account holder", render: (item) => <><b>{item.accountHolder}</b><span className="block text-[10px] text-slate-400">{item.accountNumber}</span></> },
      { label: "Request", render: (item) => `#${item.id}` },
      { label: "Balance", render: (item) => money.format(item.balance) },
      { label: "Reason", render: (item) => item.reason },
      { label: "Requested", render: (item) => dateTime(item.requestedAt) },
      { label: "Status", render: (item) => <span className={item.status === "APPROVED" ? "admin-status-success" : item.status === "REJECTED" ? "admin-status-failed" : "admin-status-pending"}>{item.status}</span> },
    ]}
    renderDetails={(item, onComplete) => <ClosureRequestDetails request={item} onComplete={onComplete} />}
  />;
}

export function TransactionsPage() {
  const [searchParams] = useSearchParams();
  const routeSearch = searchParams.get("search") || "";
  const [search, setSearch] = useState(routeSearch);
  const [type, setType] = useState("");
  const [status, setStatus] = useState("");
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  useEffect(() => {
    setSearch(routeSearch);
    setPage(0);
  }, [routeSearch]);
  useEffect(() => { getAdminTransactions({ search: search || undefined, type: type || undefined, status: status || undefined, from: from || undefined, to: to || undefined, page, size: 10 }).then(setData).catch((requestError) => setError(requestError.message)); }, [search, type, status, from, to, page]);
  const rows = [...(data?.successful?.content || []), ...(data?.failed?.content || [])].sort((a, b) => new Date(b.timestamp) - new Date(a.timestamp));
  function exportRows() {
    const csv = [["ID", "Type", "Sender", "Receiver", "Amount", "Timestamp", "Status"], ...rows.map((row) => [row.id, row.type, row.sender || row.senderAccount || "", row.receiver || row.receiverAccount || "", row.amount, row.timestamp, row.status])]
      .map((row) => row.map((field) => `"${String(field ?? "").replaceAll('"', '""')}"`).join(",")).join("\r\n");
    const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
    const link = document.createElement("a"); link.href = url; link.download = "bankflow-transactions.csv"; link.click(); URL.revokeObjectURL(url);
  }
  return <PageFrame title="Transactions" description="Monitor successful and failed transaction attempts.">
    <div className="admin-card overflow-hidden">
      <div className="flex flex-wrap gap-2 border-b border-slate-100 p-4">
        <input className="admin-filter min-w-48" onChange={(event) => { setSearch(event.target.value); setPage(0); }} placeholder="Search ID, name or account" value={search} />
        <select className="admin-filter" onChange={(event) => { setType(event.target.value); setPage(0); }} value={type}><option value="">All types</option><option>DEPOSIT</option><option>WITHDRAWAL</option><option>TRANSFER</option></select>
        <select className="admin-filter" onChange={(event) => { setStatus(event.target.value); setPage(0); }} value={status}><option value="">All statuses</option><option value="SUCCESS">Successful</option><option value="FAILED">Failed</option></select>
        <input className="admin-filter" onChange={(event) => { setFrom(event.target.value); setPage(0); }} type="date" value={from} />
        <input className="admin-filter" onChange={(event) => { setTo(event.target.value); setPage(0); }} type="date" value={to} />
        <button className="admin-secondary-button" onClick={exportRows} type="button"><Download size={14} /> Export CSV</button>
      </div>
      {error && <p className="m-4 text-xs text-rose-600">{error}</p>}
      <div className="overflow-x-auto"><table className="admin-table min-w-[850px]"><thead><tr><th>Transaction</th><th>Type</th><th>Sender</th><th>Receiver</th><th>Amount</th><th>Time</th><th>Status</th></tr></thead><tbody>
        {rows.map((row) => <tr key={`${row.status}-${row.id}-${row.timestamp}`}><td>{row.id}</td><td>{row.type}</td><td>{row.sender || row.senderAccount || "—"}</td><td>{row.receiver || row.receiverAccount || "—"}</td><td>{row.amount == null ? "—" : money.format(row.amount)}</td><td>{dateTime(row.timestamp)}</td><td><span className={row.status === "SUCCESS" ? "admin-status-success" : "admin-status-failed"}>{row.status}</span></td></tr>)}
        {!rows.length && data && <tr><td className="py-10 text-center text-slate-400" colSpan="7">No transactions match these filters.</td></tr>}
      </tbody></table></div>
      <div className="flex items-center justify-between border-t border-slate-100 p-4 text-xs text-slate-500"><span>{numberText((data?.successful?.totalElements || 0) + (data?.failed?.totalElements || 0))} matching attempts</span><div className="flex gap-3"><button className="admin-action-button" disabled={!page} onClick={() => setPage((value) => value - 1)} type="button">Previous</button><span>Page {page + 1}</span><button className="admin-action-button" disabled={rows.length < 10} onClick={() => setPage((value) => value + 1)} type="button">Next</button></div></div>
    </div>
  </PageFrame>;
}

export function AnalyticsPage() {
  const [days, setDays] = useState(30);
  const [minimumTransactions, setMinimumTransactions] = useState("5");
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [customerSearch, setCustomerSearch] = useState("");
  const [customerMatches, setCustomerMatches] = useState([]);
  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [customerHistory, setCustomerHistory] = useState(null);
  const [customerLoading, setCustomerLoading] = useState(false);
  const [customerError, setCustomerError] = useState("");
  const threshold = Number(minimumTransactions);
  const validThreshold = Number.isInteger(threshold) && threshold >= 0;

  useEffect(() => {
    if (!validThreshold) {
      setData(null);
      return undefined;
    }
    let active = true;
    setData(null);
    setError("");
    getAdminAnalytics(days, threshold)
      .then((result) => { if (active) setData(result); })
      .catch((requestError) => { if (active) setError(requestError.message); });
    return () => { active = false; };
  }, [days, threshold, validThreshold]);

  async function searchCustomers(event) {
    event.preventDefault();
    const query = customerSearch.trim();
    if (!query) {
      setCustomerError("Enter a customer name or email to search.");
      setCustomerMatches([]);
      return;
    }
    setCustomerLoading(true);
    setCustomerError("");
    setSelectedCustomer(null);
    setCustomerHistory(null);
    try {
      const result = await getAdminUsers({ search: query, page: 0, size: 10 });
      setCustomerMatches(result.content || []);
    } catch (requestError) {
      setCustomerError(requestError.message);
    } finally {
      setCustomerLoading(false);
    }
  }

  async function loadCustomerHistory(customer) {
    setSelectedCustomer(customer);
    setCustomerHistory(null);
    setCustomerLoading(true);
    setCustomerError("");
    try {
      setCustomerHistory(await getAdminUser(customer.id));
    } catch (requestError) {
      setCustomerError(requestError.message);
    } finally {
      setCustomerLoading(false);
    }
  }

  return <PageFrame title="Analytics & reports" description="Transaction activity and customer reports from persisted banking data.">
    <div className="flex flex-wrap items-end justify-end gap-3">
      <label className="text-xs font-medium text-slate-600">
        Report period
        <select className="admin-filter mt-1 block" onChange={(event) => setDays(Number(event.target.value))} value={days}>
          <option value="7">Last 7 days</option><option value="30">Last 30 days</option><option value="90">Last 90 days</option>
        </select>
      </label>
      <label className="text-xs font-medium text-slate-600">
        Transaction threshold
        <input
          aria-label="Minimum transaction count"
          className="admin-text-input mt-1 block w-36"
          min="0"
          onChange={(event) => setMinimumTransactions(event.target.value)}
          step="1"
          type="number"
          value={minimumTransactions}
        />
      </label>
    </div>
    {!validThreshold && <p className="text-sm text-rose-600" role="alert">Enter a whole number of zero or more for the transaction threshold.</p>}
    {error && <p className="admin-card p-4 text-sm text-rose-600" role="alert">{error}</p>}
    {data && validThreshold && <>
      <div className="grid gap-5 lg:grid-cols-2">
        <article className="admin-card p-5">
          <h3 className="text-sm font-bold">Transactions and volume</h3>
          <div className="mt-4 h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.daily}>
                <CartesianGrid stroke="#eef1f5" />
                <XAxis dataKey="date" tickFormatter={dateOnly} />
                <YAxis />
                <Tooltip />
                <Legend />
                <Bar dataKey="transactions" fill="#0d9b72" name="Transactions" />
                <Bar dataKey="volume" fill="#8bbfaf" name="Volume (INR)" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </article>
        <article className="admin-card p-5">
          <h3 className="text-sm font-bold">Customer and account growth</h3>
          <div className="mt-4 h-72">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={data.daily}>
                <CartesianGrid stroke="#eef1f5" />
                <XAxis dataKey="date" tickFormatter={dateOnly} />
                <YAxis />
                <Tooltip />
                <Legend />
                <Line dataKey="newUsers" stroke="#3677df" name="New users" />
                <Line dataKey="newAccounts" stroke="#df9b36" name="New accounts" />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </article>
      </div>
      <div className="grid gap-5 lg:grid-cols-2">
      <article className="admin-card overflow-hidden">
        <div className="p-5"><h3 className="text-sm font-bold">Top 10 accounts by transaction volume</h3><p className="mt-1 text-xs text-slate-500">Ranks by total transaction amount and includes transfers for both accounts.</p></div>
        <div className="overflow-x-auto">
          <table className="admin-table min-w-[500px]">
            <thead><tr><th>Account</th><th>Holder</th><th>Transactions</th><th>Volume</th></tr></thead>
            <tbody>{data.topAccounts.length ? data.topAccounts.map((account) => (
              <tr key={account.accountId}><td>{account.accountNumber}</td><td>{account.holder}</td><td>{numberText(account.transactionCount)}</td><td>{money.format(account.transactionVolume)}</td></tr>
            )) : <tr><td className="py-8 text-center text-slate-400" colSpan="4">No account transactions recorded.</td></tr>}</tbody>
          </table>
        </div>
      </article>
      <article className="admin-card overflow-hidden">
        <div className="p-5"><h3 className="text-sm font-bold">Failed transactions by reason</h3><p className="mt-1 text-xs text-slate-500">Grouped by failure type and recorded reason.</p></div>
        <div className="overflow-x-auto">
          <table className="admin-table min-w-[500px]">
            <thead><tr><th>Reason</th><th>Description</th><th>Count</th></tr></thead>
            <tbody>{data.failuresByReason.length ? data.failuresByReason.map((failure) => (
              <tr key={`${failure.reason}-${failure.description}`}><td>{failure.reason}</td><td>{failure.description}</td><td>{numberText(failure.transactionCount)}</td></tr>
            )) : <tr><td className="py-8 text-center text-slate-400" colSpan="3">No failed transactions recorded.</td></tr>}</tbody>
          </table>
        </div>
      </article>
      <article className="admin-card p-5 lg:col-span-2">
        <h3 className="text-sm font-bold">Daily transaction amount by type</h3>
        <p className="mt-1 text-xs text-slate-500">Successful transaction amounts over the selected report period.</p>
        <div className="mt-4 h-72">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data.dailyAmountsByType}>
              <CartesianGrid stroke="#eef1f5" />
              <XAxis dataKey="date" tickFormatter={dateOnly} />
              <YAxis tickFormatter={(value) => money.format(value)} />
              <Tooltip formatter={(value) => money.format(Number(value))} labelFormatter={dateOnly} />
              <Legend />
              <Bar dataKey="depositAmount" fill="#0d9b72" name="Deposits" stackId="amount" />
              <Bar dataKey="withdrawalAmount" fill="#df9b36" name="Withdrawals" stackId="amount" />
              <Bar dataKey="transferAmount" fill="#3677df" name="Transfers" stackId="amount" />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </article>
      <article className="admin-card overflow-hidden lg:col-span-2">
        <div className="p-5"><h3 className="text-sm font-bold">Accounts with more than {data.minimumTransactions} transactions</h3><p className="mt-1 text-xs text-slate-500">Change the threshold above to update this report.</p></div>
        <div className="overflow-x-auto">
          <table className="admin-table min-w-[500px]">
            <thead><tr><th>Account</th><th>Holder</th><th>Transactions</th></tr></thead>
            <tbody>{data.accountsOverThreshold.length ? data.accountsOverThreshold.map((account) => (
              <tr key={account.accountId}><td>{account.accountNumber}</td><td>{account.holder}</td><td>{numberText(account.transactionCount)}</td></tr>
            )) : <tr><td className="py-8 text-center text-slate-400" colSpan="3">No accounts exceed this threshold.</td></tr>}</tbody>
          </table>
        </div>
      </article>
      <article className="admin-card p-5 lg:col-span-2">
        <h3 className="text-sm font-bold">Customer transaction history</h3>
        <p className="mt-1 text-xs text-slate-500">Search for a customer to review their complete successful and failed transaction history.</p>
        <form className="mt-4 flex flex-wrap gap-2" onSubmit={searchCustomers}>
          <input
            aria-label="Search customer by name or email"
            className="admin-text-input min-w-56 flex-1"
            onChange={(event) => setCustomerSearch(event.target.value)}
            placeholder="Customer name or email"
            value={customerSearch}
          />
          <button className="admin-primary-button" disabled={customerLoading} type="submit">{customerLoading ? "Loading…" : "Search customers"}</button>
        </form>
        {customerError && <p className="mt-3 text-sm text-rose-600" role="alert">{customerError}</p>}
        {customerMatches.length > 0 && <div className="mt-4 flex flex-wrap gap-2">
          {customerMatches.map((customer) => (
            <button
              className={`rounded-lg border px-3 py-2 text-left text-xs ${selectedCustomer?.id === customer.id ? "border-emerald-500 bg-emerald-50" : "border-slate-200 hover:bg-slate-50"}`}
              key={customer.id}
              onClick={() => loadCustomerHistory(customer)}
              type="button"
            >
              <span className="block font-semibold text-slate-800">{customer.fullName}</span>
              <span className="mt-0.5 block text-slate-500">{customer.email}</span>
            </button>
          ))}
        </div>}
        {customerHistory && <div className="mt-5 overflow-x-auto">
          <p className="mb-3 text-xs font-semibold text-slate-700">{customerHistory.user.fullName} · {customerHistory.user.email} · {customerHistory.transactions.length} records</p>
          <table className="admin-table min-w-[760px]">
            <thead><tr><th>Timestamp</th><th>Transaction</th><th>Type</th><th>Accounts</th><th>Amount</th><th>Status / reason</th></tr></thead>
            <tbody>{customerHistory.transactions.length ? customerHistory.transactions.map((transaction) => (
              <tr key={`${transaction.id}-${transaction.timestamp}`}>
                <td>{dateTime(transaction.timestamp)}</td><td>{transaction.id}</td><td>{transaction.type}</td>
                <td>{transaction.senderAccount || "—"} → {transaction.receiverAccount || "—"}</td>
                <td>{money.format(transaction.amount)}</td>
                <td>{transaction.status}{transaction.reason ? ` · ${transaction.reason}` : ""}</td>
              </tr>
            )) : <tr><td className="py-8 text-center text-slate-400" colSpan="6">No transactions recorded for this customer.</td></tr>}</tbody>
          </table>
        </div>}
      </article>
      </div>
    </>}
    {!data && !error && validThreshold && <div className="admin-card p-6 text-sm text-slate-500">Loading analytics…</div>}
  </PageFrame>;
}

export function AuditLogsPage() {
  return <DataTable title="Audit logs" description="Search administrative actions recorded by the backend." load={getAdminAuditLogs}
    columns={[{ label: "When", render: (item) => dateTime(item.timestamp) }, { label: "Actor", render: (item) => item.actor }, { label: "Action", render: (item) => item.action }, { label: "Record", render: (item) => `${item.entityType} ${item.entityId}` }, { label: "Description", render: (item) => item.description }]} />;
}

export function SettingsPage() {
  const [profile, setProfile] = useState(null);
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  useEffect(() => { getAdminProfile().then(setProfile).catch((requestError) => setError(requestError.message)); }, []);
  async function submit(event) {
    event.preventDefault(); setBusy(true); setError(""); setMessage("");
    try { await changeAdminPassword({ currentPassword, newPassword }); setCurrentPassword(""); setNewPassword(""); setMessage("Password updated."); }
    catch (requestError) { setError(requestError.message); }
    finally { setBusy(false); }
  }
  return <PageFrame title="Settings" description="Review your administrator profile and update your password.">
    {profile && <article className="admin-card max-w-2xl p-6"><h3 className="font-bold">Administrator profile</h3><dl className="mt-4 grid gap-3 text-xs sm:grid-cols-2"><div><dt className="text-slate-400">Name</dt><dd className="mt-1 font-semibold">{profile.fullName}</dd></div><div><dt className="text-slate-400">Email</dt><dd className="mt-1 font-semibold">{profile.email}</dd></div><div><dt className="text-slate-400">Role</dt><dd className="mt-1 inline-flex items-center gap-1 font-semibold"><ShieldCheck size={14} />{profile.role}</dd></div></dl></article>}
    <form className="admin-card max-w-2xl space-y-4 p-6" onSubmit={submit}><h3 className="font-bold">Change password</h3>
      <label className="block text-xs font-medium text-slate-600">Current password<input className="admin-text-input" autoComplete="current-password" onChange={(event) => setCurrentPassword(event.target.value)} required type="password" value={currentPassword} /></label>
      <label className="block text-xs font-medium text-slate-600">New password<input className="admin-text-input" autoComplete="new-password" minLength={8} maxLength={72} onChange={(event) => setNewPassword(event.target.value)} required type="password" value={newPassword} /></label>
      {message && <p className="text-xs text-emerald-700">{message}</p>}{error && <p className="text-xs text-rose-700">{error}</p>}
      <button className="admin-primary-button" disabled={busy} type="submit">{busy ? "Updating…" : "Update password"}</button>
    </form>
  </PageFrame>;
}
