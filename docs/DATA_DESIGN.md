# Data Design: CSV Files

This is the shared file layout for the Python, Java, and C++ versions. Ask the group before changing any column or allowed value, because all three programs depend on it.

## General Rules

1. The first line of every file is a header row with the column names.
2. Fields are separated by commas. A field that contains a comma or a double quote is wrapped in double quotes, and any double quote inside it is written twice (RFC 4180). Each program has its own small function to split and build lines.
3. Dates use the format `YYYY-MM-DD`.
4. Money is stored with two decimals (for example `2500.00`).
5. IDs have a letter prefix and a number (for example `U001`, `G001`). A new ID is the highest existing number plus one, with at least three digits.
6. True/false fields are written as `true` or `false`.
7. Stock for digital games is `-1`, meaning "not tracked".
8. Files use `\n` line endings and UTF-8. Keep game titles and addresses to plain ASCII to avoid console display problems.
9. After every successful change, each program writes the changed files to a temporary file and then renames it over the real file. All checks (balance, stock, rental block, valid input) run before anything is written.

## 1. users.csv

| Column         | Description                  | Allowed values                           |
| -------------- | ---------------------------- | ---------------------------------------- |
| user_id        | Unique ID                    | `U001`, `U002`, ...                      |
| username       | Login name, unique           | 3 to 20 letters, numbers, or underscores |
| password       | SHA-256 hash of the password | 64 lowercase hex characters              |
| full_name      | Display name                 | text, 1 to 40 characters                 |
| email          | Used for digital delivery    | must contain `@` and `.`                 |
| role           | Account type                 | `user`, `admin`                          |
| wallet_balance | Current funds                | number >= 0                              |
| status         | Account state                | `Active`, `Deactivated`                  |

- Registration always creates `role = user` and `status = Active`. The admin account is added by hand in the file.
- Deactivated users cannot log in. Their history stays in the files.
- **Password hashing:** hash the password as UTF-8 bytes with SHA-256 and write 64 lowercase hex characters. All three versions must produce the same result. Check: the hash of `abc` must be `ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad`.

## 2. games.csv

| Column        | Description                  | Allowed values                               |
| ------------- | ---------------------------- | -------------------------------------------- |
| game_id       | Unique ID                    | `G001`, ...                                  |
| title         | Game name                    | text, 1 to 40 characters, may contain commas |
| format        | Game format                  | `Digital`, `Physical`, `Board`               |
| price         | Purchase price               | number > 0                                   |
| is_rentable   | Can be rented                | `true`, `false`                              |
| rental_fee_3  | Flat fee for a 3-day rental  | number >= 0                                  |
| rental_fee_7  | Flat fee for a 7-day rental  | number >= 0                                  |
| rental_fee_14 | Flat fee for a 14-day rental | number >= 0                                  |
| stock         | Copies available             | integer >= 0, or `-1` for Digital            |
| status        | Availability                 | `Available`, `Out of Stock`, `Delisted`      |

- Digital games are never rentable and never out of stock. Their rental fees are `0.00`.
- A game that is not rentable has `0.00` in all three rental fees.
- For a rentable game, `rental_fee_3 <= rental_fee_7 <= rental_fee_14`. The admin screens reject anything else.
- Physical and Board games with stock `0` have status `Out of Stock`. When stock goes back above `0`, the status returns to `Available`.
- `Delisted` games are hidden from customers but stay in the file so old orders can still show their titles.

## 3. cart.csv

| Column      | Description       | Allowed values                        |
| ----------- | ----------------- | ------------------------------------- |
| user_id     | Owner of the cart | user ID                               |
| game_id     | Game in the cart  | game ID                               |
| mode        | Buying or renting | `BUY`, `RENT`                         |
| rental_days | Rental period     | `3`, `7`, `14` (`0` for BUY)          |
| quantity    | Number of copies  | integer >= 1 (always `1` for Digital) |

## 4. wishlist.csv

| Column  | Description | Allowed values |
| ------- | ----------- | -------------- |
| user_id | Owner       | user ID        |
| game_id | Saved game  | game ID        |

A user cannot save the same game twice.

## 5. orders.csv

| Column           | Description                             | Allowed values                                                     |
| ---------------- | --------------------------------------- | ------------------------------------------------------------------ |
| order_id         | Unique ID                               | `O001`, ...                                                        |
| user_id          | Who placed the order                    | user ID                                                            |
| order_date       | Date placed                             | date                                                               |
| delivery_method  | How it is delivered                     | `Email`, `Pick-up`, `Delivery`                                     |
| delivery_address | Address for `Delivery`, otherwise `N/A` | text, may contain commas                                           |
| total            | Total paid                              | number                                                             |
| status           | Order status                            | `Processing`, `Ready for Pick-up`, `Out for Delivery`, `Completed` |

**Status paths.** The admin can only move an order forward along its own path:

| Delivery method | Path                                             |
| --------------- | ------------------------------------------------ |
| Email           | `Completed` as soon as it is paid                |
| Pick-up         | `Processing` → `Ready for Pick-up` → `Completed` |
| Delivery        | `Processing` → `Out for Delivery` → `Completed`  |

A cart with both digital and physical items creates two orders at checkout: one `Email` order for the digital items and one `Pick-up` or `Delivery` order for the rest.

## 6. order_items.csv

| Column      | Description         | Allowed values               |
| ----------- | ------------------- | ---------------------------- |
| order_id    | Parent order        | order ID                     |
| game_id     | Game ordered        | game ID                      |
| mode        | Buying or renting   | `BUY`, `RENT`                |
| rental_days | Rental period       | `3`, `7`, `14` (`0` for BUY) |
| quantity    | Copies              | integer >= 1                 |
| line_total  | Price for this line | number                       |

- `line_total` is the price times the quantity for `BUY`, and the rental fee for the chosen period times the quantity for `RENT`.
- My Library is not a separate file. It is every `Digital` game with `mode = BUY` in the user's order items.

## 7. rentals.csv

| Column      | Description                         | Allowed values                  |
| ----------- | ----------------------------------- | ------------------------------- |
| rental_id   | Unique ID                           | `R001`, ...                     |
| order_id    | Order that created it               | order ID                        |
| user_id     | Renter                              | user ID                         |
| game_id     | Game rented                         | game ID                         |
| start_date  | Date rented                         | date                            |
| due_date    | Start date plus the rental days     | date                            |
| return_date | Date returned, empty until returned | date or empty                   |
| status      | Rental status                       | `Active`, `Overdue`, `Returned` |

- A rental with no `return_date` is `Overdue` when today is after `due_date`, and `Active` otherwise. The program works this out every time it loads rentals, so the stored value may be out of date. The sample data relies on this: `R001` is stored as `Active` but its due date is past.
- A quantity above 1 creates one rental row per copy.
- **Rental block:** a user with any `Overdue` rental cannot start a new rental. Buying is still allowed.
- Returns: the customer brings the item to the store, and the admin marks it returned.

## 8. transactions.csv

| Column         | Description                      | Allowed values                 |
| -------------- | -------------------------------- | ------------------------------ |
| transaction_id | Unique ID                        | `T001`, ...                    |
| user_id        | Wallet owner                     | user ID                        |
| date           | Date of the transaction          | date                           |
| type           | What happened                    | `TOP_UP`, `PURCHASE`, `RENTAL` |
| amount         | Amount moved                     | number > 0                     |
| balance_after  | Wallet balance afterwards        | number >= 0                    |
| order_id       | Related order, `N/A` for top-ups | order ID or `N/A`              |

Each order creates up to two transactions: one `PURCHASE` for the sum of its `BUY` lines, and one `RENTAL` for the sum of its `RENT` lines. A transaction with a zero amount is not written.

## Sample Data (`data_seed/`)

| User | Username  | Password | Wallet  | Notes                                                               |
| ---- | --------- | -------- | ------- | ------------------------------------------------------------------- |
| U001 | admin     | admin123 | 0.00    | Admin                                                               |
| U002 | customer1 | pass123  | 3000.00 | Owns Stardew Valley, one wishlist item, no overdue rentals          |
| U003 | customer2 | pass456  | 1750.00 | Has an overdue rental (`R001`) and orders in three different states |
| U004 | olduser   | old123   | 200.00  | Deactivated                                                         |

| Game                                | Format   | Why it is there                               |
| ----------------------------------- | -------- | --------------------------------------------- |
| G001 Elden Ring                     | Physical | Rentable, stock 5 (one copy is out on rental) |
| G002 Stardew Valley                 | Digital  | Owned by customer1                            |
| G003 Catan                          | Board    | Rentable but out of stock                     |
| G004 Hades                          | Digital  | In customer1's wishlist                       |
| G005 Mario Kart 8 Deluxe            | Physical | Not rentable                                  |
| G006 Ticket to Ride                 | Board    | Rentable, in stock                            |
| G007 Tales of Arise, Deluxe Edition | Physical | Title contains a comma                        |
| G008 Retro Racer                    | Physical | Delisted, but appears in an old order         |

The overdue rental (`R001`) is due `2026-11-08`, so it stays overdue on any later test date.

## Decisions

1. Rental fees: a separate flat fee for each period (3, 7, 14 days).
2. Order statuses: `Processing`, `Ready for Pick-up`, `Out for Delivery`, `Completed`, on the paths above.
3. Digital games: never rentable, never out of stock, and each user can buy a given digital game only once.
4. Returns: the customer returns the item in the store and the admin marks it returned.
5. Rental block: overdue rentals only. There is no limit on the number of active rentals.
6. Passwords: SHA-256 in all three versions (a small single-header library in C++).
7. Admin user management: view customers, view a customer's rentals, and deactivate accounts.
8. Not included yet: late fees, refunds, rental deposits, password changes, discounts.
