# TBD

A console-based ordering system for digital games, physical games, and tabletop/board games. Customers can browse, buy, or rent games, top up a digital wallet, and keep a wishlist. Admins manage inventory, order statuses, rentals, and sales summaries. Data is saved in CSV files so it persists between runs.

The same program is implemented in three languages: **Python**, **Java**, and **C++**. All three read and write the same CSV file layout (see `docs/DATA_DESIGN.md`).

## Project Structure

```
ProgLang/
├── README.md
├── CONTRIBUTING.md
├── .gitignore
├── .gitattributes
├── .github/
├── data_seed/             Clean sample CSV files (tracked in Git)
├── data/                  Working copy the programs change (not tracked, made by the reset script)
├── scripts/
│   ├── reset_data.sh      Copies data_seed/ to data/ (macOS, Linux, Git Bash)
│   └── reset_data.bat     Same, for Windows
├── python/
│   └── main.py            Entry point (plus models, storage, logic, menus)
├── java/
│   └── src/               All .java files, Main.java is the entry point
├── cpp/
│   ├── src/               .cpp files
│   ├── include/           .h files
│   └── Makefile
└── docs/
    └── DATA_DESIGN.md     CSV columns and allowed values

```

## Code Layers (same in all three languages)

| Layer   | Job                                                                        |
| ------- | -------------------------------------------------------------------------- |
| Models  | Hold data only (User, Game, CartItem, Order, Rental, Transaction)          |
| Storage | The only code that reads or writes CSV files                               |
| Logic   | The rules: checkout, stock changes, rental periods, overdue checks, wallet |
| Menus   | Print screens, read input, call the logic                                  |

## How to Run

Run every command from the repository root so the `data/` folder is found.

First, create the working data folder (repeat this any time you want clean data):

```
sh scripts/reset_data.sh        # macOS, Linux, Git Bash
scripts\reset_data.bat          # Windows Command Prompt
```

**Python** (3.10 or newer)

```
python python/main.py
```

**Java** (JDK 17 or newer)

```
javac -d java/out java/src/*.java
java -cp java/out Main
```

**C++** (g++ with C++17 support and GNU Make)

```
make -C cpp run
```

On Windows, use a Git Bash or MSYS2 terminal (MSYS2 provides `g++` and `make`). To build without starting the program, run `make -C cpp`. To remove build files, run `make -C cpp clean`.

## Features

**Customer**

- Register and log in, view and edit profile details
- Browse games, buy or rent (3, 7, or 14 days, flat fee). Users with an overdue rental cannot start a new one
- Shopping cart, wishlist (with move to cart)
- Digital wallet: top up, view balance, transaction history
- Delivery options: email (digital), pick-up or delivery (physical and board games)
- Order history, My Library (owned digital games), My Rentals (due dates and statuses)

**Admin**

- Add, edit, delist games, set format, set rentable and rental fee
- Restock physical and board games
- Update order statuses
- View customers (and deactivate accounts)
- View active and overdue rentals, mark returned items as returned
- Sales and rental summary

**System**

- CSV file persistence
- Input validation and error handling

## Default Accounts (sample data)

| Role     | Username  | Password |
| -------- | --------- | -------- |
| Admin    | admin     | admin123 |
| Customer | customer1 | pass123  |

Python and Java store password hashes in the CSV files. The sample accounts above show the plain passwords. How C++ stores them depends on Lucia.

## Team Workflow

- See WORKFLOW.md. Work on a separate branch per language (`python-impl`, `java-impl`, `cpp-impl`) and merge into `main` when a version works.
- Do not change the CSV columns without agreeing as a group, because all three programs depend on them.
- Commit the clean sample files in `data_seed/`. The `data/` folder is not tracked, so run the reset script to get a fresh copy.
