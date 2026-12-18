import { useEffect, useMemo, useState } from "react";
import {
  Activity,
  ArrowDownLeft,
  ArrowUpRight,
  Camera,
  CalendarDays,
  Eye,
  EyeOff,
  Search,
  ShieldCheck,
  Trash2,
  TrendingUp,
} from "lucide-react";
import { motion, useReducedMotion } from "framer-motion";
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import {
  cancelAccountApplication,
  deleteMyProfilePhoto,
  depositToAccount,
  getMyProfilePhoto,
  getMyAccountApplications,
  getMyClosureRequests,
  getAccount,
  getAccountTransactions,
  getMyAccounts,
  requestAccountClosure,
  saveMyProfilePhoto,
  sendMoney,
  submitAccountApplication,
  withdrawFromAccount,
} from "./accountApi.js";

const currencyFormatter = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
  minimumFractionDigits: 2,
});
const MAX_PROFILE_PHOTO_BYTES = 2 * 1024 * 1024;

function formatDate(value) {
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? value
    : date.toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short" });
}

function describeTransaction(transaction) {
  if (transaction.type === "DEPOSIT") return "Demo deposit";
  if (transaction.type === "WITHDRAWAL") return "Demo withdrawal";
  return transaction.direction === "DEBIT"
    ? `Sent to ${transaction.counterpartyAccountNumber}`
    : `Received from ${transaction.counterpartyAccountNumber}`;
}

function localDateKey(date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

function formatCompactCurrency(value) {
  return `₹${new Intl.NumberFormat("en-IN", {
    notation: "compact",
    maximumFractionDigits: 1,
  }).format(value)}`;
}

function CashFlowTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;

  return (
    <div className="cashflow-tooltip">
      <p className="font-semibold">{label}</p>
      {payload.map((entry) => (
        <p className="mt-1" key={entry.dataKey}>
          <span className="mr-2 inline-block h-2 w-2 rounded-full" style={{ backgroundColor: entry.color }} />
          {entry.name}: {currencyFormatter.format(entry.value)}
        </p>
      ))}
    </div>
  );
}

export default function AccountDashboard({ user }) {
  const [accounts, setAccounts] = useState([]);
  const [applications, setApplications] = useState([]);
  const [closureRequests, setClosureRequests] = useState([]);
  const [selectedAccountId, setSelectedAccountId] = useState(null);
  const [account, setAccount] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [accountsLoading, setAccountsLoading] = useState(true);
  const [accountLoading, setAccountLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [busyAction, setBusyAction] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [showApplicationForm, setShowApplicationForm] = useState(false);
  const [showAccountNumber, setShowAccountNumber] = useState(false);
  const [profilePhotoUrl, setProfilePhotoUrl] = useState("");
  const [profilePhotoLoading, setProfilePhotoLoading] = useState(true);
  const [profilePhotoVersion, setProfilePhotoVersion] = useState(0);
  const [applicationForm, setApplicationForm] = useState({
    dateOfBirth: "",
    phoneNumber: "",
    residentialAddress: "",
    panNumber: "",
    aadhaarNumber: "",
    accountType: "SAVINGS",
    occupation: "",
    annualIncome: "",
  });
  const [closureReason, setClosureReason] = useState("");
  const [depositAmount, setDepositAmount] = useState("");
  const [withdrawAmount, setWithdrawAmount] = useState("");
  const [transferAmount, setTransferAmount] = useState("");
  const [recipientAccountNumber, setRecipientAccountNumber] = useState("");
  const [activityFilter, setActivityFilter] = useState("ALL");
  const [activitySearch, setActivitySearch] = useState("");
  const reduceMotion = useReducedMotion();

  useEffect(() => {
    let active = true;
    setAccountsLoading(true);
    setAccounts([]);
    setSelectedAccountId(null);
    setAccount(null);
    setTransactions([]);
    setError("");

    Promise.all([getMyAccounts(), getMyAccountApplications(), getMyClosureRequests()])
      .then(([data, applicationData, closureData]) => {
        if (active) {
          setAccounts(data);
          setSelectedAccountId(data[0]?.id ?? null);
          setApplications(applicationData);
          setClosureRequests(closureData);
        }
      })
      .catch((requestError) => {
        if (active) {
          setError(requestError instanceof Error ? requestError.message : "Could not load your accounts.");
        }
      })
      .finally(() => {
        if (active) setAccountsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [user.id]);

  useEffect(() => {
    if (selectedAccountId == null) {
      setAccount(null);
      setTransactions([]);
      return undefined;
    }

    let active = true;
    setAccountLoading(true);
    setError("");
    Promise.all([
      getAccount(selectedAccountId),
      getAccountTransactions(selectedAccountId),
    ])
      .then(([accountData, transactionData]) => {
        if (active) {
          setAccount(accountData);
          setTransactions(transactionData);
        }
      })
      .catch((requestError) => {
        if (active) {
          setAccount(null);
          setTransactions([]);
          setError(requestError instanceof Error ? requestError.message : "Could not load this account.");
        }
      })
      .finally(() => {
        if (active) setAccountLoading(false);
      });

    return () => {
      active = false;
    };
  }, [selectedAccountId, reloadKey]);

  useEffect(() => {
    let active = true;
    let objectUrl = "";
    setProfilePhotoUrl("");
    setProfilePhotoLoading(true);

    getMyProfilePhoto()
      .then((photo) => {
        if (active && photo) {
          objectUrl = URL.createObjectURL(photo);
          setProfilePhotoUrl(objectUrl);
        }
      })
      .catch((requestError) => {
        if (active) {
          setError(requestError instanceof Error ? requestError.message : "Could not load your profile photo.");
        }
      })
      .finally(() => {
        if (active) setProfilePhotoLoading(false);
      });

    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [user.id, profilePhotoVersion]);

  async function handleProfilePhotoUpload(file) {
    if (!file) return;
    setError("");
    setSuccess("");
    if (file.size > MAX_PROFILE_PHOTO_BYTES) {
      setError("Profile photos must be 2 MB or smaller.");
      return;
    }

    setBusyAction("profile-photo");
    try {
      await saveMyProfilePhoto(file);
      setProfilePhotoVersion((version) => version + 1);
      setSuccess("Profile photo updated.");
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not update your profile photo.");
    } finally {
      setBusyAction("");
    }
  }

  async function handleProfilePhotoRemoval() {
    setError("");
    setSuccess("");
    setBusyAction("profile-photo");
    try {
      await deleteMyProfilePhoto();
      if (profilePhotoUrl) URL.revokeObjectURL(profilePhotoUrl);
      setProfilePhotoUrl("");
      setSuccess("Profile photo removed.");
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not remove your profile photo.");
    } finally {
      setBusyAction("");
    }
  }

  async function submitApplication(event) {
    event.preventDefault();
    setError("");
    setSuccess("");
    setBusyAction("application");
    try {
      const submitted = await submitAccountApplication({
        ...applicationForm,
        annualIncome: Number(applicationForm.annualIncome),
        panNumber: applicationForm.panNumber.toUpperCase(),
      });
      setApplications((current) => [submitted, ...current]);
      setShowApplicationForm(false);
      setApplicationForm({
        dateOfBirth: "",
        phoneNumber: "",
        residentialAddress: "",
        panNumber: "",
        aadhaarNumber: "",
        accountType: "SAVINGS",
        occupation: "",
        annualIncome: "",
      });
      setSuccess("Account application submitted. You can track its status below.");
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not submit the account application.");
    } finally {
      setBusyAction("");
    }
  }

  async function handleCancelApplication(applicationId) {
    setError("");
    setBusyAction("cancel-application");
    try {
      await cancelAccountApplication(applicationId);
      setApplications(await getMyAccountApplications());
      setSuccess("Account application cancelled.");
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not cancel the application.");
    } finally {
      setBusyAction("");
    }
  }

  async function handleClosureRequest(accountId) {
    if (!window.confirm("Submit an account closure request? Account operations will be paused while an admin reviews it.")) {
      return;
    }
    setError("");
    setSuccess("");
    setBusyAction("closure");
    try {
      const submitted = await requestAccountClosure(accountId, closureReason);
      setClosureRequests((current) => [submitted, ...current]);
      setClosureReason("");
      setSuccess("Closure request submitted. Account operations are paused during review.");
      setReloadKey((key) => key + 1);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not submit the closure request.");
    } finally {
      setBusyAction("");
    }
  }

  async function runMoneyAction(actionName, operation, message, clearForm) {
    setError("");
    setSuccess("");
    setBusyAction(actionName);
    try {
      await operation();
      clearForm();
      setSuccess(message);
      setReloadKey((key) => key + 1);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "The request could not be completed.");
    } finally {
      setBusyAction("");
    }
  }

  const accountIsActive = account?.status === "ACTIVE";
  const activeApplication = applications.find((application) =>
    application.status === "PENDING" || application.status === "UNDER_REVIEW");
  const userInitials = user.fullName
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join("")
    .toUpperCase() || "U";
  const monthTransactions = useMemo(() => {
    const now = new Date();
    const monthStart = new Date(now.getFullYear(), now.getMonth(), 1);
    return transactions.filter((transaction) => {
      const createdAt = new Date(transaction.createdAt);
      return !Number.isNaN(createdAt.getTime()) && createdAt >= monthStart && createdAt <= now;
    });
  }, [transactions]);
  const monthlySummary = useMemo(() => monthTransactions.reduce((summary, transaction) => {
    const amount = Number(transaction.amount);
    if (!Number.isFinite(amount) || amount < 0) return summary;
    if (transaction.direction === "DEBIT") summary.outflow += amount;
    else summary.inflow += amount;
    return summary;
  }, { inflow: 0, outflow: 0 }), [monthTransactions]);
  const cashFlowData = useMemo(() => {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const days = Array.from({ length: 7 }, (_, index) => {
      const date = new Date(today);
      date.setDate(today.getDate() - (6 - index));
      return {
        key: localDateKey(date),
        day: new Intl.DateTimeFormat("en-IN", { weekday: "short" }).format(date),
        inflow: 0,
        outflow: 0,
        transactionCount: 0,
      };
    });
    const byDate = new Map(days.map((day) => [day.key, day]));

    transactions.forEach((transaction) => {
      const date = new Date(transaction.createdAt);
      const day = Number.isNaN(date.getTime()) ? null : byDate.get(localDateKey(date));
      const amount = Number(transaction.amount);
      if (!day || !Number.isFinite(amount) || amount < 0) return;
      if (transaction.direction === "DEBIT") day.outflow += amount;
      else day.inflow += amount;
      day.transactionCount += 1;
    });

    return days;
  }, [transactions]);
  const visibleTransactions = useMemo(() => {
    const query = activitySearch.trim().toLocaleLowerCase();
    return transactions.filter((transaction) => {
      const isDebit = transaction.direction === "DEBIT";
      if (activityFilter === "OUTGOING" && !isDebit) return false;
      if (activityFilter === "INCOMING" && isDebit) return false;
      if (!query) return true;
      return [
        describeTransaction(transaction),
        transaction.type,
        transaction.transactionId,
        transaction.counterpartyAccountNumber,
      ].some((value) => String(value ?? "").toLocaleLowerCase().includes(query));
    });
  }, [activityFilter, activitySearch, transactions]);

  return (
    <motion.section
      animate="visible"
      className="account-dashboard section-pad min-h-[calc(100vh-76px)] bg-[#f7f9fc]"
      id="account-overview"
      initial={reduceMotion ? false : "hidden"}
      variants={{
        hidden: { opacity: 0, y: 12 },
        visible: { opacity: 1, y: 0, transition: { duration: 0.4, ease: "easeOut" } },
      }}
    >
      <div className="page-shell">
        <div className="flex flex-col gap-5 sm:flex-row sm:items-end sm:justify-between" id="home">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-[0.18em] text-blue-600">BANKFLOW dashboard</p>
            <h1 className="mt-2 font-display text-3xl font-extrabold tracking-tight text-ink">
              Welcome, {user.fullName}
            </h1>
            <p className="mt-2 text-sm text-slate-500">Manage your accounts and BANKFLOW transfers.</p>
          </div>
          <div className="flex flex-wrap items-center gap-3">
            {accounts.length > 0 && (
              <label className="text-xs font-semibold text-slate-600">
                Account
                <select
                  className="ml-2 rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm text-slate-800"
                  onChange={(event) => {
                    setSelectedAccountId(Number(event.target.value));
                    setShowAccountNumber(false);
                  }}
                  value={selectedAccountId ?? ""}
                >
                  {accounts.map((item) => (
                    <option key={item.id} value={item.id}>
                      {item.accountType} · {showAccountNumber ? item.accountNumber : `••••${item.accountNumber.slice(-4)}`}
                    </option>
                  ))}
                </select>
              </label>
            )}
            <button
              className="button bg-blue-600 text-white hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
              disabled={busyAction !== "" || accountsLoading || Boolean(activeApplication)}
              onClick={() => setShowApplicationForm((shown) => !shown)}
              type="button"
            >
              {activeApplication ? "Application under review" : accounts.length > 0 ? "Apply for another account" : "Apply for an account"}
            </button>
          </div>
        </div>

        <motion.section
          animate={reduceMotion ? undefined : { opacity: 1, y: 0 }}
          aria-labelledby="account-holder-heading"
          className="profile-photo-card mt-5 flex flex-col gap-4 rounded-2xl p-4 sm:flex-row sm:items-center sm:gap-5 sm:p-5"
          initial={reduceMotion ? false : { opacity: 0, y: 10 }}
          transition={{ delay: 0.1, duration: 0.35 }}
        >
          <div className="profile-photo-avatar" aria-hidden="true">
            {profilePhotoLoading ? (
              <span className="profile-photo-placeholder animate-pulse" />
            ) : profilePhotoUrl ? (
              <img alt="" className="profile-photo-image" src={profilePhotoUrl} />
            ) : (
              <span>{userInitials}</span>
            )}
          </div>
          <div className="min-w-0 flex-1">
            <div className="flex flex-wrap items-center gap-2">
              <p className="profile-photo-eyebrow">Account profile</p>
              <span className="profile-photo-private-pill"><ShieldCheck aria-hidden="true" size={12} /> Private</span>
            </div>
            <h2 className="mt-1 font-display text-base font-bold text-ink" id="account-holder-heading">Account holder</h2>
            <p className="mt-1 truncate text-xs font-medium text-slate-500">{user.fullName} <span aria-hidden="true">·</span> {user.email}</p>
            <p className="mt-1.5 text-[11px] text-slate-400">Only you can view this photo on your signed-in profile.</p>
          </div>
          <div className="profile-photo-actions flex flex-wrap items-center gap-2 sm:justify-end">
            <label className={`profile-photo-upload button bg-blue-600 text-white hover:bg-blue-700 ${busyAction !== "" || profilePhotoLoading ? "pointer-events-none opacity-60" : ""}`}>
              <Camera aria-hidden="true" size={15} />
              {profilePhotoUrl ? "Change photo" : "Upload photo"}
              <input
                accept="image/jpeg,image/png"
                aria-label={profilePhotoUrl ? "Change account holder photo" : "Upload account holder photo"}
                className="sr-only"
                disabled={busyAction !== "" || profilePhotoLoading}
                onChange={(event) => {
                  const file = event.target.files?.[0];
                  event.target.value = "";
                  handleProfilePhotoUpload(file);
                }}
                type="file"
              />
            </label>
            {profilePhotoUrl && (
              <button
                className="profile-photo-remove button border disabled:opacity-60"
                disabled={busyAction !== ""}
                onClick={handleProfilePhotoRemoval}
                type="button"
              >
                <Trash2 aria-hidden="true" size={14} /> Remove
              </button>
            )}
            <span className="profile-photo-hint w-full text-[10px]">JPG or PNG <span aria-hidden="true">·</span> up to 2 MB</span>
          </div>
        </motion.section>

        <div className="mt-5 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
          Demo banking only: deposits add test money to this local system. There is no real money or external payment provider is involved in this project.
        </div>

        {(error || success) && (
          <div
            className={`mt-4 rounded-xl px-4 py-3 text-sm ${error ? "bg-red-50 text-red-700" : "bg-emerald-50 text-emerald-700"}`}
            role={error ? "alert" : "status"}
          >
            {error || success}
          </div>
        )}

        {showApplicationForm && !activeApplication && (
          <form className="mt-5 rounded-2xl border border-slate-200 bg-white p-5 sm:p-6" onSubmit={submitApplication}>
            <div className="mb-5">
              <h2 className="font-display text-lg font-bold text-ink">Account application</h2>
              <p className="mt-1 text-xs text-slate-500">Your account is opened only after admin approval. Approved accounts start with a zero balance.</p>
            </div>
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              <label className="text-xs font-semibold text-slate-600">Full name<input className="admin-text-input" readOnly value={user.fullName} /></label>
              <label className="text-xs font-semibold text-slate-600">Email<input className="admin-text-input" readOnly value={user.email} /></label>
              <label className="text-xs font-semibold text-slate-600">Date of birth<input className="admin-text-input" max={new Date().toISOString().slice(0, 10)} onChange={(event) => setApplicationForm({ ...applicationForm, dateOfBirth: event.target.value })} required type="date" value={applicationForm.dateOfBirth} /></label>
              <label className="text-xs font-semibold text-slate-600">Phone number<input className="admin-text-input" autoComplete="tel" maxLength={16} onChange={(event) => setApplicationForm({ ...applicationForm, phoneNumber: event.target.value })} pattern="[+]?[1-9][0-9]{9,14}" placeholder="+919876543210" required value={applicationForm.phoneNumber} /></label>
              <label className="text-xs font-semibold text-slate-600">Account type<select className="admin-text-input" onChange={(event) => setApplicationForm({ ...applicationForm, accountType: event.target.value })} value={applicationForm.accountType}><option value="SAVINGS">Savings</option><option value="CURRENT">Current</option></select></label>
              <label className="text-xs font-semibold text-slate-600">Occupation<input className="admin-text-input" maxLength={100} onChange={(event) => setApplicationForm({ ...applicationForm, occupation: event.target.value })} required value={applicationForm.occupation} /></label>
              <label className="text-xs font-semibold text-slate-600">Annual income (INR)<input className="admin-text-input" min="0" onChange={(event) => setApplicationForm({ ...applicationForm, annualIncome: event.target.value })} required step="0.01" type="number" value={applicationForm.annualIncome} /></label>
              <label className="text-xs font-semibold text-slate-600">PAN number<input className="admin-text-input uppercase" maxLength={10} onChange={(event) => setApplicationForm({ ...applicationForm, panNumber: event.target.value.toUpperCase() })} pattern="[A-Za-z]{5}[0-9]{4}[A-Za-z]" required value={applicationForm.panNumber} /></label>
              <label className="text-xs font-semibold text-slate-600">Aadhaar number (encrypted at rest)<input className="admin-text-input" autoComplete="off" inputMode="numeric" maxLength={12} onChange={(event) => setApplicationForm({ ...applicationForm, aadhaarNumber: event.target.value.replace(/\D/g, "") })} pattern="[2-9][0-9]{11}" required type="password" value={applicationForm.aadhaarNumber} /></label>
              <label className="text-xs font-semibold text-slate-600 sm:col-span-2 lg:col-span-3">Residential address<textarea className="admin-text-input min-h-20 resize-y" maxLength={500} onChange={(event) => setApplicationForm({ ...applicationForm, residentialAddress: event.target.value })} required value={applicationForm.residentialAddress} /></label>
            </div>
            <div className="mt-5 flex flex-wrap gap-2">
              <button className="button bg-blue-600 text-white hover:bg-blue-700 disabled:opacity-60" disabled={busyAction !== ""} type="submit">{busyAction === "application" ? "Submitting…" : "Submit for approval"}</button>
              <button className="button border border-slate-200 bg-white text-slate-600 hover:bg-slate-50" onClick={() => setShowApplicationForm(false)} type="button">Cancel</button>
            </div>
          </form>
        )}

        {applications.length > 0 && <section className="mt-5 rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
          <h2 className="font-display text-lg font-bold text-ink">Account applications</h2>
          <div className="mt-3 divide-y divide-slate-100">{applications.map((application) => <article className="py-4 first:pt-0 last:pb-0" key={application.id}>
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div><p className="text-sm font-semibold text-slate-800">Application #{application.id} · {application.accountType}</p><p className="mt-1 text-xs text-slate-500">Submitted {formatDate(application.submittedAt)} · {application.status.replaceAll("_", " ")}</p></div>
              {application.accountNumber && <span className="font-mono text-xs text-emerald-700">Account {application.accountNumber}</span>}
              {(application.status === "PENDING" || application.status === "UNDER_REVIEW") && <button className="text-xs font-semibold text-rose-600 hover:text-rose-700 disabled:opacity-50" disabled={busyAction !== ""} onClick={() => handleCancelApplication(application.id)} type="button">Cancel application</button>}
            </div>
            {application.rejectionReason && <p className="mt-2 rounded-lg bg-rose-50 p-3 text-xs text-rose-700">Reason: {application.rejectionReason}</p>}
            <p className="mt-2 text-[10px] text-slate-400">PAN {application.panNumberMasked} · Aadhaar {application.aadhaarNumberMasked}</p>
            <ol className="mt-3 flex flex-wrap gap-2">{application.history.map((entry, index) => <li className="rounded-full bg-slate-50 px-3 py-1 text-[10px] text-slate-500" key={`${application.id}-${entry.status}-${index}`}>{entry.status.replaceAll("_", " ")} · {formatDate(entry.changedAt)}</li>)}</ol>
          </article>)}</div>
        </section>}

        {closureRequests.length > 0 && <section className="mt-4 rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
          <h2 className="font-display text-lg font-bold text-ink">Closure requests</h2>
          <div className="mt-3 divide-y divide-slate-100">{closureRequests.map((request) => <article className="py-3 first:pt-0 last:pb-0" key={request.id}>
            <p className="text-sm font-semibold text-slate-800">Account {request.accountNumber} · {request.status}</p>
            <p className="mt-1 text-xs text-slate-500">{request.reason} · Requested {formatDate(request.requestedAt)}</p>
            {request.rejectionReason && <p className="mt-2 text-xs text-rose-700">Reason: {request.rejectionReason}</p>}
          </article>)}</div>
        </section>}

        {accountsLoading || accountLoading ? (
          <div aria-live="polite" className="mt-6 rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            Loading account information…
          </div>
        ) : accounts.length === 0 ? (
          <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-6">
            <h2 className="font-display text-lg font-bold text-ink">{activeApplication ? "Your application is being reviewed" : "No approved account yet"}</h2>
            <p className="mt-2 text-sm text-slate-500">{activeApplication ? `Application #${activeApplication.id} is ${activeApplication.status.replaceAll("_", " ").toLowerCase()}. Banking services will be available after approval.` : "Submit an account application. Banking services become available after admin approval."}</p>
            {!activeApplication && <button className="button mt-4 bg-blue-600 text-white hover:bg-blue-700" onClick={() => setShowApplicationForm(true)} type="button">Apply for an account</button>}
          </div>
        ) : account ? (
          <>
            <div className="mt-6 grid gap-4 lg:grid-cols-[1fr_1.2fr]">
              <motion.article
                animate={reduceMotion ? undefined : { opacity: 1, y: 0 }}
                className="balance-card rounded-[24px] p-6 text-white shadow-lg sm:p-8"
                initial={reduceMotion ? false : { opacity: 0, y: 14 }}
                transition={{ delay: 0.08, duration: 0.42 }}
              >
                <div className="flex items-start justify-between gap-4">
                  <div>
                    <p className="text-xs font-semibold text-blue-100">Available balance</p>
                    <p className="mt-3 font-display text-4xl font-extrabold tracking-tight">
                      {currencyFormatter.format(account.balance)}
                    </p>
                  </div>
                  <span className="rounded-full border border-white/25 px-3 py-1 text-[11px] font-semibold">
                    {account.status}
                  </span>
                </div>
                <div className="mt-8 border-t border-white/20 pt-4">
                  <p className="text-[10px] font-semibold uppercase tracking-[0.16em] text-blue-100">Account number</p>
                  <div className="mt-1 flex items-center gap-2"><p className="font-mono text-lg font-semibold tracking-[0.1em]">{showAccountNumber ? account.accountNumber : `••••${account.accountNumber.slice(-4)}`}</p><button aria-label={showAccountNumber ? "Hide account number" : "Reveal account number"} className="rounded-md p-1 text-blue-100 hover:bg-white/10" onClick={() => setShowAccountNumber((shown) => !shown)} type="button">{showAccountNumber ? <EyeOff size={15} /> : <Eye size={15} />}</button></div>
                  <p className="mt-3 text-xs text-blue-100">{account.accountType} account</p>
                </div>
              </motion.article>

              <div className="grid gap-4 sm:grid-cols-2">
                <form
                  className="rounded-[20px] border border-slate-200 bg-white p-5 shadow-sm"
                  onSubmit={(event) => {
                    event.preventDefault();
                    runMoneyAction(
                      "deposit",
                      () => depositToAccount(account.id, depositAmount),
                      "Demo deposit recorded.",
                      () => setDepositAmount(""),
                    );
                  }}
                >
                  <h2 className="font-display text-base font-bold text-ink">Add demo funds</h2>
                  <p className="mt-1 text-xs leading-5 text-slate-500">For testing only; this does not charge or move real money.</p>
                  <label className="mt-4 block text-xs font-semibold text-slate-600">
                    Amount (INR)
                    <input
                      className="mt-1.5 w-full rounded-xl border border-slate-200 px-3 py-2.5 text-sm"
                      min="0.01"
                      onChange={(event) => setDepositAmount(event.target.value)}
                      required
                      step="0.01"
                      type="number"
                      value={depositAmount}
                    />
                  </label>
                  <button className="button mt-4 w-full bg-blue-600 text-white hover:bg-blue-700 disabled:opacity-60" disabled={!accountIsActive || busyAction !== ""} type="submit">
                    {busyAction === "deposit" ? "Recording..." : "Deposit demo funds"}
                  </button>
                </form>

                <form
                  className="rounded-[20px] border border-slate-200 bg-white p-5 shadow-sm"
                  onSubmit={(event) => {
                    event.preventDefault();
                    runMoneyAction(
                      "withdraw",
                      () => withdrawFromAccount(account.id, withdrawAmount),
                      "Demo withdrawal recorded.",
                      () => setWithdrawAmount(""),
                    );
                  }}
                >
                  <h2 className="font-display text-base font-bold text-ink">Withdraw from account</h2>
                  <p className="mt-1 text-xs leading-5 text-slate-500">Withdrawals cannot exceed from the available balance.</p>
                  <label className="mt-4 block text-xs font-semibold text-slate-600">
                    Amount (INR)
                    <input
                      className="mt-1.5 w-full rounded-xl border border-slate-200 px-3 py-2.5 text-sm"
                      min="0.01"
                      onChange={(event) => setWithdrawAmount(event.target.value)}
                      required
                      step="0.01"
                      type="number"
                      value={withdrawAmount}
                    />
                  </label>
                  <button className="button mt-4 w-full border border-slate-200 bg-white text-ink hover:border-blue-200 disabled:opacity-60" disabled={!accountIsActive || busyAction !== ""} type="submit">
                    {busyAction === "withdraw" ? "Processing..." : "Withdraw"}
                  </button>
                </form>
              </div>
            </div>

            <div className="mt-4 grid gap-3 sm:grid-cols-3">
              {[
                {
                  label: "Money in this month",
                  value: monthlySummary.inflow,
                  icon: ArrowDownLeft,
                  tone: "mint",
                },
                {
                  label: "Money out this month",
                  value: monthlySummary.outflow,
                  icon: ArrowUpRight,
                  tone: "blue",
                },
                {
                  label: "Transactions this month",
                  value: monthTransactions.length,
                  icon: Activity,
                  tone: "violet",
                  count: true,
                },
              ].map(({ label, value, icon: Icon, tone, count }, index) => (
                <motion.article
                  animate={reduceMotion ? undefined : { opacity: 1, y: 0 }}
                  className="dashboard-stat-card rounded-2xl border border-slate-200 bg-white p-4 shadow-sm"
                  initial={reduceMotion ? false : { opacity: 0, y: 12 }}
                  key={label}
                  transition={{ delay: 0.12 + index * 0.07, duration: 0.35 }}
                >
                  <div className="flex items-center justify-between gap-3">
                    <p className="text-xs font-semibold text-slate-500">{label}</p>
                    <span className={`dashboard-stat-icon ${tone}`}><Icon aria-hidden="true" size={16} /></span>
                  </div>
                  <p className="mt-3 font-display text-xl font-extrabold tracking-tight text-ink">
                    {count ? value : currencyFormatter.format(value)}
                  </p>
                  <p className="mt-1 text-[10px] text-slate-400">
                    {count ? "Posted since the start of this month" : "Based on posted account activity"}
                  </p>
                </motion.article>
              ))}
            </div>

            <div className="mt-4 grid gap-4 lg:grid-cols-[1.4fr_0.6fr]">
              <motion.section
                animate={reduceMotion ? undefined : { opacity: 1, y: 0 }}
                className="rounded-[20px] border border-slate-200 bg-white p-5 shadow-sm sm:p-6"
                initial={reduceMotion ? false : { opacity: 0, y: 14 }}
                transition={{ delay: 0.2, duration: 0.4 }}
              >
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <h2 className="font-display text-base font-bold text-ink">Cash flow</h2>
                    <p className="mt-1 text-xs text-slate-500">Money in and out over the last 7 days</p>
                  </div>
                  <span className="inline-flex items-center gap-1.5 rounded-full bg-slate-50 px-3 py-1.5 text-[10px] font-semibold text-slate-500">
                    <CalendarDays size={13} aria-hidden="true" /> Last 7 days
                  </span>
                </div>
                <div aria-label="Cash flow chart for the last seven days" className="mt-4 h-52 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <AreaChart data={cashFlowData} margin={{ top: 8, right: 8, left: -16, bottom: 0 }}>
                      <defs>
                        <linearGradient id="cashflow-inflow" x1="0" y1="0" x2="0" y2="1">
                          <stop offset="0%" stopColor="#10b981" stopOpacity={0.24} />
                          <stop offset="95%" stopColor="#10b981" stopOpacity={0.01} />
                        </linearGradient>
                        <linearGradient id="cashflow-outflow" x1="0" y1="0" x2="0" y2="1">
                          <stop offset="0%" stopColor="#3b82f6" stopOpacity={0.2} />
                          <stop offset="95%" stopColor="#3b82f6" stopOpacity={0.01} />
                        </linearGradient>
                      </defs>
                      <CartesianGrid stroke="var(--chart-grid)" strokeDasharray="3 5" vertical={false} />
                      <XAxis axisLine={false} dataKey="day" tick={{ fill: "var(--chart-text)", fontSize: 11 }} tickLine={false} />
                      <YAxis axisLine={false} tick={{ fill: "var(--chart-text)", fontSize: 10 }} tickFormatter={formatCompactCurrency} tickLine={false} width={48} />
                      <Tooltip content={<CashFlowTooltip />} />
                      <Area animationDuration={reduceMotion ? 0 : 800} dataKey="inflow" fill="url(#cashflow-inflow)" name="Money in" stroke="#10b981" strokeWidth={2.5} type="monotone" />
                      <Area animationDuration={reduceMotion ? 0 : 800} dataKey="outflow" fill="url(#cashflow-outflow)" name="Money out" stroke="#3b82f6" strokeWidth={2.5} type="monotone" />
                    </AreaChart>
                  </ResponsiveContainer>
                </div>
              </motion.section>

              <motion.aside
                animate={reduceMotion ? undefined : { opacity: 1, y: 0 }}
                className="dashboard-insight-card rounded-[20px] border border-slate-200 bg-white p-5 shadow-sm sm:p-6"
                initial={reduceMotion ? false : { opacity: 0, y: 14 }}
                transition={{ delay: 0.27, duration: 0.4 }}
              >
                <div className="flex items-center gap-2">
                  <span className="dashboard-insight-icon"><TrendingUp size={17} aria-hidden="true" /></span>
                  <h2 className="font-display text-base font-bold text-ink">Account snapshot</h2>
                </div>
                <p className="mt-3 text-xs leading-5 text-slate-500">
                  A quick view of your posted activity. Amounts reflect this account only.
                </p>
                <div className="mt-5 space-y-4">
                  <div className="flex items-center justify-between gap-3">
                    <span className="text-xs text-slate-500">Current balance</span>
                    <span className="text-sm font-bold text-ink">{currencyFormatter.format(account.balance)}</span>
                  </div>
                  <div className="flex items-center justify-between gap-3">
                    <span className="text-xs text-slate-500">7-day transactions</span>
                    <span className="text-sm font-bold text-ink">
                      {cashFlowData.reduce((total, day) => total + day.transactionCount, 0)}
                    </span>
                  </div>
                  <div className="flex items-center justify-between gap-3">
                    <span className="text-xs text-slate-500">Account status</span>
                    <span className={`rounded-full px-2.5 py-1 text-[10px] font-bold ${accountIsActive ? "bg-emerald-50 text-emerald-700" : "bg-amber-50 text-amber-700"}`}>
                      {account.status}
                    </span>
                  </div>
                </div>
                <div className="mt-5 rounded-xl bg-slate-50 px-3 py-2.5 text-[10px] leading-4 text-slate-500">
                  <CalendarDays className="mr-1 inline-block align-[-2px]" size={12} aria-hidden="true" />
                  Monthly totals start on the first day of this month.
                </div>
              </motion.aside>
            </div>

            {accountIsActive && <form className="mt-4 flex flex-col gap-3 rounded-[20px] border border-slate-200 bg-white p-5 sm:flex-row sm:items-end" onSubmit={(event) => { event.preventDefault(); handleClosureRequest(account.id); }}>
              <label className="flex-1 text-xs font-semibold text-slate-600">Request account closure
                <input className="admin-text-input" maxLength={500} onChange={(event) => setClosureReason(event.target.value)} placeholder="Tell us why you want to close this account" required value={closureReason} />
              </label>
              <button className="button border border-rose-200 bg-white text-rose-700 hover:bg-rose-50 disabled:opacity-60" disabled={busyAction !== "" || Number(account.balance) !== 0} title={Number(account.balance) !== 0 ? "Transfer or withdraw the balance before requesting closure." : ""} type="submit">{busyAction === "closure" ? "Submitting…" : "Request closure"}</button>
              {Number(account.balance) !== 0 && <span className="text-[10px] text-slate-500">Balance must be zero.</span>}
            </form>}
            {!accountIsActive && account.status !== "CLOSED" && <p className="mt-4 rounded-xl bg-amber-50 p-4 text-xs text-amber-800">This account is not active. Banking operations are paused while its status is reviewed.</p>}

            <form
              className="mt-4 grid gap-4 rounded-[20px] border border-slate-200 bg-white p-5 shadow-sm sm:grid-cols-[1fr_1fr_auto] sm:items-end"
              onSubmit={(event) => {
                event.preventDefault();
                runMoneyAction(
                  "transfer",
                  () => sendMoney({
                    sourceAccountId: account.id,
                    destinationAccountNumber: recipientAccountNumber.trim(),
                    amount: transferAmount,
                  }),
                  "Transfer completed.",
                  () => {
                    setTransferAmount("");
                    setRecipientAccountNumber("");
                  },
                );
              }}
            >
              <div className="sm:col-span-3">
                <h2 className="font-display text-base font-bold text-ink">Send money</h2>
                <p className="mt-1 text-xs text-slate-500">Transfers are internal to BANKFLOW and use the recipient’s account number.</p>
              </div>
              <label className="block text-xs font-semibold text-slate-600">
                Recipient account number
                <input
                  className="mt-1.5 w-full rounded-xl border border-slate-200 px-3 py-2.5 text-sm"
                  maxLength={20}
                  onChange={(event) => setRecipientAccountNumber(event.target.value)}
                  required
                  value={recipientAccountNumber}
                />
              </label>
              <label className="block text-xs font-semibold text-slate-600">
                Amount (INR)
                <input
                  className="mt-1.5 w-full rounded-xl border border-slate-200 px-3 py-2.5 text-sm"
                  min="0.01"
                  onChange={(event) => setTransferAmount(event.target.value)}
                  required
                  step="0.01"
                  type="number"
                  value={transferAmount}
                />
              </label>
              <button className="button bg-blue-600 text-white hover:bg-blue-700 disabled:opacity-60" disabled={!accountIsActive || busyAction !== ""} type="submit">
                {busyAction === "transfer" ? "Sending..." : "Send money"}
              </button>
            </form>

            <section className="mt-4 rounded-[20px] border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
              <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                  <h2 className="font-display text-lg font-bold text-ink">Recent activity</h2>
                  <p className="mt-1 text-xs text-slate-500">{visibleTransactions.length} of {transactions.length} transactions</p>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <label className="activity-search">
                    <Search aria-hidden="true" size={15} />
                    <span className="sr-only">Search transactions</span>
                    <input
                      aria-label="Search transactions"
                      onChange={(event) => setActivitySearch(event.target.value)}
                      placeholder="Search activity"
                      value={activitySearch}
                    />
                  </label>
                  <select
                    aria-label="Filter transactions"
                    className="activity-filter"
                    onChange={(event) => setActivityFilter(event.target.value)}
                    value={activityFilter}
                  >
                    <option value="ALL">All activity</option>
                    <option value="INCOMING">Money in</option>
                    <option value="OUTGOING">Money out</option>
                  </select>
                  <button
                    aria-label="Refresh account activity"
                    className="activity-refresh"
                    onClick={() => setReloadKey((key) => key + 1)}
                    type="button"
                  >
                    Refresh
                  </button>
                </div>
              </div>
              {transactions.length === 0 ? (
                <p className="mt-5 rounded-xl bg-slate-50 px-4 py-5 text-center text-sm text-slate-500">
                  No activity for this account yet.
                </p>
              ) : visibleTransactions.length === 0 ? (
                <p className="mt-5 rounded-xl bg-slate-50 px-4 py-5 text-center text-sm text-slate-500">
                  No transactions match your search or filter.
                </p>
              ) : (
                <ul className="mt-4 divide-y divide-slate-100">
                  {visibleTransactions.map((transaction) => {
                    const debit = transaction.direction === "DEBIT";
                    return (
                      <motion.li
                        animate={reduceMotion ? undefined : { opacity: 1, x: 0 }}
                        className="flex items-center justify-between gap-4 py-4"
                        initial={reduceMotion ? false : { opacity: 0, x: -8 }}
                        key={transaction.id}
                        transition={{ duration: 0.22 }}
                      >
                        <div className="flex min-w-0 items-center gap-3">
                          <span className={`transaction-icon ${debit ? "blue" : "mint"}`}>
                            {debit ? <ArrowUpRight aria-hidden="true" size={16} /> : <ArrowDownLeft aria-hidden="true" size={16} />}
                          </span>
                          <div className="min-w-0">
                            <p className="truncate text-sm font-semibold text-slate-800">
                              {describeTransaction(transaction)}
                            </p>
                            <p className="mt-1 text-xs text-slate-400">
                              <span>{formatDate(transaction.createdAt)}</span>
                              {transaction.transactionId && <span> · Ref {transaction.transactionId}</span>}
                            </p>
                          </div>
                        </div>
                        <p className={`shrink-0 text-sm font-bold ${debit ? "text-slate-800" : "text-emerald-700"}`}>
                          {debit ? "−" : "+"}{currencyFormatter.format(transaction.amount)}
                        </p>
                      </motion.li>
                    );
                  })}
                </ul>
              )}
            </section>
          </>
        ) : null}
      </div>
    </motion.section>
  );
}
