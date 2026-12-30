# SplitMate

**Housemate Expense Sharing and Smart Settlement System**
BAXU 3113 Object Oriented Programming · Group B · S1G1

SplitMate is a Java Swing desktop application that lets housemates record shared expenses, split them fairly and settle debts with fewer payments (Smart Settlement). It uses the MVC pattern, a MySQL database with 7 tables, JFreeChart for charts and OpenPDF for PDF reports.

## Team

Each member owns one part, from database to screen, so everyone can explain their own work in the video.

| Name | Part | Main tasks |
|---|---|---|
| Jiajie | Login & Housemates | Database setup, House and Housemate tables, login, add/edit/soft-delete housemates, Recurring Bills, Manage Categories, GitHub repo |
| Weiyu | Expenses | Add Expense screen, split calculation, Expense List with search and edit |
| Zhiyee | Smart Settlement | Balance calculation, settlement algorithm, Settle Up screen, Payment table |
| Kamali | Reports | Dashboard, JFreeChart spending chart, PDF statement |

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
5. **Optional: load the demo data.** Run `database/splitmate_demo_data.sql` in the same way for two months of sample expenses. It replaces all current data, and `dina` becomes a former housemate who cannot log in.
6. **Run it.** Open `src/main/java/splitmate/Main.java` → right-click → Run As → Java Application.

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
├── splitmate_schema.sql      creates all 7 tables + starter data
└── splitmate_demo_data.sql   two months of sample data for the presentation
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
4. Got a conflict? Don't force anything. Ask Jiajie (repo owner) first.

## Status

| Screen | Owner | Status |
|---|---|---|
| Log In | Jiajie | Done |
| Manage Housemates | Jiajie | Done |
| Recurring Bills | Jiajie | Done |
| Manage Categories | Jiajie | Done |
| Add Expense | Weiyu | Done |
| Expense List | Weiyu | Done |
| Settle Up (Smart Settlement) | Zhiyee | Done |
| Housemate Dashboard | Kamali | Done |
| Admin Dashboard | Kamali | Done |
| Reports + PDF export | Kamali | Done |

### How Recurring Bills work

- The admin adds a bill (e.g. House Rent, RM2,000, due on the 5th, paid by Ali) and chooses whether it starts this month or next month.
- **Every login** checks for bills due this month and adds them to Expenses, split equally between all current housemates. If nobody logged in for a while, missed months (up to 12) are added too.
- Each created expense stores its bill (`expense.recurring_bill_id`) and the month billed (`expense.bill_month`), so it is never added twice, even if someone edits its date. Deleting it in the Expense List skips that month.
- Editing a bill changes the months not created yet. Removing a bill keeps the expenses already created.
- After the due date, housemates (except the payer) who still owe money are shown as **Overdue**. Dashboards can call `RecurringBillController.getOverdueHousemates()`.
- A housemate who pays a recurring bill can't be removed until the bill gets a new payer. A category used by a recurring bill can't be removed.
