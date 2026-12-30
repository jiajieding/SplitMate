-- =============================================================
-- SplitMate demo data for the presentation video
-- Run this whole file in phpMyAdmin (SQL tab), on the day you record.
-- WARNING: it deletes ALL current data (users, expenses, payments ...).
--
-- Dates follow today's date, so the dashboard always opens on a full month:
--   last month : all settled, with equal, custom and percentage splits
--   this month : RM500.00, Smart Settlement gives 3 payments
--                (Ali -> Mei 45, Bala -> Mei 35, Chao -> Dave 15)
-- Logins: ali (admin), mei, bala, chao, dave. Every password: password123
-- dina is a former housemate and cannot log in.
-- =============================================================

USE splitmate;

-- Adds the new column if this database does not have it yet (XAMPP's MariaDB).
ALTER TABLE expense ADD COLUMN IF NOT EXISTS bill_month DATE NULL AFTER recurring_bill_id;

SET @this = CAST(DATE_FORMAT(CURDATE(), '%Y-%m-01') AS DATE);
SET @last = @this - INTERVAL 1 MONTH;
SET @last_end = LAST_DAY(@last);

-- Child tables first, because of the foreign keys.
DELETE FROM payment;
DELETE FROM expense_share;
DELETE FROM expense;
DELETE FROM recurring_bill;
DELETE FROM category;
DELETE FROM user;
DELETE FROM house;

INSERT INTO house (house_id, house_name, address) VALUES (1, 'Vista Apartments', 'Melaka');

INSERT INTO user (user_id, house_id, full_name, username, password_hash, role, is_deleted, deleted_at) VALUES
(1, 1, 'Ali', 'ali', '5jdJAa10e8zh7cyS0DX8iw==:KrEBONi/u1VodSopnNd+Hft280xTv3wfG530eUee+no=', 'ADMIN', 0, NULL),
(2, 1, 'Mei', 'mei', 'pMcZSoeYmRPbm/MRpei7QQ==:Isn/WKuDR+5uOjAp8Umbpc6kHRwIhm8wjMnN7EqCSAA=', 'HOUSEMATE', 0, NULL),
(3, 1, 'Bala', 'bala', 'CNCcTgPrx0AEVMa+WotOFQ==:mqpcufWP8sRjnvWQODlpyz4b+ncLj86FPbMjhfxkRsk=', 'HOUSEMATE', 0, NULL),
(4, 1, 'Chao', 'chao', 'Jae21oPLzkkau5Ws52fOCQ==:iJeM+/VGdvRH6K1P7QRYKkNAGQWZEIdWZh7inVf12Fc=', 'HOUSEMATE', 0, NULL),
(5, 1, 'Dave', 'dave', 'l52NdNjdkI/65mlt90Z3Og==:zi/yHJIm5rTmx2YDnZS+M5xkQmtJSLi/PeBUC2/pfEM=', 'HOUSEMATE', 0, NULL),
(6, 1, 'Dina', 'dina', 'Ab4XJMi+TRRbx+K3Dtz/Qw==:SqIBCUaCDo99CnSt3BZnoqLVcRoMF+3i5sbUYb+apNw=', 'HOUSEMATE', 1, @last_end);

INSERT INTO category (category_id, house_id, name) VALUES
(1, 1, 'Utilities'), (2, 1, 'Groceries'), (3, 1, 'Household'), (4, 1, 'Rent');

INSERT INTO recurring_bill (recurring_bill_id, house_id, name, amount, due_day, category_id, payer_id, start_month) VALUES
(1, 1, 'Wi-Fi Bill (Unifi)', 99.00, 1, 1, 5, @last);

-- paid_by: 1 Ali, 2 Mei, 3 Bala, 4 Chao, 5 Dave
INSERT INTO expense (expense_id, house_id, paid_by, category_id, description, amount, expense_date, split_type,
                     recurring_bill_id, bill_month, is_deleted) VALUES
-- last month (expense 5 was soft-deleted)
(1, 1, 5, 1, CONCAT('Wi-Fi Bill (Unifi) (', DATE_FORMAT(@last, '%b %Y'), ')'), 99.00, @last, 'EQUAL', 1, @last, 0),
(2, 1, 2, 1, 'Electricity Bill (TNB)', 135.00, @last + INTERVAL 4 DAY, 'EQUAL', NULL, NULL, 0),
(3, 1, 2, 1, 'Water Bill', 48.00, @last + INTERVAL 7 DAY, 'EQUAL', NULL, NULL, 0),
(4, 1, 3, 2, 'Groceries', 110.00, @last + INTERVAL 10 DAY, 'CUSTOM', NULL, NULL, 0),
(5, 1, 3, 2, 'Groceries (entered twice)', 110.00, @last + INTERVAL 10 DAY, 'CUSTOM', NULL, NULL, 1),
(6, 1, 1, 3, 'New rice cooker', 150.00, @last + INTERVAL 15 DAY, 'PERCENTAGE', NULL, NULL, 0),
(7, 1, 4, 3, 'Light bulbs', 40.00, @last + INTERVAL 20 DAY, 'EQUAL', NULL, NULL, 0),
-- this month: RM500.00. LEAST() stops dates from being in the future.
(8, 1, 5, 1, CONCAT('Wi-Fi Bill (Unifi) (', DATE_FORMAT(@this, '%b %Y'), ')'), 99.00, @this, 'EQUAL', 1, @this, 0),
(9, 1, 3, 2, 'Groceries', 65.00, LEAST(@this + INTERVAL 2 DAY, CURDATE()), 'EQUAL', NULL, NULL, 0),
(10, 1, 2, 1, 'Electricity Bill (TNB)', 120.00, LEAST(@this + INTERVAL 4 DAY, CURDATE()), 'EQUAL', NULL, NULL, 0),
(11, 1, 2, 1, 'Water Bill', 60.00, LEAST(@this + INTERVAL 7 DAY, CURDATE()), 'EQUAL', NULL, NULL, 0),
(12, 1, 1, 3, 'Household items', 55.00, LEAST(@this + INTERVAL 9 DAY, CURDATE()), 'EQUAL', NULL, NULL, 0),
(13, 1, 4, 2, 'Groceries', 85.00, LEAST(@this + INTERVAL 11 DAY, CURDATE()), 'EQUAL', NULL, NULL, 0),
(14, 1, 5, 3, 'Cleaning supplies', 16.00, LEAST(@this + INTERVAL 14 DAY, CURDATE()), 'EQUAL', NULL, NULL, 0);

INSERT INTO expense_share (expense_id, user_id, share_amount, percentage) VALUES
(1, 1, 19.80, NULL), (1, 2, 19.80, NULL), (1, 3, 19.80, NULL), (1, 4, 19.80, NULL), (1, 5, 19.80, NULL),
(2, 1, 27.00, NULL), (2, 2, 27.00, NULL), (2, 3, 27.00, NULL), (2, 4, 27.00, NULL), (2, 5, 27.00, NULL),
(3, 1, 9.60, NULL), (3, 2, 9.60, NULL), (3, 3, 9.60, NULL), (3, 4, 9.60, NULL), (3, 5, 9.60, NULL),
(4, 1, 20.00, NULL), (4, 2, 25.00, NULL), (4, 3, 30.00, NULL), (4, 4, 15.00, NULL), (4, 5, 20.00, NULL),
(5, 1, 20.00, NULL), (5, 2, 25.00, NULL), (5, 3, 30.00, NULL), (5, 4, 15.00, NULL), (5, 5, 20.00, NULL),
(6, 1, 30.00, 20), (6, 2, 15.00, 10), (6, 3, 45.00, 30), (6, 4, 37.50, 25), (6, 5, 22.50, 15),
(7, 1, 8.00, NULL), (7, 2, 8.00, NULL), (7, 3, 8.00, NULL), (7, 4, 8.00, NULL), (7, 5, 8.00, NULL),
(8, 1, 19.80, NULL), (8, 2, 19.80, NULL), (8, 3, 19.80, NULL), (8, 4, 19.80, NULL), (8, 5, 19.80, NULL),
(9, 1, 13.00, NULL), (9, 2, 13.00, NULL), (9, 3, 13.00, NULL), (9, 4, 13.00, NULL), (9, 5, 13.00, NULL),
(10, 1, 24.00, NULL), (10, 2, 24.00, NULL), (10, 3, 24.00, NULL), (10, 4, 24.00, NULL), (10, 5, 24.00, NULL),
(11, 1, 12.00, NULL), (11, 2, 12.00, NULL), (11, 3, 12.00, NULL), (11, 4, 12.00, NULL), (11, 5, 12.00, NULL),
(12, 1, 11.00, NULL), (12, 2, 11.00, NULL), (12, 3, 11.00, NULL), (12, 4, 11.00, NULL), (12, 5, 11.00, NULL),
(13, 1, 17.00, NULL), (13, 2, 17.00, NULL), (13, 3, 17.00, NULL), (13, 4, 17.00, NULL), (13, 5, 17.00, NULL),
(14, 1, 3.20, NULL), (14, 2, 3.20, NULL), (14, 3, 3.20, NULL), (14, 4, 3.20, NULL), (14, 5, 3.20, NULL);

-- Last month's Smart Settlement payments, all paid.
INSERT INTO payment (house_id, from_user_id, to_user_id, amount, status, created_at, paid_at) VALUES
(1, 4, 2, 76.90, 'PAID', @last_end, @last_end + INTERVAL 20 HOUR),
(1, 3, 1, 29.40, 'PAID', @last_end, @last_end + INTERVAL 20 HOUR),
(1, 5, 1,  6.20, 'PAID', @last_end, @last_end + INTERVAL 21 HOUR),
(1, 5, 2,  1.70, 'PAID', @last_end, @last_end + INTERVAL 21 HOUR);
