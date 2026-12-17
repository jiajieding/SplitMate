# SplitMate (BAXU 3113, Group B)

Java Swing desktop app for sharing and settling house expenses. MVC, MySQL, Maven.

## Setup (every member)
1. Install XAMPP and start **MySQL**.
2. Open phpMyAdmin → **SQL** tab → paste and run `database/splitmate_schema.sql`.
3. Open this folder in NetBeans (File → Open Project) or IntelliJ. Maven downloads the libraries.
4. If your MySQL has a password, change `src/main/resources/db.properties`.
5. Run `splitmate.Main`.

Demo logins (password for all: `password123`): `ali` (admin), `mei`, `bala`, `chao`, `dave`, `dina`.

## Structure
| Package | What goes there |
|---|---|
| `model` | Data classes. `User` is abstract; `Admin` and `Housemate` extend it. |
| `dao` | ALL SQL. One DAO per table. |
| `controller` | Rules and validation. Called by the views. |
| `view` | Swing screens only. No SQL here. |
| `util` | `DBConnection`, `PasswordHasher`, `Session`, `ValidationException` |

## Team rules
- Get the logged-in user with `Session.getCurrentUser()` (id, house id, role).
- Money is `BigDecimal`, never `double`.
- Soft delete = `UPDATE ... SET is_deleted = 1`. Always filter `is_deleted = 0` when listing.
- Controllers throw `ValidationException` with a message the view can show as is.
- Database tables use snake_case: `expense_share`, `recurring_bill`.

## Who owns what
| Member | Part |
|---|---|
| 1 | Database, login, Manage Housemates (done in this starter) |
| 2 | Add Expense, Expense List |
| 3 | Smart Settlement, Settle Up (can reuse `dao/BalanceDAO`) |
| 4 | Dashboards, Reports, JFreeChart, OpenPDF |

`AdminDashboardFrame` and `HousemateDashboardFrame` are placeholders for Member 4.
