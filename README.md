# BANKFLOW Banking System

BANKFLOW is a banking application with a React frontend and a Spring Boot backend. The backend uses Java 17, Maven, Spring Data JPA, Spring Security, and PostgreSQL.

## PostgreSQL setup

Create the PostgreSQL database before starting the backend:


The backend connection for project

$env:DATABASE_URL = "jdbc:postgresql://localhost:5432/banking_system"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "Nitish@123"

## Run the application
##backend :  

cd D:\newgenproject\banking-transaction-system
.\mvnw.cmd spring-boot:run


In another terminal, start the React frontend:

cd D:\newgenproject\banking-transaction-system\frontend
then npm run dev

#The frontend runs on port 5173 and the backend on port 8080.

## Transaction tests and performance simulation

Run the JUnit 5 backend tests against the configured PostgreSQL database:


cd D:\newgenproject\banking-transaction-system
.\mvnw.cmd test


The 50,000-transaction-per-workload simulation is opt-in and is not run by the normal test command. Run it against a dedicated PostgreSQL database with in terminal with cmd :   


.\mvnw.cmd -Dtest=TransactionPerformanceSimulationTest -DrunPerformanceSimulation=true test


It compares 1, 5, 10, and 20 workers and writes `target/performance-summary.md`. Each workload executes at least 50,000 transactions.

## Banking dashboard and APIs

After signup or login, the React dashboard shows the customer's accounts and balance, supports opening another account. It also provides demo deposits and withdrawals. Deposits create test funds in the local  no real money is moved and no external payment provider is connected so far .......

Signup returns the customer information and the automatically created account. Authenticated customers can call:

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/accounts` | List the authenticated customer's accounts |
| POST | `/api/accounts` | Open another savings or current account |
| GET | `/api/accounts/{accountId}` | Retrieve an owned account |
| GET | `/api/accounts/my-account` | Retrieve the customer's account |
| GET | `/api/accounts/balance` | Retrieve the customer's account number and balance |
| GET | `/api/accounts/details` | Retrieve detailed account information |
| GET | `/api/accounts/{accountId}/transactions` | List activity for an owned account |
| POST | `/api/accounts/{accountId}/deposit` | Add demo funds |
| POST | `/api/accounts/{accountId}/withdraw` | Withdraw demo funds |
| POST | `/api/transfers` | Transfer funds between BANKFLOW accounts |



So far this is done the next step is to test all the given parameters in the ppt shows in meeting.....!!

