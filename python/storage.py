"""Storage: the only module that reads or writes CSV files."""

import csv
import os
import re
import shutil
from datetime import date
from decimal import Decimal, InvalidOperation

from models import (CartItem, Database, Game, Order, OrderItem, Rental,
                    Transaction, User, WishlistItem)

DATA_DIR = "data"  # relative to the repo root, where the program is run

HEADERS = {
    "users.csv": ["user_id", "username", "password", "full_name", "email",
                  "role", "wallet_balance", "status"],
    "games.csv": ["game_id", "title", "format", "price", "is_rentable",
                  "rental_fee_3", "rental_fee_7", "rental_fee_14", "stock",
                  "status"],
    "cart.csv": ["user_id", "game_id", "mode", "rental_days", "quantity"],
    "wishlist.csv": ["user_id", "game_id"],
    "orders.csv": ["order_id", "user_id", "order_date", "delivery_method",
                   "delivery_address", "total", "status"],
    "order_items.csv": ["order_id", "game_id", "mode", "rental_days",
                        "quantity", "line_total"],
    "rentals.csv": ["rental_id", "order_id", "user_id", "game_id",
                    "start_date", "due_date", "return_date", "status"],
    "transactions.csv": ["transaction_id", "user_id", "date", "type",
                         "amount", "balance_after", "order_id"],
}


class DataFileMissing(Exception):
    def __init__(self, path):
        super().__init__(path)
        self.path = path


class DataFileError(Exception):
    def __init__(self, path, line):
        super().__init__(path, line)
        self.path = path
        self.line = line


def _path(filename):
    # Forward slashes on every platform, so the message is the same everywhere.
    return f"{DATA_DIR}/{filename}"


def check_files_exist():
    """Raise DataFileMissing for the first required file that is absent."""
    for filename in HEADERS:
        if not os.path.isfile(_path(filename)):
            raise DataFileMissing(_path(filename))


# ---- Reading ----
def _read_rows(filename):
    """Return the data rows of a file (header removed) as (line_number, fields).
    The header is line 1. Raises DataFileMissing or DataFileError."""
    path = _path(filename)
    header = HEADERS[filename]
    rows = []
    line = 0
    try:
        with open(path, "r", encoding="utf-8", newline="") as f:
            reader = csv.reader(f)
            first = next(reader, None)
            line = reader.line_num
            if first != header:
                raise DataFileError(path, 1)
            for fields in reader:
                line = reader.line_num
                if len(fields) != len(header):
                    raise DataFileError(path, line)
                rows.append((line, fields))
    except FileNotFoundError:
        raise DataFileMissing(path)
    except (UnicodeDecodeError, csv.Error):
        raise DataFileError(path, line + 1)
    return rows


# Field parsers. Each raises ValueError on a bad value.
def _money(text):
    if not re.fullmatch(r"-?[0-9]+(\.[0-9]+)?", text):
        raise ValueError
    return Decimal(text)


def _int(text):
    if not re.fullmatch(r"-?[0-9]+", text):
        raise ValueError
    return int(text)


def _bool(text):
    if text not in ("true", "false"):
        raise ValueError
    return text == "true"


def _date(text):
    if not re.fullmatch(r"[0-9]{4}-[0-9]{2}-[0-9]{2}", text):
        raise ValueError
    return date.fromisoformat(text)


def _choice(text, allowed):
    if text not in allowed:
        raise ValueError
    return text


def _load(filename, build):
    """Build one object per row. A bad value makes the row damaged."""
    items = []
    for line, fields in _read_rows(filename):
        try:
            items.append(build(fields))
        except (ValueError, InvalidOperation):
            raise DataFileError(_path(filename), line)
    return items


def _build_user(f):
    balance = _money(f[6])
    if balance < 0 or not f[0] or not f[1]:
        raise ValueError
    if not re.fullmatch(r"[0-9a-f]{64}", f[2]):
        raise ValueError
    return User(f[0], f[1], f[2], f[3], f[4], _choice(f[5], ("user", "admin")),
                balance, _choice(f[7], ("Active", "Deactivated")))


def _build_game(f):
    fmt = _choice(f[2], ("Digital", "Physical", "Board"))
    price = _money(f[3])
    fees = [_money(x) for x in f[5:8]]
    stock = _int(f[8])
    if not f[0] or not f[1] or price <= 0 or any(x < 0 for x in fees):
        raise ValueError
    if (stock != -1) if fmt == "Digital" else (stock < 0):
        raise ValueError
    return Game(f[0], f[1], fmt, price, _bool(f[4]), fees[0], fees[1], fees[2],
                stock,
                _choice(f[9], ("Available", "Out of Stock", "Delisted")))


def _mode_and_days(mode_text, days_text):
    """BUY goes with 0 days, RENT with 3, 7 or 14 (DATA_DESIGN)."""
    mode = _choice(mode_text, ("BUY", "RENT"))
    days = _int(days_text)
    if days not in ((0,) if mode == "BUY" else (3, 7, 14)):
        raise ValueError
    return mode, days


def _build_cart_item(f):
    mode, days = _mode_and_days(f[2], f[3])
    quantity = _int(f[4])
    if quantity < 1 or not f[0] or not f[1]:
        raise ValueError
    return CartItem(f[0], f[1], mode, days, quantity)


def _build_wishlist_item(f):
    if not f[0] or not f[1]:
        raise ValueError
    return WishlistItem(f[0], f[1])


def _build_order(f):
    total = _money(f[5])
    if total < 0 or not f[0] or not f[1]:
        raise ValueError
    return Order(f[0], f[1], _date(f[2]),
                 _choice(f[3], ("Email", "Pick-up", "Delivery")), f[4], total,
                 _choice(f[6], ("Processing", "Ready for Pick-up",
                                "Out for Delivery", "Completed")))


def _build_order_item(f):
    mode, days = _mode_and_days(f[2], f[3])
    quantity = _int(f[4])
    line_total = _money(f[5])
    if quantity < 1 or line_total < 0 or not f[0] or not f[1]:
        raise ValueError
    return OrderItem(f[0], f[1], mode, days, quantity, line_total)


def _build_rental(f):
    if not f[0] or not f[1] or not f[2] or not f[3]:
        raise ValueError
    return Rental(f[0], f[1], f[2], f[3], _date(f[4]), _date(f[5]),
                  _date(f[6]) if f[6] else None,
                  _choice(f[7], ("Active", "Overdue", "Returned")))


def _build_transaction(f):
    amount = _money(f[4])
    balance_after = _money(f[5])
    if amount <= 0 or balance_after < 0 or not f[0] or not f[1] or not f[6]:
        raise ValueError
    return Transaction(f[0], f[1], _date(f[2]),
                       _choice(f[3], ("TOP_UP", "PURCHASE", "RENTAL")),
                       amount, balance_after, f[6])


def load_database():
    check_files_exist()
    return Database(
        users=_load("users.csv", _build_user),
        games=_load("games.csv", _build_game),
        cart=_load("cart.csv", _build_cart_item),
        wishlist=_load("wishlist.csv", _build_wishlist_item),
        orders=_load("orders.csv", _build_order),
        order_items=_load("order_items.csv", _build_order_item),
        rentals=_load("rentals.csv", _build_rental),
        transactions=_load("transactions.csv", _build_transaction),
    )


# ---- Writing ----
def _write_tmp(filename, rows):
    with open(_path(filename) + ".tmp", "w", encoding="utf-8", newline="") as f:
        writer = csv.writer(f, lineterminator="\n")
        writer.writerow(HEADERS[filename])
        writer.writerows(rows)


def _remove_quietly(path):
    try:
        os.remove(path)
    except OSError:
        pass


def _write_files(files):
    """files: {filename: rows}. All or nothing.

    Every table is written to a temp file and the current file is copied to a
    backup first. Then the temp files are renamed over the real ones. If any
    step fails, the files already renamed are restored from their backups, so
    the files on disk are never left half-saved. Raises OSError on failure."""
    tmp = {name: _path(name) + ".tmp" for name in files}
    bak = {name: _path(name) + ".bak" for name in files}
    renamed = []
    kept = set()  # backups that could not be restored; leave them on disk
    try:
        for name, rows in files.items():
            _write_tmp(name, rows)
            shutil.copyfile(_path(name), bak[name])
        for name in files:
            os.replace(tmp[name], _path(name))
            renamed.append(name)
    except OSError:
        for name in renamed:
            try:
                os.replace(bak[name], _path(name))
            except OSError:
                kept.add(name)
        raise
    finally:
        for name in files:
            _remove_quietly(tmp[name])
            if name not in kept:
                _remove_quietly(bak[name])


def _user_rows(db):
    return [[u.user_id, u.username, u.password_hash, u.full_name, u.email,
             u.role, f"{u.wallet_balance:.2f}", u.status] for u in db.users]


def _transaction_rows(db):
    return [[t.transaction_id, t.user_id, t.date.isoformat(), t.type,
             f"{t.amount:.2f}", f"{t.balance_after:.2f}", t.order_id]
            for t in db.transactions]


def _cart_rows(db):
    return [[c.user_id, c.game_id, c.mode, c.rental_days, c.quantity]
            for c in db.cart]


def _wishlist_rows(db):
    return [[w.user_id, w.game_id] for w in db.wishlist]


def _game_rows(db):
    return [[g.game_id, g.title, g.format, f"{g.price:.2f}",
             "true" if g.is_rentable else "false",
             f"{g.rental_fee_3:.2f}", f"{g.rental_fee_7:.2f}",
             f"{g.rental_fee_14:.2f}", g.stock, g.status] for g in db.games]


def _order_rows(db):
    return [[o.order_id, o.user_id, o.order_date.isoformat(),
             o.delivery_method, o.delivery_address, f"{o.total:.2f}",
             o.status] for o in db.orders]


def _order_item_rows(db):
    return [[i.order_id, i.game_id, i.mode, i.rental_days, i.quantity,
             f"{i.line_total:.2f}"] for i in db.order_items]


def _rental_rows(db):
    return [[r.rental_id, r.order_id, r.user_id, r.game_id,
             r.start_date.isoformat(), r.due_date.isoformat(),
             r.return_date.isoformat() if r.return_date else "", r.status]
            for r in db.rentals]


# Every table can be saved; save() writes the ones you name in one step.
_TABLES = {
    "users": ("users.csv", _user_rows),
    "games": ("games.csv", _game_rows),
    "cart": ("cart.csv", _cart_rows),
    "wishlist": ("wishlist.csv", _wishlist_rows),
    "orders": ("orders.csv", _order_rows),
    "order_items": ("order_items.csv", _order_item_rows),
    "rentals": ("rentals.csv", _rental_rows),
    "transactions": ("transactions.csv", _transaction_rows),
}


def save(db, *tables):
    """Save the named tables (e.g. "users", "transactions") in one step."""
    _write_files({_TABLES[name][0]: _TABLES[name][1](db) for name in tables})
