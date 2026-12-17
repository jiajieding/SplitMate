# SplitMate

**Housemate Expense Sharing and Smart Settlement System**
BAXU 3113 Object Oriented Programming · Group B · S1G1

SplitMate is a Java Swing desktop application that lets housemates record shared expenses, split them fairly and settle debts with the fewest payments (Smart Settlement). It uses the MVC pattern, a MySQL database with 7 tables, JFreeChart for charts and OpenPDF for PDF reports.

## Team

Each member owns one part, from database to screen, so everyone can explain their own work in the video.

| Member | Part | Main tasks |
|---|---|---|
| Member 1 | Login & Housemates | Database setup, House and Housemate tables, login, add/edit/soft-delete housemates, GitHub repo |
| Member 2 | Expenses | Add Expense screen, split calculation, Expense List with search and edit |
| Member 3 | Smart Settlement | Balance calculation, settlement algorithm, Settle Up screen, Payment table |
| Member 4 | Reports | Dashboard, JFreeChart spending chart, PDF statement |

## What you need

- **JDK 17 or newer** (17, 21 and later all work; the project compiles for Java 17)
- **Eclipse IDE for Java Developers** (includes Maven support)
- **XAMPP** (MySQL and phpMyAdmin)
- **GitHub Desktop**

## Setup (first time)

1. **Get the code.** In GitHub Desktop: File → Clone repository → `SplitMate`.
2. **Start the database server.** Open the XAMPP Control Panel and click **Start** next to **Apache** and **MySQL**.
3. **Create the database.** Go to `http://localhost/phpmyadmin` → **SQL** tab → paste the whole of `database/splitmate_schema.sql` → **Go**.
4. **Open the project in Eclipse.** File → Import → Maven → **Existing Maven Projects** → choose the `SplitMate` folder → Finish. Wait for the libraries to download.
   Do not create a new Java project and copy files in: the libraries will not download.
5. **Run it.** Open `src/main/java/splitmate/Main.java` → right-click → Run As → Java Application.

If your MySQL has a password, put it in `src/main/resources/db.properties` on your computer only. **Never push a password**: this repository is public.

### Demo accounts

All passwords are `password123`.

| Username | Role |
|---|---|
| `ali` | House Admin |
| `mei`, `bala`, `chao`, `dave` | Housemate |
| `dina` | Housemate (owes RM30.00, for testing the remove warning) |

### If Eclipse shows red errors

- Library errors: right-click the project → Maven → **Update Project** → OK.
- Java version errors: Window → Preferences → Java → Installed JREs → tick a JDK 17 or newer.

## Project structure (MVC)

```
src/main/java/splitmate/
├── Main.java        starts the app on the Log In screen
├── model/           data classes: User (abstract), Admin, Housemate, House, ...
├── dao/             ALL SQL, one DAO per table: UserDAO, HouseDAO, BalanceDAO, ...
├── controller/      rules and validation: LoginController, HousemateController, ...
├── view/            Swing screens only: LoginFrame, ManageHousematesFrame, ...
└── util/            DBConnection, PasswordHasher, Session, ValidationException
database/
└── splitmate_schema.sql   creates all 7 tables + demo data
```

Database tables: `house`, `user`, `category`, `expense`, `expense_share`, `payment`, `recurring_bill`.

## Coding rules

- **SQL only in `dao` classes.** Never in screens or controllers.
- **Money is `BigDecimal`**, never `double`.
- **Soft delete**: set `is_deleted = 1` instead of deleting. Always filter `WHERE is_deleted = 0` when listing.
- **Logged-in user**: `Session.getCurrentUser()` gives the user's id, house id and role.
- **Errors**: controllers throw `ValidationException` with a message ready to show. Screens show it with `UiUtil.showWarning(...)` or `UiUtil.showError(...)`.
- **Permissions**: check `user.canManageHousemates()` / `canManageHouseSettings()` rather than comparing role strings.
- **Balances**: reuse `BalanceDAO.getNetBalance(userId)` (positive = is owed, negative = owes).
- Name things clearly and follow the style of the existing files.

## Database sync rules

Everyone has their own local database. They stay in sync through `database/splitmate_schema.sql`.

- **Structure must match** for everyone. **Test data can differ**: that is normal.
- **Changing a table?** Edit `splitmate_schema.sql` (not only phpMyAdmin), test it, push it, and tell the group. Also post the `ALTER TABLE` line in the group chat so others can run just that line and keep their test data.
- **Someone changed the database?** Pull, then either run their `ALTER TABLE` line or re-run the whole SQL file.
- **Re-running the SQL file resets the database** to the demo data. Demo data the whole group needs goes in the `INSERT` section at the bottom of the file.
- **Tell the group before editing the SQL file**, so two people don't edit it at the same time.

## GitHub workflow

1. **Before you start:** Fetch origin → Pull.
2. **After each small piece of work:** tick your changed files, write a clear summary (e.g. `Add edit housemate dialog`), Commit to main, then **Push origin**.
3. Push small and often, at least once a day.
4. Got a conflict? Don't force anything. Ask Member 1 (repo owner) first.

## Status

| Screen | Owner | Status |
|---|---|---|
| Log In | Member 1 | Done |
| Manage Housemates | Member 1 | Done |
| Add Expense | Member 2 | To do |
| Expense List | Member 2 | To do |
| Recurring Bills | Not assigned yet | To do |
| Manage Categories | Not assigned yet | To do |
| Settle Up (Smart Settlement) | Member 3 | To do |
| Housemate Dashboard | Member 4 | Placeholder |
| Admin Dashboard | Member 4 | Placeholder |
| Reports + PDF export | Member 4 | To do |
