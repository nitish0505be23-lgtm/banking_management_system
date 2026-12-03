# Project Structure Guide

This guide describes where the main parts of BANKFLOW live, including its module-based, layered backend packages.

## Repository map

```text
banking_management_system/
├── README.md                         # Setup, run instructions, workflows, and API overview
├── package-lock.json                 # Repository-level npm lock file
├── docs/
│   └── PROJECT_STRUCTURE.md          # This folder and code navigation guide
├── .github/modernize/                # Modernization workflow files
├── .vscode/settings.json             # Workspace editor settings
└── banking-transaction-system/       # Backend project and its paired frontend
    ├── pom.xml                        # Java dependencies and Maven build configuration
    ├── mvnw / mvnw.cmd                # Maven wrapper for Linux/macOS and Windows
    ├── src/
    │   ├── main/
    │   │   ├── java/com/banking/banking_transaction_system/
    │   │   │   ├── auth/
    │   │   │   │   ├── controller/   # Signup, login, and session endpoints
    │   │   │   │   ├── dto/          # Authentication requests and responses
    │   │   │   │   ├── exception/    # Authentication exceptions
    │   │   │   │   ├── security/     # Spring Security and session configuration
    │   │   │   │   └── service/      # Authentication and UserDetails loading
    │   │   │   ├── user/
    │   │   │   │   ├── entity/       # Customer persistence model
    │   │   │   │   └── repository/   # Customer queries and persistence
    │   │   │   ├── account/
    │   │   │   │   ├── controller/   # Account endpoints
    │   │   │   │   ├── dto/          # Account API requests and responses
    │   │   │   │   ├── entity/       # Account persistence model
    │   │   │   │   ├── enums/        # Account type and status
    │   │   │   │   ├── exception/    # Account-domain exceptions
    │   │   │   │   ├── repository/   # Account queries and locking
    │   │   │   │   ├── service/      # Account operations and account number generation
    │   │   │   │   └── application/  # Account opening and closure workflows
    │   │   │   │       ├── controller/
    │   │   │   │       ├── dto/
    │   │   │   │       ├── entity/
    │   │   │   │       ├── enums/
    │   │   │   │       ├── repository/
    │   │   │   │       └── service/
    │   │   │   ├── transaction/
    │   │   │   │   ├── controller/   # Transfer endpoint
    │   │   │   │   ├── dto/          # Transaction requests and responses
    │   │   │   │   ├── entity/       # Transaction and audit records
    │   │   │   │   ├── enums/        # Transaction type
    │   │   │   │   ├── exception/    # Transaction-specific exceptions
    │   │   │   │   ├── repository/   # Transaction persistence and queries
    │   │   │   │   └── service/      # Transaction processing and in-flight tracking
    │   │   │   ├── admin/
    │   │   │   │   ├── audit/
    │   │   │   │   │   ├── entity/
    │   │   │   │   │   └── repository/
    │   │   │   │   ├── controller/   # Admin APIs
    │   │   │   │   ├── dashboard/
    │   │   │   │   │   ├── dto/
    │   │   │   │   │   └── service/
    │   │   │   │   └── service/      # Admin access and management
    │   │   │   ├── common/
    │   │   │   │   └── exception/    # Cross-module REST exception handler
    │   │   │   ├── logging/          # Request context and application status logging
    │   │   │   └── BankingTransactionSystemApplication.java
    │   │   └── resources/
    │   │       ├── application.properties # Runtime settings and logging configuration
    │   │       ├── schema.sql              # Database initialization and compatibility SQL
    │   │       ├── static/                 # Backend-served static resources
    │   │       └── templates/              # Backend-served templates
    │   └── test/java/com/banking/banking_transaction_system/
    │       ├── account/             # Account and transaction tests
    │       ├── admin/                # Admin access and API tests
    │       ├── auth/                 # Authentication tests
    │       └── BankingTransactionSystemApplicationTests.java
    └── frontend/
        ├── package.json              # Frontend dependencies and Vite scripts
        ├── package-lock.json          # Exact frontend dependency versions
        ├── index.html                # Browser entry page
        ├── vite.config.js             # Frontend development/build configuration
        ├── tailwind.config.js         # Tailwind CSS configuration
        ├── postcss.config.js          # CSS processing configuration
        └── src/
            ├── main.jsx               # React application entry point
            ├── App.jsx                # Top-level application and page routing
            ├── AccountDashboard.jsx   # Customer account screens
            ├── AdminDashboard.jsx     # Admin dashboard screens
            ├── AdminModules.jsx       # Admin feature modules
            ├── authApi.js             # Authentication API calls
            ├── accountApi.js          # Account API calls
            ├── adminApi.js            # Admin API calls
            └── index.css              # Global styles
```

Generated or installed directories such as `target/`, `node_modules/`, and `dist/` are build output or dependencies, not source code.

## Where to make a change

| Change | Start here |
| --- | --- |
| Add or change an API route | The relevant module's `controller/` package |
| Change banking or workflow rules | The relevant module's `service/` package |
| Change database mapping or queries | The module's `entity/` and `repository/` packages |
| Change an API payload | `account/dto/`, `transaction/dto/`, or workflow DTO packages |
| Change account application or closure behavior | `account/application/` |
| Change authentication or authorization | `auth/security/`, `auth/service/`, or `admin/service/` |
| Change database initialization | `src/main/resources/schema.sql` |
| Change backend runtime configuration | `src/main/resources/application.properties` |
| Change a customer or admin screen | `frontend/src/` |
| Change frontend API requests | `frontend/src/*Api.js` |
| Add or update backend verification | The matching package under `src/test/java/` |

## Request flow

The typical browser-to-database path is:

```text
React screen -> frontend API module -> Spring controller -> service -> repository/entity -> PostgreSQL
```

Controllers translate HTTP requests into service calls. Services own business rules and transaction boundaries. Repositories handle persistence. Entities represent stored records, while DTOs define data exchanged with the frontend. Tests are grouped by the backend feature they verify.
