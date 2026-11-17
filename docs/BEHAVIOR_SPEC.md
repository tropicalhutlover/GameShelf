# Behavior Spec

The Python, Java, and C++ versions must print the same screens, ask the same prompts, show the same messages, and write the same changes to the CSV files. Text in `code` is printed exactly as shown. Items in angle brackets, like `<name>`, are filled in by the program.

Ask the group before changing anything here, and change all three versions together.

## 1. General Rules

- Screens are 60 characters wide. A heading is a line of 60 `=`, the title, and another line of 60 `=`.
- Menus are numbered. `0` always means Back, Cancel, or Logout (the screen says which). The input prompt is `> ` (greater-than sign and one space).
- Money is printed as `PHP 2500.00` (always two decimals, no thousands separator).
- Dates are `YYYY-MM-DD`.
- Yes/no questions end in `(y/n)` and accept `y` or `n` in either case.
- After a result screen with no menu, print `Press Enter to continue...` and wait for Enter.
- Input is trimmed of leading and trailing spaces before it is checked.
- **Today's date** comes from one function. It returns the system date, unless the environment variable `GAME_STORE_TODAY` holds a date in `YYYY-MM-DD` form, in which case it returns that. Tests use this to check overdue rentals.
- The program is run from the repository root and reads and writes the `data/` folder.
- After a rejected action, print the error message and return to the same menu. Nothing is written to any file.

## 2. Startup Banner

Printed once when the program starts. The name below is a placeholder until we pick a project name. Replace the art in all three versions at the same time.

```
============================================================
      ____                      ____  _          _  __
     / ___| __ _ _ __ ___   ___/ ___|| |__   ___| |/ _|
    | |  _ / _` | '_ ` _ \ / _ \___ \| '_ \ / _ \ | |_
    | |_| | (_| | | | | | |  __/___) | | | |  __/ |  _|
     \____|\__,_|_| |_| |_|\___|____/|_| |_|\___|_|_|

       [ DIGITAL  |  PHYSICAL  |  TABLETOP  SYSTEM ]
============================================================
```

The art contains many backslashes. In Python use a raw string, in Java write each `\` as `\\`, and in C++ use a raw string literal.

## 3. Start Menu

```
1. Login
2. Register
0. Exit
```

**Login** asks `Username: ` and then `Password: ` (the password is shown as typed).

| Situation                  | Message                              |
| -------------------------- | ------------------------------------ |
| Wrong username or password | `Incorrect username or password.`    |
| Account is deactivated     | `This account has been deactivated.` |
| Success                    | `Welcome, <full_name>!`              |

**Register** asks, in order: `Username: `, `Password: `, `Full name: `, `Email: `.

| Situation                                             | Message                                                   |
| ----------------------------------------------------- | --------------------------------------------------------- |
| Username not 3 to 20 letters, numbers, or underscores | `Username must be 3-20 letters, numbers, or underscores.` |
| Username already exists                               | `Username already taken.`                                 |
| Password shorter than 6 characters                    | `Password must be at least 6 characters.`                 |
| Full name empty or over 40 characters                 | `Full name must be 1-40 characters.`                      |
| Email missing `@` or `.`                              | `Enter a valid email address.`                            |
| Success                                               | `Account created. You can now log in.`                    |

After login, an admin sees the Admin Menu and everyone else sees the Customer Menu.

## 4. Common Input Messages

| Situation                                         | Message                                            |
| ------------------------------------------------- | -------------------------------------------------- |
| Menu choice is a number out of range              | `Invalid choice. Enter a number from 0 to <last>.` |
| A number was expected but not given               | `Invalid input. Enter a number.`                   |
| Empty input where text is needed                  | `Input cannot be empty.`                           |
| Money amount not a number above 0                 | `Invalid amount. Enter a number greater than 0.`   |
| Text contains a newline-like or control character | `Input contains invalid characters.`               |

For `<last>`, use the highest number on that menu.

## 5. Customer Menu

```
============================================================
  CUSTOMER MENU
============================================================
1. Browse Games
2. My Cart
3. My Wishlist
4. My Wallet
5. My Library
6. My Rentals
7. Order History
8. My Profile
0. Logout
```

### 5.1 Browse Games

Shows every game that is not `Delisted`:

```
ID    Title                           Format    Price         Status
G001  Elden Ring                      Physical  PHP 2500.00   Available
G002  Stardew Valley                  Digital   PHP 500.00    Available
G003  Catan                           Board     PHP 1800.00   Out of Stock
```

Columns: ID (6 wide), Title (32 wide, cut to 29 characters plus `...` if longer), Format (10 wide), Price (14 wide), Status. Then the prompt `Enter a game ID to view details (0 to go back): `. An unknown ID prints `Game not found.`

**Game details:**

```
G001  Elden Ring
Format : Physical
Price  : PHP 2500.00
Rent   : 3 days PHP 100.00 | 7 days PHP 150.00 | 14 days PHP 250.00
Stock  : 5 available
Status : Available
```

For Digital games, the Rent line is `Rent   : Not rentable` and the Stock line is `Stock  : Digital (unlimited)`. For a non-rentable physical or board game, only the Rent line changes. For a game with stock 0, the Stock line is `Stock  : 0 available`.

Then the menu `1. Buy`, `2. Rent`, `3. Add to wishlist`, `0. Back`. Choosing Buy or Rent adds the game to the cart.

| Situation                                 | Message                                                                |
| ----------------------------------------- | ---------------------------------------------------------------------- |
| Physical or board game                    | the program asks `Quantity: ` (digital games always use 1 and skip it) |
| Quantity not a whole number of at least 1 | `Invalid quantity. Enter a whole number of 1 or more.`                 |
| Out of stock                              | `This game is out of stock.`                                           |
| Quantity above stock                      | `Only <stock> copies available.`                                       |
| Digital game the user already owns        | `You already own this game.`                                           |
| Digital game already in the cart          | `This game is already in your cart.`                                   |
| Renting a digital game                    | `Digital games cannot be rented.`                                      |
| Renting a game that is not rentable       | `This game is not available for rent.`                                 |
| User has an overdue rental                | `You have an overdue rental. Return it before renting again.`          |
| Added                                     | `Added to your cart.`                                                  |

When renting, the program asks `Rental period (3, 7, or 14 days): `. Any other value prints `Rental period must be 3, 7, or 14 days.`

Cart stock check: the quantity already in the cart for the same game counts toward the stock limit.

### 5.2 My Cart

```
MY CART
#  Game                       Type          Qty  Amount
1  Elden Ring                 Rent 7 days   1    PHP 150.00
2  Stardew Valley             Buy           1    PHP 500.00
Subtotal: PHP 650.00
Total   : PHP 650.00

1. Remove an item
2. Checkout
0. Back
```

The subtotal and total are the same, because there are no discounts. An empty cart prints `Your cart is empty.` and returns to the Customer Menu.

- **Remove:** asks `Item number to remove: `. A number not in the list prints `Invalid item number.` On success: `Item removed.`

### 5.3 Checkout

1. If the cart is empty: `Your cart is empty.`
2. If the cart has physical or board items, ask:

   ```
   Delivery method:
   1. Pick-up
   2. Delivery
   ```

   Choosing Delivery asks `Delivery address: `. An empty address prints `A delivery address is required.` Digital items are always sent by email and are never asked about.

3. Show `Total to pay: PHP <total> (wallet balance: PHP <balance>)` and ask `Confirm payment? (y/n) `. Answering `n` prints `Checkout cancelled.`
4. The program checks, before changing anything: the wallet covers the total, every item is still in stock, no digital game is already owned, and (if the cart has rentals) the user has no overdue rental. The first failure prints its message and cancels:

| Situation      | Message                                                                         |
| -------------- | ------------------------------------------------------------------------------- |
| Wallet too low | `Insufficient wallet balance. Total is PHP <total> but you have PHP <balance>.` |
| Stock changed  | `Not enough stock for <title>.`                                                 |
| Already owned  | `You already own <title>.`                                                      |
| Overdue rental | `You have an overdue rental. Return it before renting again.`                   |

5. On success the program, in one save: deducts the wallet, reduces stock for physical and board items (setting the status to `Out of Stock` at 0), creates the order or orders, the order items, the rentals (due date = today plus the rental days), and the transactions, and empties the cart.
6. Success message, one line per order created:

   ```
   Order <order_id> placed (<delivery_method>). Status: <status>.
   Total paid: PHP <total>.
   ```

A cart with both digital and physical items creates two orders: first the `Email` order, then the physical one.

### 5.4 My Wishlist

```
MY WISHLIST
#  Game                       Format    Price
1  Hades                      Digital   PHP 750.00

1. Remove an item
2. Move an item to cart
0. Back
```

Delisted games are not shown. An empty list prints `Your wishlist is empty.`

| Situation                     | Message                             |
| ----------------------------- | ----------------------------------- |
| Game already on the wishlist  | `Game is already in your wishlist.` |
| Added                         | `Added to your wishlist.`           |
| Removed                       | `Removed from your wishlist.`       |
| Moved to cart (as a purchase) | `Moved to your cart.`               |

Moving to the cart uses the same checks as Buy in Browse Games, and removes the game from the wishlist only if it was added to the cart.

### 5.5 My Wallet

```
MY WALLET
Balance: PHP 3000.00

1. Add funds
2. Transaction history
0. Back
```

- **Add funds** asks `Amount to add: `. Success: `Added PHP <amount> to your wallet. New balance: PHP <balance>.` The maximum for one top-up is 100000.00; above that prints `The maximum top-up is PHP 100000.00.`
- **Transaction history:**

  ```
  Date        Type      Amount        Balance       Order
  2026-10-20  TOP_UP    PHP 4300.00   PHP 4300.00   N/A
  ```

  An empty history prints `No transactions yet.`

### 5.6 My Library

Lists the digital games the user has bought:

```
MY LIBRARY
ID    Title                           Purchased
G002  Stardew Valley                  2026-10-20
```

An empty library prints `You do not own any digital games yet.`

### 5.7 My Rentals

```
MY RENTALS
ID    Game                      Rented      Due         Returned    Status
R001  Elden Ring                2026-11-01  2026-11-08  -           Overdue
```

An unreturned rental shows `-` under Returned. The status shown is the one worked out from today's date, as the data design describes. No rentals prints `You have no rentals.`

### 5.8 Order History

```
ORDER HISTORY
ID    Date        Method     Total         Status
O003  2026-11-01  Pick-up    PHP 150.00    Completed
```

Then `Enter an order ID to view its items (0 to go back): `. The detail view lists each item with the game title (also for delisted games), mode, rental days, quantity, and line total. An unknown or someone else's order ID prints `Order not found.` No orders prints `You have no orders yet.`

### 5.9 My Profile

```
MY PROFILE
Username : customer1
Full name: Customer 1
Email    : customer1@email.com

1. Edit full name
2. Edit email
0. Back
```

Edits use the same checks as registration. Success: `Profile updated.` The username and password cannot be changed.

## 6. Admin Menu

```
============================================================
  ADMIN MENU
============================================================
1. Manage Games
2. Restock
3. Update Order Status
4. Rental Management
5. Manage Customers
6. Sales and Rental Summary
0. Logout
```

### 6.1 Manage Games

```
1. View all games
2. Add a game
3. Edit a game
4. Delist a game
0. Back
```

- **View all games** uses the Browse Games table, but also shows `Delisted` games, plus a Stock column (`-` for digital).
- **Add a game** asks, in order: `Title: `, `Format (1=Digital, 2=Physical, 3=Board): `, `Price: `, then (for Physical and Board) `Rentable? (y/n) `, and if yes: `Rental fee for 3 days: `, `Rental fee for 7 days: `, `Rental fee for 14 days: `, then `Starting stock: `.
- **Edit a game** asks for the game ID, then lets the admin change the title, price, rentable flag, and rental fees. Format cannot be changed.
- **Delist** asks for the game ID and `Delist <title>? (y/n) `.

| Situation                             | Message                                                       |
| ------------------------------------- | ------------------------------------------------------------- |
| Title empty or over 40 characters     | `Title must be 1-40 characters.`                              |
| Price not above 0                     | `Price must be greater than 0.`                               |
| Fees not numbers of 0 or more         | `Rental fees must be 0 or more.`                              |
| Fees not in order                     | `Rental fees must not decrease: 3 days <= 7 days <= 14 days.` |
| Stock not a whole number of 0 or more | `Stock must be a whole number of 0 or more.`                  |
| Game ID not found                     | `Game not found.`                                             |
| Added                                 | `Game <game_id> added.`                                       |
| Edited                                | `Game <game_id> updated.`                                     |
| Delisted                              | `Game <game_id> delisted.`                                    |
| Already delisted                      | `Game is already delisted.`                                   |

### 6.2 Restock

Asks `Game ID: ` and `Copies to add: `.

| Situation                              | Message                                       |
| -------------------------------------- | --------------------------------------------- |
| Digital game                           | `Digital games do not use stock.`             |
| Delisted game                          | `Delisted games cannot be restocked.`         |
| Copies not a whole number of 1 or more | `Copies must be a whole number of 1 or more.` |
| Success                                | `<title> restocked. Stock is now <stock>.`    |

Restocking a game with status `Out of Stock` sets it back to `Available`.

### 6.3 Update Order Status

Lists orders whose status is not `Completed`:

```
ID    Date        Customer      Method     Status
O004  2026-11-05  customer2     Delivery   Out for Delivery
```

Asks `Order ID (0 to go back): `, then shows `Mark order <order_id> as '<next_status>'? (y/n) `. The next status is the next step on the order's path (see the data design). `Completed` orders cannot be changed.

| Situation                            | Message                                 |
| ------------------------------------ | --------------------------------------- |
| No orders to update                  | `No orders need updating.`              |
| Order not found or already completed | `Order not found or already completed.` |
| Updated                              | `Order <order_id> updated to <status>.` |

### 6.4 Rental Management

```
1. View active and overdue rentals
2. Mark a rental as returned
0. Back
```

- **View** lists all rentals without a return date:

  ```
  ID    Customer      Game                Due         Status
  R001  customer2     Elden Ring          2026-11-08  Overdue
  ```

  None prints `No active or overdue rentals.`

- **Mark as returned** asks `Rental ID: ` and `Mark rental <rental_id> as returned? (y/n) `. On success the return date is today, the status is `Returned`, and the game's stock goes up by 1 (an `Out of Stock` game becomes `Available`).

| Situation        | Message                                  |
| ---------------- | ---------------------------------------- |
| Rental not found | `Rental not found.`                      |
| Already returned | `This rental has already been returned.` |
| Success          | `Rental <rental_id> marked as returned.` |

### 6.5 Manage Customers

```
1. View customers
2. View a customer's rentals
3. Deactivate a customer
0. Back
```

- **View customers:**

  ```
  ID    Username      Full name              Wallet        Status
  U002  customer1     Customer 1             PHP 3000.00   Active
  ```

  Admin accounts are not listed.

- **View a customer's rentals** asks `Customer ID: ` and uses the My Rentals table.
- **Deactivate** asks `Customer ID: ` and `Deactivate <username>? (y/n) `.

| Situation           | Message                                |
| ------------------- | -------------------------------------- |
| Customer not found  | `Customer not found.`                  |
| Already deactivated | `This account is already deactivated.` |
| Success             | `Account <user_id> deactivated.`       |

### 6.6 Sales and Rental Summary

```
SALES AND RENTAL SUMMARY
Orders placed          : 5
Sales (purchases)      : PHP 5400.00
Rental income          : PHP 150.00
Total income           : PHP 5550.00
Active rentals         : 0
Overdue rentals        : 1
Returned rentals       : 0
```

Sales is the sum of `line_total` for `BUY` lines. Rental income is the sum for `RENT` lines. Active and overdue are worked out from today's date.

## 7. Saving and Exiting

- Data is saved after every successful change, as the data design describes. There is no separate save command.
- `Logout` returns to the Start Menu. `Exit` prints `Goodbye!` and ends the program.
- If a required CSV file is missing at startup, print `Data file not found: <path>` and exit.
- If a file has a row that cannot be read, print `Data file is damaged: <path> (line <n>)` and exit. The program never crashes with a raw error.
