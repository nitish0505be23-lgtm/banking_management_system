# BANKFLOW Banking System

BANKFLOW is a banking application with a React frontend and a Spring Boot backend. The backend uses Java 17, Maven, Spring Data JPA, Spring Security, and PostgreSQL.

> New to the repository? Start with the [project structure guide](./docs/PROJECT_STRUCTURE.md).

See the [business workflow and database ER diagrams](./docs/DIAGRAMS.md).

## PostgreSQL setup

Create the PostgreSQL database before starting the backend:


The backend connection for project

$env:DATABASE_URL = "jdbc:postgresql://localhost:5432/banking_system"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "<your PostgreSQL password>"

## Run the application
##backend :  

cd D:\newgenproject\banking-transaction-system
.\mvnw.cmd spring-boot:run


In another terminal, start the React frontend:

cd D:\newgenproject\banking-transaction-system\frontend
then npm run dev

#The frontend runs on port 5173 and the backend on port 8080.

## Admin dashboard access

The admin console is available at `http://localhost:5173/admin`. Admin API access is enforced by Spring Security and is disabled unless `ADMIN_EMAILS` is configured on the backend. Set it to a comma-separated list of email addresses belonging to trusted, existing user accounts (for example, `$env:ADMIN_EMAILS = "admin@example.com"` in PowerShell). Admin status is never selectable during public signup. The API URL defaults to the Vite `/api` proxy; set `VITE_API_BASE_URL` to the backend API base including `/api` (for example, `http://localhost:8080/api`) when connecting directly.

The admin API provides dashboard metrics, searchable and paginated user/account/transaction records, user activation controls, account freeze controls, analytics, audit logs, profile details, and password changes. Admin actions are recorded in the audit log. “Active users” counts enabled (not suspended) user accounts. “Pending transactions” is a live, one-second-polled count of transaction operations currently executing on this backend instance; it is not a persistent review queue. The interface does not substitute sample banking data.

New account applications and account-closure reviews are available in the admin console under **Account applications** and **Closure requests**.

## Transaction tests and performance simulation

Run the JUnit 5 backend tests against the configured PostgreSQL database:


cd D:\newgenproject\banking-transaction-system
.\mvnw.cmd test


The 50,000-transaction-per-workload simulation is opt-in and is not run by the normal test command. Run it against a dedicated PostgreSQL database with in terminal with cmd :   


.\mvnw.cmd -Dtest=TransactionPerformanceSimulationTest -DrunPerformanceSimulation=true test


It compares 1, 5, 10, and 20 workers and writes `target/performance-summary.md`. Each workload executes at least 50,000 transactions.

## Account applications and closure workflow

Signup creates a customer profile, not a bank account. Existing accounts remain available; customers apply for new accounts through the dashboard. The customer dashboard masks account numbers by default and supports demo deposits, withdrawals, and transfers. These are local test operations only; no real money or external payment provider is involved.

Set `KYC_ENCRYPTION_KEY` in the backend process environment before submitting applications. It must be a Base64-encoded 32-byte key used to encrypt PAN and Aadhaar at rest. Generate a key once and store it in a trusted secret manager; do not rotate or lose it without a planned re-encryption of existing KYC data. In PowerShell, generate and set a key for the current terminal session:

```powershell
$bytes = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
$env:KYC_ENCRYPTION_KEY = [Convert]::ToBase64String($bytes)
```

The application flow uses the existing cookie-session and CSRF authentication. It does not replace the authentication system with JWT. New applications start as `PENDING`; admins may mark them `UNDER_REVIEW`, then approve or reject them. Approval atomically creates an `ACTIVE` account with a zero balance. Rejection reasons and review history are retained. The UI collects date of birth, phone, address, PAN, Aadhaar, account type, occupation, and annual income; name and email come from the signed-in customer profile.

Authenticated customer endpoints:

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/account-applications` | Submit a validated application |
| GET | `/api/account-applications/my` | List the customer's applications and history |
| GET | `/api/account-applications/{applicationId}` | View an owned application |
| PATCH | `/api/account-applications/{applicationId}/cancel` | Cancel a cancellable application |
| GET | `/api/accounts` | List the customer's accounts |
| GET | `/api/accounts/{accountId}` | Retrieve an owned account |
| GET | `/api/accounts/{accountId}/transactions` | List activity for an owned account |
| POST | `/api/accounts/{accountId}/deposit` | Add demo funds to an active account |
| POST | `/api/accounts/{accountId}/withdraw` | Withdraw demo funds from an active account |
| POST | `/api/transfers` | Transfer funds between active BANKFLOW accounts |
| POST | `/api/accounts/{accountId}/closure-requests` | Request closure of an eligible zero-balance account |
| GET | `/api/accounts/my-closure-requests` | Track the customer's closure requests |

Admin-only endpoints (requires the existing `ADMIN_EMAILS` configuration):

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/admin/account-applications` | Search and page through applications; accepts status, date, and search filters |
| GET | `/api/admin/account-applications/{applicationId}` | Review application and KYC details; viewing KYC is audited |
| PATCH | `/api/admin/account-applications/{applicationId}/review` | Mark an application under review |
| PATCH | `/api/admin/account-applications/{applicationId}/approve` | Approve and create the account atomically |
| PATCH | `/api/admin/account-applications/{applicationId}/reject` | Reject with a required reason |
| GET | `/api/admin/closure-requests` | Search and page through closure requests |
| GET | `/api/admin/closure-requests/{requestId}` | Review closure details and current balance |
| PATCH | `/api/admin/closure-requests/{requestId}/approve` | Revalidate eligibility and close the account atomically |
| PATCH | `/api/admin/closure-requests/{requestId}/reject` | Reject with a required reason |

Closure requests pause account operations while pending. Approval requires a zero balance and rechecks eligibility under a database transaction; rejected requests restore the account to active status. Closed accounts and transaction history are retained.



for duplicate 

cd D:\newgenproject\banking-transaction-system
.\mvnw.cmd "-Dtest=BankingTransactionServiceIntegrationTest#duplicateTransactionIdCannotApplyTheBalanceUpdateTwice+simultaneousRequestsWithTheSameTransactionIdOnlyUpdateTheBalanceOnce" test

performace simulation: 

for 1 same goes for 5 10 20

cd D:\newgenproject\banking-transaction-system
.\mvnw.cmd "-Dtest=TransactionPerformanceSimulationTest" "-DrunPerformanceSimulation=true" "-Dperformance.transactionsPerWorkload=50000" "-Dperformance.workerCount=1" test

integration testing :

Set-Location D:\newgenproject\banking-transaction-system
.\mvnw.cmd "-Dtest=BankingTransactionServiceIntegrationTest" test


concurrent testing :

.\mvnw.cmd "-Dtest=BankingTransactionServiceIntegrationTest#concurrentWithdrawalsCannotOverdrawTheAccount" test