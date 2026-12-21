# Data Architecture & Persistence Layer

The banking system uses a single PostgreSQL database with eleven JPA entities managed by Hibernate. The application stores customer, account, application, transaction, audit, and private account-holder profile-photo data; the startup SQL script contains compatibility adjustments rather than the complete table DDL.

## Database Configuration

| Service/Module | DB Type | Profile | Driver | Connection | Migration Tool |
|---|---|---|---|---|---|
| Banking transaction system | PostgreSQL | Default application configuration; no separate database profiles found | PostgreSQL JDBC driver | Externalizable JDBC URL and credentials; local default points to `banking_system` | No dedicated migration framework found; Hibernate updates entity tables and `src/main/resources/schema.sql` applies startup adjustments |

`src/main/resources/schema.sql` is the single source-controlled SQL script. Its `@@` statement separator is required for the PostgreSQL procedural blocks. `target/classes/schema.sql` is a generated build copy and should not be edited directly.

## Data Ownership per Service

| Service | Tables Owned | ORM Framework | Caching | Notes |
| User and authentication | `app_users`, `user_profile_photos` | Spring Data JPA / Hibernate | None found | User identity and login data; each photo is privately associated with its account holder |
| Account management | `accounts` | Spring Data JPA / Hibernate | None found | Account ownership references `app_users`; optional one-to-one association to an account application |
| Account applications | `account_applications`, `account_application_history`, `account_closure_requests`, `account_closure_history` | Spring Data JPA / Hibernate | None found | Owns application and closure lifecycle records |
| Transactions | `account_transactions`, `failed_transaction`, `transaction_audit` | Spring Data JPA / Hibernate | None found | Successful transaction and failure/audit records |
| Administration and audit | `admin_audit_logs` | Spring Data JPA / Hibernate | None found | Administrative actions recorded independently |

All modules share the same application database; these are code ownership areas within one application, not isolated services or databases.

## Entity Model


    app_users {
        bigint id PK
        string fullName
        string email UK
        string passwordHash
        timestamp createdAt
        boolean enabled
    }
    user_profile_photos {
        bigint userId PK "also FK to app_users"
        string contentType
        bytes imageData
        timestamp updatedAt
    }
    accounts {
        bigint id PK
        string accountNumber UK
        bigint customerId FK
        decimal balance
        string accountType
        string status
        bigint applicationId UK "optional reference to account_applications"
        timestamp createdAt
        timestamp updatedAt
    }
    account_applications {
        bigint id PK
        bigint applicantId FK
        bigint activeApplicantId UK
        string fullName
        string email
        date dateOfBirth
        string phoneNumber
        string residentialAddress
        string panCiphertext
        string aadhaarCiphertext
        string accountType
        decimal annualIncome
        string status
        timestamp submittedAt
        timestamp updatedAt
    }
    account_application_history {
        bigint id PK
        bigint applicationId FK
        string status
        string actorEmail
        string note
        timestamp changedAt
    }
    account_closure_requests {
        bigint id PK
        bigint accountId FK
        bigint activeAccountId UK
        string reason
        string status
        timestamp requestedAt
        timestamp updatedAt
        timestamp reviewedAt
        string reviewedBy
    }
    account_closure_history {
        bigint id PK
        bigint closureRequestId FK
        string status
        string actorEmail
        string note
        timestamp changedAt
    }
    account_transactions {
        bigint id PK
        string transactionId UK
        string transactionType
        bigint fromAccountId FK
        bigint toAccountId FK
        decimal amount
        timestamp createdAt
    }
    failed_transaction {
        bigint id PK
        bigint customerId
        string transactionType
        string transactionId
        bigint fromAccountId
        bigint toAccountId
        string destinationAccountNumber
        decimal amount
        string exceptionType
        string failureReason
        timestamp attemptedAt
    }
    transaction_audit {
        bigint id PK
        bigint customerId
        bigint accountTransactionId
        string transactionType
        bigint fromAccountId
        bigint toAccountId
        decimal amount
        string result
        timestamp createdAt
    }
    admin_audit_logs {
        bigint id PK
        string actorEmail
        string action
        string entityType
        string entityId
        string description
        timestamp createdAt
    }

