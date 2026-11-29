"""Logic: the rules. No print() and no input() in this module."""

import hashlib
import os
import re
from datetime import date, timedelta
from decimal import Decimal

import storage
from models import (CartItem, Game, Order, OrderItem, Rental, Transaction,
                    User, WishlistItem)

# ---- Messages (BEHAVIOR_SPEC.md sections 3, 4 and 5) ----
MSG_BAD_LOGIN = "Incorrect username or password."
MSG_DEACTIVATED = "This account has been deactivated."
MSG_BAD_USERNAME = "Username must be 3-20 letters, numbers, or underscores."
MSG_USERNAME_TAKEN = "Username already taken."
MSG_BAD_PASSWORD = "Password must be at least 6 characters."
MSG_BAD_FULL_NAME = "Full name must be 1-40 characters."
MSG_BAD_EMAIL = "Enter a valid email address."
MSG_REGISTERED = "Account created. You can now log in."
MSG_INVALID_CHARS = "Input contains invalid characters."
MSG_BAD_AMOUNT = "Invalid amount. Enter a number greater than 0."
MSG_TOP_UP_TOO_BIG = "The maximum top-up is PHP 100000.00."
MSG_PROFILE_UPDATED = "Profile updated."
MSG_NO_LIBRARY = "You do not own any digital games yet."
MSG_NO_RENTALS = "You have no rentals."
MSG_NO_ORDERS = "You have no orders yet."
MSG_ORDER_NOT_FOUND = "Order not found."

MSG_GAME_NOT_FOUND = "Game not found."
MSG_BAD_QUANTITY = "Invalid quantity. Enter a whole number of 1 or more."
MSG_OUT_OF_STOCK = "This game is out of stock."
MSG_ALREADY_OWN = "You already own this game."
MSG_ALREADY_IN_CART = "This game is already in your cart."
MSG_DIGITAL_RENT = "Digital games cannot be rented."
MSG_NOT_RENTABLE = "This game is not available for rent."
MSG_OVERDUE = "You have an overdue rental. Return it before renting again."
MSG_BAD_PERIOD = "Rental period must be 3, 7, or 14 days."
MSG_ADDED_TO_CART = "Added to your cart."
MSG_MOVED_TO_CART = "Moved to your cart."
MSG_WISHLIST_DUPLICATE = "Game is already in your wishlist."
MSG_WISHLIST_ADDED = "Added to your wishlist."
MSG_WISHLIST_REMOVED = "Removed from your wishlist."
MSG_WISHLIST_EMPTY = "Your wishlist is empty."
MSG_BAD_ITEM_NUMBER = "Invalid item number."

MSG_CART_EMPTY = "Your cart is empty."
MSG_ITEM_REMOVED = "Item removed."
MSG_CHECKOUT_CANCELLED = "Checkout cancelled."

# The spec gives no wording for a yes/no question answered with something else.
MSG_ANSWER_YES_NO = "Answer y or n."
MSG_BAD_TITLE = "Title must be 1-40 characters."
MSG_BAD_PRICE = "Price must be greater than 0."
MSG_BAD_FEES = "Rental fees must be 0 or more."
MSG_FEE_ORDER = "Rental fees must not decrease: 3 days <= 7 days <= 14 days."
MSG_BAD_STOCK = "Stock must be a whole number of 0 or more."
MSG_ALREADY_DELISTED = "Game is already delisted."
MSG_DIGITAL_NO_STOCK = "Digital games do not use stock."
MSG_DELISTED_NO_RESTOCK = "Delisted games cannot be restocked."
MSG_BAD_COPIES = "Copies must be a whole number of 1 or more."

MSG_NO_ORDERS_TO_UPDATE = "No orders need updating."
MSG_ORDER_NOT_UPDATABLE = "Order not found or already completed."
MSG_NO_OPEN_RENTALS = "No active or overdue rentals."
MSG_RENTAL_NOT_FOUND = "Rental not found."
MSG_ALREADY_RETURNED = "This rental has already been returned."
MSG_CUSTOMER_NOT_FOUND = "Customer not found."
MSG_ALREADY_DEACTIVATED = "This account is already deactivated."
MSG_CUSTOMER_NO_RENTALS = "This customer has no rentals."

# ---- Unified-flow messages (not in BEHAVIOR_SPEC.md yet) ----
# A form field re-asks after a bad value; an empty line cancels the form.
MSG_CANCEL_HINT = "Press Enter on an empty line to cancel."
MSG_CANCELLED = "Cancelled."
MSG_ALL_IN_CART = "All available copies are already in your cart."

MAX_TOP_UP = Decimal("100000.00")


def welcome_message(user):
    return f"Welcome, {user.full_name}!"


# Usernames are case-sensitive. Change only this function to alter it.
def find_user(db, username):
    for user in db.users:
        if user.username == username:
            return user
    return None


# Control characters are anything below 0x20 or equal to 0x7F.
def has_control_chars(text):
    return any(ord(c) < 0x20 or ord(c) == 0x7F for c in text)


# An invalid GAME_STORE_TODAY falls back to the system date.
def today():
    """The one place the program gets today's date."""
    override = os.environ.get("GAME_STORE_TODAY", "")
    if override:
        try:
            return date.fromisoformat(override)
        except ValueError:
            pass
    return date.today()


# ---- Helpers ----
def hash_password(password):
    return hashlib.sha256(password.encode("utf-8")).hexdigest()


def next_id(prefix, existing_ids):
    """Highest existing number plus one, at least three digits."""
    highest = 0
    for existing in existing_ids:
        number = existing[len(prefix):]
        if existing.startswith(prefix) and re.fullmatch(r"[0-9]{1,18}", number):
            highest = max(highest, int(number))
    return f"{prefix}{highest + 1:03d}"


def format_money(amount):
    return f"PHP {amount:.2f}"


# Longest run of digits accepted as a whole number. Anything longer is invalid:
# no menu, quantity or stock needs it, and int() refuses very long strings.
MAX_DIGITS = 18


def parse_whole_number(text):
    """A whole number from ASCII digits (0 or more), or None."""
    if not re.fullmatch(r"[0-9]+", text):
        return None
    digits = text.lstrip("0") or "0"
    return int(digits) if len(digits) <= MAX_DIGITS else None


def _parse_amount(text):
    """A Decimal of 0 or more with at most 2 decimals, or None."""
    if not re.fullmatch(r"[0-9]+(\.[0-9]{1,2})?", text):
        return None
    return Decimal(text)


# More than 2 decimal places is rejected, not rounded.
def parse_money(text):
    """A price or amount: a Decimal above 0 with at most 2 decimals, or None."""
    amount = _parse_amount(text)
    return amount if amount is not None and amount > 0 else None


def parse_fee(text):
    """A rental fee: a Decimal of 0 or more with at most 2 decimals, or None."""
    return _parse_amount(text)


# ---- Validators: return an error message, or None when the value is fine ----
def check_username(db, username):
    if not re.fullmatch(r"[A-Za-z0-9_]{3,20}", username):
        return MSG_BAD_USERNAME
    if find_user(db, username) is not None:
        return MSG_USERNAME_TAKEN
    return None


def check_password(password):
    return None if len(password) >= 6 else MSG_BAD_PASSWORD


# DATA_DESIGN rule 8: titles and addresses stay plain ASCII to avoid console
# display problems. Names and emails are shown on screen too, so the same rule
# is applied to them. The spec's "invalid characters" message is reused.
def is_plain_ascii(text):
    return text.isascii()


def check_full_name(full_name):
    if not 1 <= len(full_name) <= 40:
        return MSG_BAD_FULL_NAME
    return None if is_plain_ascii(full_name) else MSG_INVALID_CHARS


def check_email(email):
    if "@" not in email or "." not in email:
        return MSG_BAD_EMAIL
    return None if is_plain_ascii(email) else MSG_INVALID_CHARS


def check_address(address):
    """An empty address never gets here: an empty line cancels the checkout."""
    return None if is_plain_ascii(address) else MSG_INVALID_CHARS


# ---- Login and register ----
def login(db, username, password):
    """Return (user, None) on success, or (None, message)."""
    user = find_user(db, username)
    # The password is checked before the account status.
    if user is None or user.password_hash != hash_password(password):
        return None, MSG_BAD_LOGIN
    if user.status == "Deactivated":
        return None, MSG_DEACTIVATED
    return user, None


def register(db, username, password, full_name, email):
    """Validate everything, then save. Return (new_user, None) or (None, message)."""
    error = (check_username(db, username)
             or check_password(password)
             or check_full_name(full_name)
             or check_email(email))
    if error:
        return None, error
    user = User(
        user_id=next_id("U", [u.user_id for u in db.users]),
        username=username,
        password_hash=hash_password(password),
        full_name=full_name,
        email=email,
        role="user",
        wallet_balance=Decimal("0.00"),
        status="Active",
    )
    db.users.append(user)
    storage.save(db, "users")
    return user, None


# ---- Profile ----
def update_full_name(db, user, full_name):
    """Return None on success, or an error message."""
    error = check_full_name(full_name)
    if error:
        return error
    user.full_name = full_name
    storage.save(db, "users")
    return None


def update_email(db, user, email):
    """Return None on success, or an error message."""
    error = check_email(email)
    if error:
        return error
    user.email = email
    storage.save(db, "users")
    return None


# ---- Wallet ----
def check_top_up(amount_text):
    """The top-up checks on their own, so a form can re-ask. Message or None."""
    amount = parse_money(amount_text)
    if amount is None:
        return MSG_BAD_AMOUNT
    if amount > MAX_TOP_UP:
        return MSG_TOP_UP_TOO_BIG
    return None


def top_up(db, user, amount_text):
    """Return (amount, None) on success, or (None, message).

    Both tables are saved together, only after every check has passed."""
    error = check_top_up(amount_text)
    if error:
        return None, error
    amount = parse_money(amount_text)
    new_balance = user.wallet_balance + amount
    db.transactions.append(Transaction(
        transaction_id=next_id("T", [t.transaction_id for t in db.transactions]),
        user_id=user.user_id,
        date=today(),
        type="TOP_UP",
        amount=amount,
        balance_after=new_balance,
        order_id="N/A",
    ))
    user.wallet_balance = new_balance
    storage.save(db, "users", "transactions")
    return amount, None


def transactions_for(db, user):
    return [t for t in db.transactions if t.user_id == user.user_id]


# ---- Read-only history (Library, Rentals, Orders) ----
def game_title(db, game_id):
    """Title of any game, delisted ones included (old orders still show them)."""
    for game in db.games:
        if game.game_id == game_id:
            return game.title
    return game_id


def rental_status(rental, on_date):
    """Worked out from the date every time; the stored status can be stale."""
    if rental.return_date is not None:
        return "Returned"
    return "Overdue" if on_date > rental.due_date else "Active"


def library_for(db, user):
    """[(game, purchase_date)] for every Digital game the user has bought."""
    orders = {o.order_id: o for o in db.orders if o.user_id == user.user_id}
    games = {g.game_id: g for g in db.games}
    library = []
    for item in db.order_items:
        order = orders.get(item.order_id)
        game = games.get(item.game_id)
        if (order and game and game.format == "Digital"
                and item.mode == "BUY"):
            library.append((game, order.order_date))
    return library


def rentals_for(db, user):
    return [r for r in db.rentals if r.user_id == user.user_id]


def orders_for(db, user):
    return [o for o in db.orders if o.user_id == user.user_id]


def find_order(db, user, order_id):
    """The user's own order with this ID, or None (also for other people's)."""
    for order in orders_for(db, user):
        if order.order_id == order_id:
            return order
    return None


def items_for_order(db, order):
    return [i for i in db.order_items if i.order_id == order.order_id]


def item_type(item):
    """'Buy' or 'Rent 7 days', the same wording the cart table uses."""
    return "Buy" if item.mode == "BUY" else f"Rent {item.rental_days} days"


# ---- Browse, cart, wishlist ----
def visible_games(db):
    """Every game that is not delisted, in file order."""
    return [g for g in db.games if g.status != "Delisted"]


def find_visible_game(db, game_id):
    """A game customers may see, or None (delisted games count as not found)."""
    for game in visible_games(db):
        if game.game_id == game_id:
            return game
    return None


def has_overdue_rental(db, user):
    on_date = today()
    return any(rental_status(r, on_date) == "Overdue"
               for r in rentals_for(db, user))


def owns_game(db, user, game):
    return any(g.game_id == game.game_id for g, _ in library_for(db, user))


def quantity_in_cart(db, user, game):
    """Copies of this game already in the cart, in any mode."""
    return sum(c.quantity for c in db.cart
               if c.user_id == user.user_id and c.game_id == game.game_id)


def copies_left(db, user, game):
    """Copies of a physical or board game not already in this user's cart."""
    return game.stock - quantity_in_cart(db, user, game)


def check_can_add(db, user, game, mode):
    """Checks that need no typed input, run before any prompt. Rent-only
    checks come first, so renting a digital game says why it can't be
    rented. Return an error message, or None if the user may go on."""
    if mode == "RENT":
        if game.format == "Digital":
            return MSG_DIGITAL_RENT
        if not game.is_rentable:
            return MSG_NOT_RENTABLE
        if has_overdue_rental(db, user):
            return MSG_OVERDUE
    if game.format != "Digital":
        if game.stock == 0:
            return MSG_OUT_OF_STOCK
        if copies_left(db, user, game) <= 0:
            return MSG_ALL_IN_CART
    if game.format == "Digital" and owns_game(db, user, game):
        return MSG_ALREADY_OWN
    if game.format == "Digital" and quantity_in_cart(db, user, game) > 0:
        return MSG_ALREADY_IN_CART
    return None


def parse_quantity(text):
    """A whole number of 1 or more, or None."""
    quantity = parse_whole_number(text)
    return quantity if quantity is not None and quantity >= 1 else None


def parse_rental_days(text):
    return int(text) if text in ("3", "7", "14") else None


def check_quantity(db, user, game, quantity):
    """Cart stock check: copies already in the cart count toward the stock,
    and the message says how many are still left to add."""
    if game.format == "Digital":
        return None
    left = copies_left(db, user, game)
    if quantity > left:
        return f"Only {left} {'copy' if left == 1 else 'copies'} available."
    return None


def _put_in_cart(db, user, game, mode, days, quantity):
    for item in db.cart:
        if (item.user_id == user.user_id and item.game_id == game.game_id
                and item.mode == mode and item.rental_days == days):
            item.quantity += quantity
            return
    db.cart.append(CartItem(user.user_id, game.game_id, mode, days, quantity))


def add_to_cart(db, user, game, mode, days, quantity):
    """Call only after the checks above have passed."""
    _put_in_cart(db, user, game, mode, days, quantity)
    storage.save(db, "cart")


def wishlist_for(db, user):
    """[(wishlist_item, game)] for this user, without delisted games."""
    games = {g.game_id: g for g in visible_games(db)}
    return [(w, games[w.game_id]) for w in db.wishlist
            if w.user_id == user.user_id and w.game_id in games]


def _remove_from_wishlist(db, user, game):
    db.wishlist = [w for w in db.wishlist
                   if not (w.user_id == user.user_id
                           and w.game_id == game.game_id)]


def add_to_wishlist(db, user, game):
    """Return None on success, or an error message."""
    if any(w.user_id == user.user_id and w.game_id == game.game_id
           for w in db.wishlist):
        return MSG_WISHLIST_DUPLICATE
    db.wishlist.append(WishlistItem(user.user_id, game.game_id))
    storage.save(db, "wishlist")
    return None


def remove_from_wishlist(db, user, game):
    _remove_from_wishlist(db, user, game)
    storage.save(db, "wishlist")


def move_to_cart(db, user, game, quantity):
    """Put the game in the cart as a purchase and take it off the wishlist,
    in one save. Call only after the same checks as Buy have passed."""
    _put_in_cart(db, user, game, "BUY", 0, quantity)
    _remove_from_wishlist(db, user, game)
    storage.save(db, "cart", "wishlist")


# ---- Cart and checkout ----
def rental_fee(game, days):
    return {3: game.rental_fee_3, 7: game.rental_fee_7,
            14: game.rental_fee_14}[days]


def line_amount(item, game):
    """BUY: price x quantity. RENT: the fee for the chosen period x quantity."""
    each = game.price if item.mode == "BUY" else rental_fee(game, item.rental_days)
    return each * item.quantity


def cart_lines(db, user):
    """[(cart_item, game)] for this user, in cart order (delisted games too)."""
    games = {g.game_id: g for g in db.games}
    return [(c, games[c.game_id]) for c in db.cart
            if c.user_id == user.user_id and c.game_id in games]


def cart_total(lines):
    return sum((line_amount(item, game) for item, game in lines), Decimal("0.00"))


def needs_delivery(lines):
    """True if the cart has physical or board items (digital is e-mailed)."""
    return any(game.format != "Digital" for _, game in lines)


def remove_cart_item(db, item):
    db.cart = [c for c in db.cart if c is not item]
    storage.save(db, "cart")


def _check_checkout(db, user, lines):
    """The spec's checks, in order. Return an error message, or None."""
    total = cart_total(lines)
    if user.wallet_balance < total:
        return (f"Insufficient wallet balance. Total is {format_money(total)} "
                f"but you have {format_money(user.wallet_balance)}.")
    for _, game in lines:
        wanted = sum(i.quantity for i, g in lines if g.game_id == game.game_id)
        # A game delisted after it was put in the cart cannot be bought either.
        if game.status == "Delisted" or (
                game.format != "Digital" and wanted > game.stock):
            return f"Not enough stock for {game.title}."
    for _, game in lines:
        if game.format == "Digital" and owns_game(db, user, game):
            return f"You already own {game.title}."
    rent_lines = [(i, g) for i, g in lines if i.mode == "RENT"]
    # The admin may have made a game not rentable after it went in the cart.
    if any(g.format == "Digital" or not g.is_rentable for _, g in rent_lines):
        return MSG_NOT_RENTABLE
    if rent_lines and has_overdue_rental(db, user):
        return MSG_OVERDUE
    return None


def checkout(db, user, delivery_method, address):
    """Pay for the cart. delivery_method is "Pick-up" or "Delivery" when the
    cart has physical items, otherwise None.

    Every check runs before anything changes. Then one save writes the wallet,
    stock, cart, orders, order items, rentals and transactions together.
    Return (orders_placed, None), or (None, message)."""
    lines = cart_lines(db, user)
    if not lines:
        return None, MSG_CART_EMPTY
    error = _check_checkout(db, user, lines)
    if error:
        return None, error

    on_date = today()
    # The Email order (digital items) comes first, then the physical one.
    groups = [
        ("Email", "N/A", [l for l in lines if l[1].format == "Digital"]),
        (delivery_method,
         address if delivery_method == "Delivery" else "N/A",
         [l for l in lines if l[1].format != "Digital"]),
    ]
    balance = user.wallet_balance
    placed = []
    for method, order_address, group in groups:
        if not group:
            continue
        order = Order(
            order_id=next_id("O", [o.order_id for o in db.orders]),
            user_id=user.user_id,
            order_date=on_date,
            delivery_method=method,
            delivery_address=order_address,
            total=cart_total(group),
            status="Completed" if method == "Email" else "Processing",
        )
        db.orders.append(order)
        for item, game in group:
            db.order_items.append(OrderItem(
                order.order_id, game.game_id, item.mode, item.rental_days,
                item.quantity, line_amount(item, game)))
            if game.format != "Digital":
                game.stock -= item.quantity
                if game.stock == 0:
                    game.status = "Out of Stock"
            if item.mode == "RENT":
                for _ in range(item.quantity):  # one rental row per copy
                    db.rentals.append(Rental(
                        next_id("R", [r.rental_id for r in db.rentals]),
                        order.order_id, user.user_id, game.game_id, on_date,
                        on_date + timedelta(days=item.rental_days), None,
                        "Active"))
        for kind, mode in (("PURCHASE", "BUY"), ("RENTAL", "RENT")):
            amount = cart_total([l for l in group if l[0].mode == mode])
            if amount > 0:  # a zero amount is not written
                balance -= amount
                db.transactions.append(Transaction(
                    next_id("T", [t.transaction_id for t in db.transactions]),
                    user.user_id, on_date, kind, amount, balance,
                    order.order_id))
        placed.append(order)

    user.wallet_balance = balance
    db.cart = [c for c in db.cart if c.user_id != user.user_id]
    storage.save(db, "users", "games", "cart", "orders", "order_items",
                 "rentals", "transactions")
    return placed, None


# ---- Admin: games and restock ----
def find_game(db, game_id):
    """Any game, delisted ones included (admins see everything)."""
    for game in db.games:
        if game.game_id == game_id:
            return game
    return None


def check_title(title):
    if not 1 <= len(title) <= 40:
        return MSG_BAD_TITLE
    return None if is_plain_ascii(title) else MSG_INVALID_CHARS


def parse_stock(text):
    """A whole number of 0 or more, or None."""
    return parse_whole_number(text)


def check_fee_order(fee_3, fee_7, fee_14):
    return None if fee_3 <= fee_7 <= fee_14 else MSG_FEE_ORDER


def add_game(db, title, game_format, price, rental_fees, stock):
    """Add a game and save. rental_fees is (fee_3, fee_7, fee_14), or None for
    a game that is not rentable. Digital games are never rentable and always
    have stock -1. Call only after the values have been checked."""
    if game_format == "Digital":
        rental_fees = None
        stock = -1
    fees = rental_fees or (Decimal("0.00"),) * 3
    game = Game(
        game_id=next_id("G", [g.game_id for g in db.games]),
        title=title,
        format=game_format,
        price=price,
        is_rentable=rental_fees is not None,
        rental_fee_3=fees[0],
        rental_fee_7=fees[1],
        rental_fee_14=fees[2],
        stock=stock,
        status="Out of Stock" if stock == 0 else "Available",
    )
    db.games.append(game)
    storage.save(db, "games")
    return game


def edit_title(db, game, title):
    error = check_title(title)
    if error:
        return error
    game.title = title
    storage.save(db, "games")
    return None


def edit_price(db, game, price):
    game.price = price
    storage.save(db, "games")


def check_can_edit_rentable(game):
    return MSG_DIGITAL_RENT if game.format == "Digital" else None


def check_can_edit_fees(game):
    if game.format == "Digital":
        return MSG_DIGITAL_RENT
    return None if game.is_rentable else MSG_NOT_RENTABLE


def set_rental(db, game, rental_fees):
    """rental_fees is (fee_3, fee_7, fee_14), or None to make the game not
    rentable (all three fees then become 0.00)."""
    game.is_rentable = rental_fees is not None
    fees = rental_fees or (Decimal("0.00"),) * 3
    game.rental_fee_3, game.rental_fee_7, game.rental_fee_14 = fees
    storage.save(db, "games")


def delist_game(db, game):
    """Return None on success, or an error message."""
    if game.status == "Delisted":
        return MSG_ALREADY_DELISTED
    game.status = "Delisted"
    storage.save(db, "games")
    return None


def check_can_restock(game):
    if game.format == "Digital":
        return MSG_DIGITAL_NO_STOCK
    if game.status == "Delisted":
        return MSG_DELISTED_NO_RESTOCK
    return None


def parse_copies(text):
    """A whole number of 1 or more, or None."""
    copies = parse_stock(text)
    return copies if copies and copies >= 1 else None


def restock(db, game, copies):
    """Add copies; an Out of Stock game becomes Available again."""
    game.stock += copies
    if game.status == "Out of Stock":
        game.status = "Available"
    storage.save(db, "games")


# ---- Admin: orders, rentals, customers, summary ----
# Orders move forward along the path for their delivery method (DATA_DESIGN).
# An Email order is Completed as soon as it is paid; its Processing step is
# only here so a stray Processing Email order can still be finished.
ORDER_PATHS = {
    "Email": ["Processing", "Completed"],
    "Pick-up": ["Processing", "Ready for Pick-up", "Completed"],
    "Delivery": ["Processing", "Out for Delivery", "Completed"],
}


def username_of(db, user_id):
    for user in db.users:
        if user.user_id == user_id:
            return user.username
    return user_id


def next_status(order):
    """The next step on the order's path, or None if there is none."""
    path = ORDER_PATHS[order.delivery_method]
    if order.status not in path:
        return None
    index = path.index(order.status) + 1
    return path[index] if index < len(path) else None


def pending_orders(db):
    """Orders that are not Completed."""
    return [o for o in db.orders if o.status != "Completed"]


def find_updatable_order(db, order_id):
    for order in pending_orders(db):
        if order.order_id == order_id and next_status(order) is not None:
            return order
    return None


def advance_order(db, order):
    """Move the order to its next status and save. Return the new status."""
    order.status = next_status(order)
    storage.save(db, "orders")
    return order.status


def open_rentals(db):
    """Rentals with no return date (their status is worked out from today)."""
    return [r for r in db.rentals if r.return_date is None]


def find_rental(db, rental_id):
    for rental in db.rentals:
        if rental.rental_id == rental_id:
            return rental
    return None


def mark_returned(db, rental):
    """Return date is today, status Returned, and the game's stock goes up by
    one (Out of Stock becomes Available). Saved together."""
    rental.return_date = today()
    rental.status = "Returned"
    game = find_game(db, rental.game_id)
    if game is not None:
        game.stock += 1
        if game.status == "Out of Stock":
            game.status = "Available"
    storage.save(db, "rentals", "games")


def customers(db):
    """Customer accounts (admins are not listed), deactivated ones included."""
    return [u for u in db.users if u.role == "user"]


def find_customer(db, user_id):
    for user in customers(db):
        if user.user_id == user_id:
            return user
    return None


def deactivate(db, customer):
    """Return None on success, or an error message."""
    if customer.status == "Deactivated":
        return MSG_ALREADY_DEACTIVATED
    customer.status = "Deactivated"
    storage.save(db, "users")
    return None


def summary(db):
    """Totals for the Sales and Rental Summary screen (dict of values)."""
    on_date = today()
    zero = Decimal("0.00")
    sales = sum((i.line_total for i in db.order_items if i.mode == "BUY"), zero)
    rental_income = sum(
        (i.line_total for i in db.order_items if i.mode == "RENT"), zero)
    statuses = [rental_status(r, on_date) for r in db.rentals]
    return {
        "orders": len(db.orders),
        "sales": sales,
        "rental_income": rental_income,
        "total_income": sales + rental_income,
        "active": statuses.count("Active"),
        "overdue": statuses.count("Overdue"),
        "returned": statuses.count("Returned"),
    }
