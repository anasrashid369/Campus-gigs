# Campus Gigs

Campus Gigs is a JavaFX desktop marketplace where students post small paid
tasks (gigs) and other students apply to do them. Payment uses **simulated
tokens**: the client's tokens are held in escrow when a freelancer is hired and
released when the work is approved, with every movement written to a ledger.
No real money is involved.

Group G06, BSE-5B.

## Tech stack

| Item       | Choice                                                     |
|------------|------------------------------------------------------------|
| Language   | Java 17, JavaFX 21 (screens styled with one CSS file)      |
| Database   | MySQL 8.0.16+ through Hibernate ORM 6.6 (HQL with named parameters) |
| Build      | Maven                                                      |
| Tests      | JUnit 5, Mockito                                           |
| Patterns   | State, Strategy, Factory, Observer, DAO, limited Singleton |

## Prerequisites

- JDK 17 or newer: `java -version`
- Maven 3.8 or newer: `mvn -v`
- MySQL Server 8.0.16 or newer: `mysql --version`
  (older versions ignore `CHECK` constraints, which the wallet rules rely on)
- Git

On Ubuntu / Debian:

```bash
sudo apt update && sudo apt install -y git mysql-server maven openjdk-17-jdk
sudo systemctl enable --now mysql
```

On Windows, install the JDK, Apache Maven and MySQL Installer (Server + Workbench),
and add the Maven and MySQL `bin` folders to `PATH`.

## Setup

1. Clone the repository and switch to `develop`:

   ```bash
   git clone https://github.com/anasrashid369/Campus-gigs.git
   cd Campus-gigs
   git checkout develop
   ```

2. Create a database user (pick your own password and never commit it):

   ```bash
   sudo mysql -e "CREATE USER IF NOT EXISTS 'campus_user'@'localhost' IDENTIFIED BY 'CHOOSE_A_PASSWORD'; GRANT ALL PRIVILEGES ON campus_gigs.* TO 'campus_user'@'localhost'; FLUSH PRIVILEGES;"
   ```

3. Create your local configuration:

   ```bash
   cp config/config.example.properties config/config.properties
   ```

   Edit `config/config.properties` and set `db.user` and `db.password`.
   This file is git-ignored.

4. Build the database (the schema script creates the `campus_gigs` database itself):

   ```bash
   sudo mysql < db/01_schema.sql
   sudo mysql < db/02_seed.sql
   ```

   Then run any scripts in `db/changes/` in number order. On Windows use
   `mysql -u root -p < db/01_schema.sql`, or open each file in MySQL Workbench and run it.

   The seed adds the platform settings, the default categories and skills, and one
   administrator account (`admin@campusgigs.local`). The admin password is shared
   in the group chat, not in the repository.

5. Optional: load the demo data (two clients, four freelancers and a gig in every status,
   all with the password `Demo1234`). Run it once, on a fresh database:

   ```bash
   sudo mysql < db/03_demo_data.sql
   ```

   The script ends with a check query that must print nothing. The accounts and a 12-minute
   walkthrough are in [docs/demo-script.md](docs/demo-script.md).

6. To reset the database at any time (then load the demo data again if you want it):

   ```bash
   sudo mysql -e "DROP DATABASE IF EXISTS campus_gigs;"
   sudo mysql < db/01_schema.sql
   sudo mysql < db/02_seed.sql
   ```

## How to run

```bash
mvn test                  # all unit tests; database tests skip if config.properties is missing
mvn -q compile exec:java  # starts the application (com.campusgigs.Main)
```

## Using the application

The [user guide](docs/user-guide.md) explains every screen for clients, freelancers and
administrators, and how a gig moves from Open to Approved. The
[demo script](docs/demo-script.md) is a walkthrough of all three roles with the demo data.

Main features:

- Accounts with three roles (client, freelancer, administrator); suspended or deactivated
  accounts cannot log in.
- Gigs with a category, skills, budget and deadline; search and four sort orders for
  freelancers; one hired freelancer per gig.
- Simulated tokens: top-up through `SimulatedPaymentGateway`, escrow on hire, payout minus a
  platform fee on approval, refunds, withdrawals, and a ledger row for every movement.
- Revisions, disputes decided by an administrator, and reviews of approved gigs.
- Notifications for every step, with an unread count in the header.
- Administrator screens for users, categories, skills, settings, monitoring and reports
  with CSV export.

## Project structure

```
pom.xml
config/config.example.properties   template for the local config.properties
db/01_schema.sql                   all tables, keys and CHECK constraints
db/02_seed.sql                     settings, admin account, categories, skills
db/03_demo_data.sql                optional demo accounts, gigs, wallets and ledger
db/changes/                        numbered change scripts, e.g. 003_add_dispute_notes.sql
docs/                              proposal, implementation plan, team setup, status log
docs/user-guide.md                 how to use every screen
docs/demo-script.md                demo accounts and walkthrough
src/main/java/com/campusgigs/
  Main.java                        application entry point
  presentation/                    JavaFX screens: auth, client, freelancer, admin, common
src/main/resources/com/campusgigs/presentation/campus-gigs.css   colours, fonts and spacing of every screen
  service/                         service interfaces; implementations in service/impl
  dao/                             DAO interfaces and TransactionManager; Hibernate classes in dao/hibernate
  model/                           domain records and enums matching the schema
  dto/                             data passed from services to screens
  pattern/                         factory, strategy, state and observer (EventBus) code
  payment/                         PaymentGateway and SimulatedPaymentGateway
  util/                            ConfigLoader, CsvExporter and other helpers
  exception/                       ValidationException, ResourceNotFoundException, ...
src/test/java/com/campusgigs/      tests, mirroring the main packages
```

## Layering rules

- Presentation -> Service -> DAO. Screens never call a DAO and hold no SQL or
  business rules.
- Services never import `javafx` or `java.sql`; they depend on interfaces
  (DAOs, `PaymentGateway`, `TransactionManager`), never on Hibernate classes.
- DAOs contain queries and entity-to-record mapping only. Queries are HQL with
  named parameters, never built from user input. Entities live in
  `dao.hibernate.entity`; screens and services only see `model/` records and DTOs.
- Every multi-step database change runs inside `transactions.call(...)`; every
  token movement updates the wallet and writes a ledger row in the same transaction.
- Screens receive DTOs, never `model/` records, and never a password hash.
- Role checks happen in the service, not only by hiding buttons.
- JavaFX: change screens only on the JavaFX Application Thread and run database calls
  with `BasePanel.runInBackground(...)`. Style with CSS classes from `campus-gigs.css`,
  not colours or fonts in Java code.
- Services publish events with `EventBus.getInstance().publish(...)` only after their
  transaction has committed. Event names: `ApplicationSubmitted`,
  `ApplicationWithdrawn`, `FreelancerHired`, `WorkSubmitted`, `WorkApproved`,
  `RevisionRequested`, `DisputeRaised`, `DisputeResolved`, `WalletToppedUp`,
  `ReviewPosted`.
- Never edit `db/01_schema.sql` or a shared seed script; add a numbered script in
  `db/changes/` and tell the group.

## Branch and commit rules

- `main`: stable, demo-ready; receives `develop` at the end of a phase when all
  three agree.
- `develop`: integration branch; must always compile and pass `mvn test`.
- `feature/<name>-<topic>`: one task each, branched from the latest `develop`,
  deleted after merging.
- Commit messages: `type(scope): short description`, where type is `feat`, `fix`,
  `test`, `docs`, `refactor` or `chore`.
- Stage only your own files and check `git status --short` before committing. It must
  never list `config/config.properties`, `target/` or IDE folders.
- Merge with `git merge --no-ff` into an up-to-date `develop`, run `mvn test`, then
  push. Stop and discuss together if a conflict touches money, state or schema code.

The full step-by-step workflow is in [docs/team_setup.md](docs/team_setup.md).

## Team and ownership

| Member           | Area                                                         | Main packages / classes |
|------------------|--------------------------------------------------------------|-------------------------|
| Muhammad Huzaifa | Database, wallet, escrow, ledger, gig lifecycle, disputes     | `db/01_schema.sql`, `dao.hibernate` base classes, `WalletService`, `TransactionService`, `payment`, gig state machine, `DisputeService` |
| Abdullah Rasheed | Accounts, UI shell, gigs, applications, admin monitoring   | `AuthService`, `UserService`, `SessionManager`, `GigService`, `ApplicationService`, main frame and dashboards |
| Muhammad Anas    | Notifications, admin tools, reviews, profiles, reports, docs  | `EventBus` and events, `NotificationService`, `AdminService`, `SettingsService`, `ReviewService`, `ReportService`, `CsvExporter`, `db/02_seed.sql`, README |

## Troubleshooting

| Problem | Fix |
|---------|-----|
| `Configuration file not found: config/config.properties` | Copy `config/config.example.properties` to `config/config.properties` and fill in your MySQL user and password. |
| `Access denied for user ...` | The user or password in `config.properties` does not match MySQL. Re-run the `CREATE USER ... GRANT` command from setup step 2, then check both values. |
| Negative balances are accepted, or `CHECK` rules seem to do nothing | MySQL is older than 8.0.16. Upgrade MySQL, then reset the database. |
| `Unknown database 'campus_gigs'` | Run `db/01_schema.sql` first; it creates the database. |
| Seed fails with `Table ... doesn't exist` | The schema was not loaded. Reset the database (setup step 6). |
