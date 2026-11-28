import { useEffect, useState } from "react";
import {
  createAccount,
  depositToAccount,
  getAccount,
  getAccountTransactions,
  getMyAccounts,
  sendMoney,
  withdrawFromAccount,
} from "./accountApi.js";

const currencyFormatter = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
  minimumFractionDigits: 2,
});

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

export default function AccountDashboard({ user }) {
  const [accounts, setAccounts] = useState([]);
  const [selectedAccountId, setSelectedAccountId] = useState(null);
  const [account, setAccount] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [accountsLoading, setAccountsLoading] = useState(true);
  const [accountLoading, setAccountLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [busyAction, setBusyAction] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [newAccountType, setNewAccountType] = useState("SAVINGS");
  const [depositAmount, setDepositAmount] = useState("");
  const [withdrawAmount, setWithdrawAmount] = useState("");
  const [transferAmount, setTransferAmount] = useState("");
  const [recipientAccountNumber, setRecipientAccountNumber] = useState("");

  useEffect(() => {
    let active = true;
    setAccountsLoading(true);
    setAccounts([]);
    setSelectedAccountId(null);
    setAccount(null);
    setTransactions([]);
    setError("");

    getMyAccounts()
      .then((data) => {
        if (active) {
          setAccounts(data);
          setSelectedAccountId(data[0]?.id ?? null);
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

  async function handleCreateAccount(event) {
    event.preventDefault();
    setError("");
    setSuccess("");
    setBusyAction("create");
    try {
      const created = await createAccount(newAccountType);
      setAccounts((current) => [created, ...current]);
      setSelectedAccountId(created.id);
      setShowCreateForm(false);
      setSuccess(`${created.accountType} account opened successfully.`);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Could not open the account.");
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

  return (
    <section className="section-pad min-h-[calc(100vh-76px)] bg-[#f7f9fc]" id="account-overview">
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
                  onChange={(event) => setSelectedAccountId(Number(event.target.value))}
                  value={selectedAccountId ?? ""}
                >
                  {accounts.map((item) => (
                    <option key={item.id} value={item.id}>
                      {item.accountType} · {item.accountNumber}
                    </option>
                  ))}
                </select>
              </label>
            )}
            <button
              className="button bg-blue-600 text-white hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
              disabled={busyAction !== "" || accountsLoading}
              onClick={() => setShowCreateForm((shown) => !shown)}
              type="button"
            >
              Open another account
            </button>
          </div>
        </div>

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

        {showCreateForm && (
          <form
            className="mt-5 flex flex-wrap items-end gap-3 rounded-2xl border border-slate-200 bg-white p-5"
            onSubmit={handleCreateAccount}
          >
            <label className="text-xs font-semibold text-slate-600">
              Account type
              <select
                className="mt-1.5 block rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm text-slate-800"
                onChange={(event) => setNewAccountType(event.target.value)}
                value={newAccountType}
              >
                <option value="SAVINGS">Savings</option>
                <option value="CURRENT">Current</option>
              </select>
            </label>
            <button
              className="button bg-blue-600 text-white hover:bg-blue-700 disabled:opacity-60"
              disabled={busyAction !== ""}
              type="submit"
            >
              {busyAction === "create" ? "Opening..." : "Create account"}
            </button>
          </form>
        )}

        {accountsLoading || accountLoading ? (
          <div aria-live="polite" className="mt-6 rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            Loading account information…
          </div>
        ) : accounts.length === 0 ? (
          <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-6">
            <h2 className="font-display text-lg font-bold text-ink">No account found</h2>
            <p className="mt-2 text-sm text-slate-500">Open an account to start...</p>
          </div>
        ) : account ? (
          <>
            <div className="mt-6 grid gap-4 lg:grid-cols-[1fr_1.2fr]">
              <article className="balance-card rounded-[24px] p-6 text-white shadow-lg sm:p-8">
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
                  <p className="mt-1 font-mono text-lg font-semibold tracking-[0.1em]">{account.accountNumber}</p>
                  <p className="mt-3 text-xs text-blue-100">{account.accountType} account</p>
                </div>
              </article>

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
              <div className="flex items-center justify-between gap-3">
                <div>
                  <h2 className="font-display text-lg font-bold text-ink">Recent activity</h2>
                  <p className="mt-1 text-xs text-slate-500">Deposits, withdrawals, and internal transfers.</p>
                </div>
                <button
                  className="text-xs font-bold text-blue-600 hover:text-blue-700"
                  onClick={() => setReloadKey((key) => key + 1)}
                  type="button"
                >
                  Refresh
                </button>
              </div>
              {transactions.length === 0 ? (
                <p className="mt-5 rounded-xl bg-slate-50 px-4 py-5 text-center text-sm text-slate-500">
                  No activity for this account yet.
                </p>
              ) : (
                <ul className="mt-4 divide-y divide-slate-100">
                  {transactions.map((transaction) => {
                    const debit = transaction.direction === "DEBIT";
                    return (
                      <li className="flex items-center justify-between gap-4 py-4" key={transaction.id}>
                        <div className="min-w-0">
                          <p className="truncate text-sm font-semibold text-slate-800">
                            {describeTransaction(transaction)}
                          </p>
                          <p className="mt-1 text-xs text-slate-400">{formatDate(transaction.createdAt)}</p>
                        </div>
                        <p className={`shrink-0 text-sm font-bold ${debit ? "text-slate-800" : "text-emerald-700"}`}>
                          {debit ? "−" : "+"}{currencyFormatter.format(transaction.amount)}
                        </p>
                      </li>
                    );
                  })}
                </ul>
              )}
            </section>
          </>
        ) : null}
      </div>
    </section>
  );
}
