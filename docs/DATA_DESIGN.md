# Data Design: CSV Files

This is the shared file layout for the Python, Java, and C++ versions.

## General Rules

1. The first line of every file is a header row with the column names.
2. Fields are separated by commas. A field that contains a comma or a double quote is wrapped in double quotes, and any double quote inside it is written twice (RFC 4180). Each program has its own small function to split and build lines.
3. Dates use the format `YYYY-MM-DD`.
4. Money is stored as a number with two decimals (for example `2500.00`).
5. IDs have a letter prefix and a number (for example `U001`, `G001`). A new ID is the highest existing number plus one.
6. A true/false field is written as `true` or `false`.
7. Stock for digital games is `-1`, meaning "not tracked".

## 1. users.csv

| Column         | Description               | Allowed values                                             |
| -------------- | ------------------------- | ---------------------------------------------------------- |
| user_id        | Unique ID                 | `U001`, `U002`, ...                                        |
| username       | Login name, unique        | no commas or spaces                                        |
| password       | Login password            | hash in Python and Java; C++ to be decided (see Decisions) |
| full_name      | Display name              | text                                                       |
| email          | Used for digital delivery | text                                                       |
| role           | Account type              | `user`, `admin`                                            |
| wallet_balance | Current funds             | number >= 0                                                |
| status         | Account state             | `Active`, `Deactivated`                                    |

Registration always creates `role = user` and `status = Active`. The admin account is added by hand in the file. Deactivated users cannot log in, and their history stays in the files.

## 2. games.csv

| Column      | Description                                    | Allowed values                          |
| ----------- | ---------------------------------------------- | --------------------------------------- |
| game_id     | Unique ID                                      | `G001`, ...                             |
| title       | Game name                                      | text                                    |
| format      | Game format                                    | `Digital`, `Physical`, `Board`          |
| price       | Purchase price                                 | number > 0                              |
| is_rentable | Can be rented                                  | `true`, `false`                         |
| rental_fee  | Flat fee per rental, same for 3, 7, or 14 days | number >= 0 (0 if not rentable)         |
| stock       | Copies available                               | integer >= 0, or `-1` for Digital       |
| status      | Availability                                   | `Available`, `Out of Stock`, `Delisted` |

Status rules: stock `0` on a Physical or Board game shows as `Out of Stock`. `Delisted` games are hidden from customers but stay in the file so old orders can still refer to them.

## 3. cart.csv

| Column      | Description       | Allowed values                       |
| ----------- | ----------------- | ------------------------------------ |
| user_id     | Owner of the cart | user ID                              |
| game_id     | Game in the cart  | game ID                              |
| mode        | Buying or renting | `BUY`, `RENT`                        |
| rental_days | Rental period     | `3`, `7`, `14` (use `0` for BUY)     |
| quantity    | Number of copies  | integer >= 1 (Digital is always `1`) |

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
| delivery_address | Address for `Delivery`, otherwise `N/A` | text, no commas                                                    |
| total            | Total paid                              | number                                                             |
| status           | Order status                            | `Processing`, `Ready for Pick-up`, `Out for Delivery`, `Completed` |

Digital-only orders are set to `Completed` when paid. The admin updates the others.

## 6. order_items.csv

| Column      | Description         | Allowed values               |
| ----------- | ------------------- | ---------------------------- |
| order_id    | Parent order        | order ID                     |
| game_id     | Game ordered        | game ID                      |
| mode        | Buying or renting   | `BUY`, `RENT`                |
| rental_days | Rental period       | `3`, `7`, `14` (`0` for BUY) |
| quantity    | Copies              | integer >= 1                 |
| line_total  | Price for this line | number                       |

My Library is not a separate file. It is every `Digital` game with `mode = BUY` in the user's order items.

## 7. rentals.csv

| Column      | Description                         | Allowed values                  |
| ----------- | ----------------------------------- | ------------------------------- |
| rental_id   | Unique ID                           | `R001`, ...                     |
| order_id    | Order that created it               | order ID                        |
| user_id     | Renter                              | user ID                         |
| game_id     | Game rented                         | game ID                         |
| start_date  | Date rented                         | date                            |
| due_date    | Start date plus rental days         | date                            |
| return_date | Date returned, empty until returned | date or empty                   |
| status      | Rental status                       | `Active`, `Overdue`, `Returned` |

A rental is `Overdue` when today is after `due_date` and it has not been returned. The program recalculates this every time rentals are loaded, so no one has to update it by hand.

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

## Sample Rows

users.csv

```
user_id,username,password,full_name,email,role,wallet_balance,status
U001,admin,admin123,Store Admin,admin@store.com,admin,0.00,Active
U002,customer1,pass123,Customer 1,customer1@email.com,user,3000.00,Active

(Passwords are shown as plain text here. The Python and Java files store the hash instead.)
```

games.csv

```
game_id,title,format,price,is_rentable,rental_fee,stock,status
G001,Elden Ring,Physical,2500.00,true,150.00,5,Available
G002,Stardew Valley,Digital,500.00,false,0.00,-1,Available
G003,Catan,Board,1800.00,true,200.00,0,Out of Stock
```

## Decisions

1. **Rental fee:** one flat fee per game, the same for 3, 7, and 14 days. The alternative is a different fee for each period (three columns).
2. **Order statuses:** `Processing`, `Ready for Pick-up`, `Out for Delivery`, `Completed`. Admins update order statuses but does not list them.
3. **Cart quantity:** physical and board games can have more than one copy per line. Digital games are always one.
4. **Digital games:** never rentable, never out of stock, and a user can buy the same digital game only once. Physical and board games can be rented.
5. **Returns:** the customer brings the item to the store and the admin marks it returned.
6. **Rental block:** a user with any `Overdue` rental cannot start a new rental (buying is still allowed). We do not add a "Pending" status. Confirm whether an `Active` rental should also block.
7. **Passwords:** Python and Java store a SHA-256 hash. C++ is still open: plain text, or a small SHA-256 file so all three can share one `users.csv`.
