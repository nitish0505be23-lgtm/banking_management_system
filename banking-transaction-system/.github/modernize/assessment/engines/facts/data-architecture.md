# Data Architecture & Persistence Layer

The banking system uses a single PostgreSQL database with eleven JPA entities managed by Hibernate. The application stores customer, account, application, transaction, audit, and private account-holder profile-photo data; the startup SQL script contains compatibility adjustments rather than the complete table DDL.

## Database Configuration

| Service/Module | DB Type | Profile | Driver | Connection | Migration Tool |
|---|---|---|---|---|---|
| Banking transaction system | PostgreSQL | Default application configuration; no separate database profiles found | PostgreSQL JDBC driver | Externalizable JDBC URL and credentials; local default points to `banking_system` | No dedicated migration framework found; Hibernate updates entity tables and `src/main/resources/schema.sql` applies startup adjustments |

`src/main/resources/schema.sql` is the single source-controlled SQL script. Its `@@` statement separator is required for the PostgreSQL procedural blocks. `target/classes/schema.sql` is a generated build copy and should not be edited directly.

## Data Ownership per Service

| Service | Tables Owned | ORM Framework | Caching | Notes |
|---|---|---|---|---|
| User and authentication | `app_users`, `user_profile_photos` | Spring Data JPA / Hibernate | None found | User identity and login data; each photo is privately associated with its account holder |
| Account management | `accounts` | Spring Data JPA / Hibernate | None found | Account ownership references `app_users`; optional one-to-one association to an account application |
| Account applications | `account_applications`, `account_application_history`, `account_closure_requests`, `account_closure_history` | Spring Data JPA / Hibernate | None found | Owns application and closure lifecycle records |
| Transactions | `account_transactions`, `failed_transaction`, `transaction_audit` | Spring Data JPA / Hibernate | None found | Successful transaction and failure/audit records |
| Administration and audit | `admin_audit_logs` | Spring Data JPA / Hibernate | None found | Administrative actions recorded independently |

All modules share the same application database; these are code ownership areas within one application, not isolated services or databases.

## Entity Model

<!-- mermaid-checked: every attribute is `<type> <name> [<key>] ["<description>"]` with at most one of PK/FK/UK, no \n in descriptions, no {} in descriptions, every relationship label is double-quoted -->
```mermaid
erDiagram
    app_users ||--o{ accounts : "owns"
    app_users ||--o| user_profile_photos : "has profile photo"
    app_users ||--o{ account_applications : "submits"
    account_applications ||--o{ account_application_history : "has history"
    account_applications o|--o| accounts : "may create"
    accounts ||--o{ account_closure_requests : "has closure requests"
    account_closure_requests ||--o{ account_closure_history : "has history"
    accounts o|--o{ account_transactions : "source account"
    accounts o|--o{ account_transactions : "destination account"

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
```

The diagram shows JPA-mapped relationships. `failed_transaction.customer_id`, `from_account_id`, and `to_account_id`, and the identifier fields in `transaction_audit` are scalar values rather than mapped JPA relationships; no foreign-key relationship is declared for them in the entity classes.

Entity source files:

| Entity | Source |
|---|---|
| `app_users` | `src/main/java/com/banking/banking_transaction_system/user/entity/UserEntity.java` |
| `user_profile_photos` | `src/main/java/com/banking/banking_transaction_system/user/profile/entity/UserProfilePhoto.java` |
| `accounts` | `src/main/java/com/banking/banking_transaction_system/account/entity/Account.java` |
| `account_applications` | `src/main/java/com/banking/banking_transaction_system/account/application/entity/AccountApplication.java` |
| `account_application_history` | `src/main/java/com/banking/banking_transaction_system/account/application/entity/AccountApplicationHistory.java` |
| `account_closure_requests` | `src/main/java/com/banking/banking_transaction_system/account/application/entity/AccountClosureRequest.java` |
| `account_closure_history` | `src/main/java/com/banking/banking_transaction_system/account/application/entity/AccountClosureHistory.java` |
| `account_transactions` | `src/main/java/com/banking/banking_transaction_system/transaction/entity/AccountTransaction.java` |
| `failed_transaction` | `src/main/java/com/banking/banking_transaction_system/transaction/entity/FailedTransaction.java` |
| `transaction_audit` | `src/main/java/com/banking/banking_transaction_system/transaction/entity/TransactionAudit.java` |
| `admin_audit_logs` | `src/main/java/com/banking/banking_transaction_system/admin/audit/entity/AdminAuditLog.java` |

Transactional boundaries are implemented in service methods with Spring `@Transactional`. No application cache, Hibernate second-level cache, or cache provider was found. KYC identifiers are stored as ciphertext fields in account applications.

Profile photos are stored in a separate PostgreSQL `BYTEA` table keyed by the authenticated user ID. Only JPG and PNG uploads are accepted, normalized through image decoding, limited to 2 MB and 2048 by 2048 pixels, and served through an authenticated no-store endpoint.

## Key Repository Methods

| Service | Repository | Notable Methods | Purpose |
|---|---|---|---|
| User and authentication | `UserRepository` | `findByEmailIgnoreCase`, `findByIdForUpdate`, `searchAdminUsers`, `dailyRegistrationsSince` | Case-insensitive identity lookup, locked user access, filtered administration, and registration reporting |
| Account management | `AccountRepository` | `findByIdAndCustomer_Id`, `findAllByCustomer_IdOrderByCreatedAtDescIdDesc`, `findByApplication_Id`, `searchAdminAccounts`, `dailyAccountsSince`, `findAllByIdForUpdate` | Owner-scoped account access, application association, filtered administration, reporting, and ordered row locking |
| Account applications | `AccountApplicationRepository` | `existsByActiveApplicantId`, `findAllByApplicant_IdOrderBySubmittedAtDesc`, `search`, `findByIdForUpdate` | Active-application check, applicant history, filtered review queue, and locked review updates |
| Account applications | `AccountApplicationHistoryRepository` | `findAllByApplication_IdOrderByChangedAtAsc` | Chronological application status history |
| Account applications | `AccountClosureRequestRepository` | `findAllByAccount_Customer_IdOrderByRequestedAtDesc`, `search`, `findByIdForUpdate` | Customer closure-request history, filtered administration, and locked review updates |
| Account applications | `AccountClosureHistoryRepository` | `findAllByClosureRequest_IdOrderByChangedAtAsc` | Chronological closure status history |
| Transactions | `AccountTransactionRepository` | `searchAdminTransactions`, `findByFromAccount_IdOrToAccount_IdOrderByCreatedAtDesc`, `dailyActivitySince`, `dailyAmountsByType`, `findAccountsWithMoreThanTransactions`, `deleteAllByAccountIds` | Filtered transaction search, account activity, aggregate reporting, transaction volume reporting, and account-related cleanup |
| Transactions | `TransactionAuditRepository` | `findAllByCustomerId`, `countByCustomerId` | Customer transaction audit retrieval and counts |
| Transactions | `FailedTransactionRepository` | `findAllByCustomerId`, `searchAdminFailures`, `countFailuresByReason`, `deleteAllByCustomerId` | Customer failure history, filtered failure search, grouped failure reporting, and cleanup |
| Administration and audit | `AdminAuditLogRepository` | Standard CRUD only | Persistence for administrative audit records |

Standard CRUD operations inherited from `JpaRepository` are omitted.

## Caching Strategy

No cache provider, cache annotations, TTL configuration, or cache-aside/read-through pattern was found in the inspected source. Database reads and writes use Spring Data JPA and Hibernate directly.

## Data Ownership Boundaries

The application uses a shared PostgreSQL database with logical ownership by application module. JPA relationships connect users to profile photos, accounts, and applications; applications to their histories and optional account; accounts to closure requests and transactions; and closure requests to their histories. Transaction audit and failed transaction records retain related identifiers as scalar values; these fields are not declared as database foreign-key mappings in the entity model. There is no separate service database or cross-service API data access pattern in this single-application repository.

### Data Classification & Sensitivity

| Entity | Sensitive Fields | Classification (PII/PHI/PCI/None) | Controls in Place |
|---|---|---|---|
| `app_users` | `full_name`, `email` | PII | No field-level encryption or masking is evident in the entity. Database-level encryption at rest is not established by the repository configuration. Password is stored as a hash, not plaintext. |
| `user_profile_photos` | `image_data` | PII | Private authenticated retrieval; JPEG/PNG content is validated and normalized. Database-level encryption at rest is not established by repository configuration. |
| `accounts` | `account_number` | PII / financial identifier | Application logging includes an account-number masking component; entity-level encryption or database-at-rest controls are not evident here. |
| `account_applications` | `full_name`, `email`, `date_of_birth`, `phone_number`, `residential_address`, `pan_ciphertext`, `aadhaar_ciphertext`, `reviewed_by` | PII | PAN and Aadhaar values are persisted in ciphertext fields and an application KYC encryption service exists. Other listed PII is stored as ordinary entity fields; database-level encryption at rest is not established by repository configuration. |
| `account_closure_requests` | `reviewed_by` and account association | PII / financial association | No field-level masking or encryption is evident in the entity. |
| `account_application_history` | `actor_email` | PII | No field-level masking or encryption is evident in the entity. |
| `account_closure_history` | `actor_email` | PII | No field-level masking or encryption is evident in the entity. |
| `failed_transaction` | Customer/account identifiers, destination account number, failure details | PII / financial metadata | No field-level masking or encryption is evident in the entity. |
| `transaction_audit` | Customer/account identifiers and transaction amounts | PII / financial metadata | No field-level masking or encryption is evident in the entity. |
| `admin_audit_logs` | `actor_email`, entity identifier, description | PII / operational audit data | No field-level masking or encryption is evident in the entity. |

No PHI or payment-card data fields were identified in the inspected entity model.
