-- =============================================================
-- SplitMate database (BAXU 3113, Group B)
-- Owner: Jiajie (database setup)
-- Run this whole file once in phpMyAdmin (SQL tab) or MySQL Workbench.
-- WARNING: it drops and recreates the splitmate database.
-- =============================================================

DROP DATABASE IF EXISTS splitmate;
CREATE DATABASE splitmate CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE splitmate;

-- 1. House ---------------------------------------------------
CREATE TABLE house (
    house_id    INT AUTO_INCREMENT PRIMARY KEY,
    house_name  VARCHAR(100) NOT NULL,
    address     VARCHAR(255),
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. User (role decides Admin or Housemate) -----------------
CREATE TABLE user (
    user_id        INT AUTO_INCREMENT PRIMARY KEY,
    house_id       INT NOT NULL,
    full_name      VARCHAR(100) NOT NULL,
    username       VARCHAR(30)  NOT NULL UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,          -- "salt:hash", never plain text
    role           ENUM('ADMIN','HOUSEMATE') NOT NULL DEFAULT 'HOUSEMATE',
    is_deleted     TINYINT(1) NOT NULL DEFAULT 0,  -- soft delete
    deleted_at     DATETIME NULL,
    created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (house_id) REFERENCES house(house_id)
);

-- 3. Category ------------------------------------------------
CREATE TABLE category (
    category_id  INT AUTO_INCREMENT PRIMARY KEY,
    house_id     INT NOT NULL,
    name         VARCHAR(50) NOT NULL,
    is_deleted   TINYINT(1) NOT NULL DEFAULT 0,
    FOREIGN KEY (house_id) REFERENCES house(house_id)
);

-- 4. RecurringBill (Jiajie) ------------------------------
CREATE TABLE recurring_bill (
    recurring_bill_id  INT AUTO_INCREMENT PRIMARY KEY,
    house_id           INT NOT NULL,
    name               VARCHAR(100) NOT NULL,
    amount             DECIMAL(10,2) NOT NULL,
    due_day            TINYINT NOT NULL,           -- 1 to 28
    category_id        INT NOT NULL,
    payer_id           INT NOT NULL,               -- e.g. Ali, the main tenant
    split_type         ENUM('EQUAL','CUSTOM','PERCENTAGE') NOT NULL DEFAULT 'EQUAL',
    start_month        DATE NULL,                  -- first month to bill (1st of that month)
    is_deleted         TINYINT(1) NOT NULL DEFAULT 0,
    FOREIGN KEY (house_id)    REFERENCES house(house_id),
    FOREIGN KEY (category_id) REFERENCES category(category_id),
    FOREIGN KEY (payer_id)    REFERENCES user(user_id)
);

-- 5. Expense (Weiyu) --------------------------------------
CREATE TABLE expense (
    expense_id         INT AUTO_INCREMENT PRIMARY KEY,
    house_id           INT NOT NULL,
    paid_by            INT NOT NULL,
    category_id        INT NOT NULL,
    description        VARCHAR(150) NOT NULL,
    amount             DECIMAL(10,2) NOT NULL,
    expense_date       DATE NOT NULL,
    split_type         ENUM('EQUAL','CUSTOM','PERCENTAGE') NOT NULL DEFAULT 'EQUAL',
    recurring_bill_id  INT NULL,
    bill_month         DATE NULL,                  -- month billed (1st of month), only for recurring bills
    is_deleted         TINYINT(1) NOT NULL DEFAULT 0,
    created_at         TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (house_id)          REFERENCES house(house_id),
    FOREIGN KEY (paid_by)           REFERENCES user(user_id),
    FOREIGN KEY (category_id)       REFERENCES category(category_id),
    FOREIGN KEY (recurring_bill_id) REFERENCES recurring_bill(recurring_bill_id)
);

-- 6. ExpenseShare: how much each person owes for one expense --
CREATE TABLE expense_share (
    share_id      INT AUTO_INCREMENT PRIMARY KEY,
    expense_id    INT NOT NULL,
    user_id       INT NOT NULL,
    share_amount  DECIMAL(10,2) NOT NULL,
    percentage    DECIMAL(5,2) NULL,              -- only for PERCENTAGE splits
    FOREIGN KEY (expense_id) REFERENCES expense(expense_id),
    FOREIGN KEY (user_id)    REFERENCES user(user_id)
);

-- 7. Payment (Zhiyee: Smart Settlement) --------------------
CREATE TABLE payment (
    payment_id    INT AUTO_INCREMENT PRIMARY KEY,
    house_id      INT NOT NULL,
    from_user_id  INT NOT NULL,
    to_user_id    INT NOT NULL,
    amount        DECIMAL(10,2) NOT NULL,
    status        ENUM('PENDING','PAID') NOT NULL DEFAULT 'PENDING',
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    paid_at       DATETIME NULL,
    FOREIGN KEY (house_id)     REFERENCES house(house_id),
    FOREIGN KEY (from_user_id) REFERENCES user(user_id),
    FOREIGN KEY (to_user_id)   REFERENCES user(user_id)
);

-- =============================================================
-- Demo data (matches the proposal). Every password: password123
-- =============================================================
INSERT INTO house (house_name, address) VALUES ('Vista Apartments', 'Melaka');

INSERT INTO user (house_id, full_name, username, password_hash, role) VALUES
(1, 'Ali',  'ali',  '5jdJAa10e8zh7cyS0DX8iw==:KrEBONi/u1VodSopnNd+Hft280xTv3wfG530eUee+no=', 'ADMIN'),
(1, 'Mei',  'mei',  'pMcZSoeYmRPbm/MRpei7QQ==:Isn/WKuDR+5uOjAp8Umbpc6kHRwIhm8wjMnN7EqCSAA=', 'HOUSEMATE'),
(1, 'Bala', 'bala', 'CNCcTgPrx0AEVMa+WotOFQ==:mqpcufWP8sRjnvWQODlpyz4b+ncLj86FPbMjhfxkRsk=', 'HOUSEMATE'),
(1, 'Chao', 'chao', 'Jae21oPLzkkau5Ws52fOCQ==:iJeM+/VGdvRH6K1P7QRYKkNAGQWZEIdWZh7inVf12Fc=', 'HOUSEMATE'),
(1, 'Dave', 'dave', 'l52NdNjdkI/65mlt90Z3Og==:zi/yHJIm5rTmx2YDnZS+M5xkQmtJSLi/PeBUC2/pfEM=', 'HOUSEMATE'),
(1, 'Dina', 'dina', 'Ab4XJMi+TRRbx+K3Dtz/Qw==:SqIBCUaCDo99CnSt3BZnoqLVcRoMF+3i5sbUYb+apNw=', 'HOUSEMATE');

INSERT INTO category (house_id, name) VALUES
(1, 'Utilities'), (1, 'Groceries'), (1, 'Household'), (1, 'Rent');

-- One shared expense so Dina has an unsettled balance (RM -30.00).
-- Used to test the "unsettled balance" warning on Manage Housemates.
INSERT INTO expense (house_id, paid_by, category_id, description, amount, expense_date, split_type)
VALUES (1, 1, 2, 'Groceries - night market', 60.00, '2026-11-20', 'EQUAL');
INSERT INTO expense_share (expense_id, user_id, share_amount) VALUES
(1, 1, 30.00),
(1, 6, 30.00);
