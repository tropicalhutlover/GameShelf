"""Menus: print screens, read input, call the logic."""

import logic

WIDTH = 60

BANNER = r"""============================================================
      ____                      ____  _          _  __
     / ___| __ _ _ __ ___   ___/ ___|| |__   ___| |/ _|
    | |  _ / _` | '_ ` _ \ / _ \___ \| '_ \ / _ \ | |_
    | |_| | (_| | | | | | |  __/___) | | | |  __/ |  _|
     \____|\__,_|_| |_| |_|\___|____/|_| |_|\___|_|_|

       [ DIGITAL  |  PHYSICAL  |  TABLETOP  SYSTEM ]
============================================================"""

CUSTOMER_MENU = [
    "1. Browse Games", "2. My Cart", "3. My Wishlist", "4. My Wallet",
    "5. My Library", "6. My Rentals", "7. Order History", "8. My Profile",
    "0. Logout",
]
ADMIN_MENU = [
    "1. Manage Games", "2. Restock", "3. Update Order Status",
    "4. Rental Management", "5. Manage Customers",
    "6. Sales and Rental Summary", "0. Logout",
]


# One blank line before each heading or menu, nowhere else.
def screen_gap():
    print()


# All input is trimmed, passwords included.
TRIM_PASSWORD = True


def clean_input(text, is_password=False):
    if is_password and not TRIM_PASSWORD:
        return text
    return text.strip()


# A table cell is cut only when it is longer than its column; the cut
# text is the first (width - 3) characters plus "...".
def col(text, width):
    """Fit text into a fixed-width table column (cut if too long, then pad)."""
    text = str(text)
    if len(text) > width:
        text = text[:width - 3] + "..."
    return text.ljust(width)


# ---- Output helpers ----
def print_heading(title):
    print("=" * WIDTH)
    print(f"  {title}")
    print("=" * WIDTH)


def print_title(title):
    """Every screen with a table, list or menu starts with its title."""
    screen_gap()
    print(title)


def print_menu(lines, title=None):
    screen_gap()
    if title:
        print(title)
    for line in lines:
        print(line)


def pause():
    input("Press Enter to continue...")


# ---- Input helpers ----
def read_line(prompt, is_password=False):
    """Read one trimmed line. Return None (after a message) if it has control characters."""
    text = clean_input(input(prompt), is_password)
    if logic.has_control_chars(text):
        print(logic.MSG_INVALID_CHARS)
        return None
    return text


def ask(prompt, convert, is_password=False):
    """One try: read a line and pass it to convert(text), which returns
    (value, error). Return the value, or None after printing the error.
    Menus use this; form fields use ask_field()."""
    text = read_line(prompt, is_password)
    if text is None:
        return None
    value, error = convert(text)
    if error:
        print(error)
        return None
    return value


def form_hint():
    """Printed once at the start of every form, before its first field."""
    print(logic.MSG_CANCEL_HINT)


def ask_field(prompt, convert, is_password=False,
              cancel_message=logic.MSG_CANCELLED):
    """A form field. A bad value prints its message and asks the same field
    again, so earlier answers are kept. An empty line cancels the form: print
    cancel_message and return None. A valid value can be falsy (0 or False),
    so callers must test the result with `is None`."""
    while True:
        text = read_line(prompt, is_password)
        if text is None:  # control characters: the message is printed
            continue
        if text == "":
            if cancel_message:
                print(cancel_message)
            return None
        value, error = convert(text)
        if not error:
            return value
        print(error)


def checked(check):
    """convert for ask(): keep the text if check(text) finds no error."""
    return lambda text: (text, check(text))


def parsed(parse, message):
    """convert for ask(): use parse(text), or fail with the message if None."""
    def convert(text):
        value = parse(text)
        return value, (message if value is None else None)
    return convert


def number_in_range(low, high, message):
    """convert for ask_field(): a whole number from low to high."""
    def convert(text):
        number = logic.parse_whole_number(text)
        if number is None or not low <= number <= high:
            return None, message
        return number, None
    return convert


def yes_no(text):
    """convert for ask_field(): y or n in either case."""
    if text.lower() in ("y", "n"):
        return text.lower() == "y", None
    return None, logic.MSG_ANSWER_YES_NO


# Empty input gets the generic "not a number" message.
MSG_NOT_A_NUMBER = "Invalid input. Enter a number."


def read_number(prompt, low, high, out_of_range_message):
    """Read a whole number from low to high, or return None after printing why."""
    def convert(text):
        number = logic.parse_whole_number(text)
        if number is None:
            return None, MSG_NOT_A_NUMBER
        if not low <= number <= high:
            return None, out_of_range_message
        return number, None
    return ask(prompt, convert)


def read_menu_choice(last):
    """Return the chosen number, or None after printing an error."""
    return read_number("> ", 0, last,
                       f"Invalid choice. Enter a number from 0 to {last}.")


# ---- Start menu: login and register ----
def login_screen(db):
    username = read_line("Username: ")
    if username is None:
        return None
    password = read_line("Password: ", is_password=True)
    if password is None:
        return None
    user, error = logic.login(db, username, password)
    if error:
        print(error)
        return None
    print(logic.welcome_message(user))
    return user


def register_screen(db):
    """Each field is asked again until it is valid; an empty line cancels."""
    form_hint()
    username = ask_field("Username: ",
                         checked(lambda t: logic.check_username(db, t)))
    if username is None:
        return
    password = ask_field("Password: ", checked(logic.check_password),
                         is_password=True)
    if password is None:
        return
    full_name = ask_field("Full name: ", checked(logic.check_full_name))
    if full_name is None:
        return
    email = ask_field("Email: ", checked(logic.check_email))
    if email is None:
        return
    _, error = logic.register(db, username, password, full_name, email)
    print(error if error else logic.MSG_REGISTERED)


# ---- Customer screens ----
def profile_screen(db, user):
    while True:
        print_title("MY PROFILE")
        print(f"Username : {user.username}")
        print(f"Full name: {user.full_name}")
        print(f"Email    : {user.email}")
        print()
        print("1. Edit full name")
        print("2. Edit email")
        print("0. Back")
        choice = read_menu_choice(2)
        if choice == 0:
            return
        if choice == 1:
            form_hint()
            value = ask_field("Full name: ", checked(logic.check_full_name))
            update = logic.update_full_name
        elif choice == 2:
            form_hint()
            value = ask_field("Email: ", checked(logic.check_email))
            update = logic.update_email
        else:
            continue
        if value is None:
            continue
        error = update(db, user, value)
        print(error if error else logic.MSG_PROFILE_UPDATED)


def history_screen(db, user):
    mine = logic.transactions_for(db, user)
    print_title("TRANSACTION HISTORY")
    if not mine:
        print("No transactions yet.")
    else:
        print(f"{'Date':<12}{'Type':<10}{'Amount':<14}{'Balance':<14}Order")
        for t in mine:
            print(f"{t.date.isoformat():<12}{t.type:<10}"
                  f"{logic.format_money(t.amount):<14}"
                  f"{logic.format_money(t.balance_after):<14}{t.order_id}")
    pause()


def wallet_screen(db, user):
    while True:
        print_title("MY WALLET")
        print(f"Balance: {logic.format_money(user.wallet_balance)}")
        print()
        print("1. Add funds")
        print("2. Transaction history")
        print("0. Back")
        choice = read_menu_choice(2)
        if choice == 0:
            return
        if choice == 1:
            form_hint()
            text = ask_field("Amount to add: ", checked(logic.check_top_up))
            if text is None:
                continue
            amount, error = logic.top_up(db, user, text)
            if error:
                print(error)
            else:
                print(f"Added {logic.format_money(amount)} to your wallet. "
                      f"New balance: {logic.format_money(user.wallet_balance)}.")
        elif choice == 2:
            history_screen(db, user)


def library_screen(db, user):
    library = logic.library_for(db, user)
    print_title("MY LIBRARY")
    if not library:
        print(logic.MSG_NO_LIBRARY)
    else:
        print(f"{'ID':<6}{'Title':<32}Purchased")
        for game, bought_on in library:
            print(f"{col(game.game_id, 6)}{col(game.title, 32)}"
                  f"{bought_on.isoformat()}")
    pause()


def print_rentals_table(db, rentals):
    """The My Rentals table (the admin's customer-rentals view reuses it)."""
    on_date = logic.today()
    print(f"{'ID':<6}{'Game':<26}{'Rented':<12}{'Due':<12}{'Returned':<12}"
          "Status")
    for r in rentals:
        returned = r.return_date.isoformat() if r.return_date else "-"
        print(f"{col(r.rental_id, 6)}{col(logic.game_title(db, r.game_id), 26)}"
              f"{col(r.start_date.isoformat(), 12)}"
              f"{col(r.due_date.isoformat(), 12)}{col(returned, 12)}"
              f"{logic.rental_status(r, on_date)}")


def rentals_screen(db, user):
    rentals = logic.rentals_for(db, user)
    print_title("MY RENTALS")
    if not rentals:
        print(logic.MSG_NO_RENTALS)
    else:
        print_rentals_table(db, rentals)
    pause()


def order_detail_screen(db, order):
    """The order's own facts first, then one row per item."""
    print_title(f"ORDER {order.order_id}")
    print(f"Date   : {order.order_date.isoformat()}")
    print(f"Method : {order.delivery_method}")
    if order.delivery_method == "Delivery":
        print(f"Address: {order.delivery_address}")
    print(f"Status : {order.status}")
    print()
    print(f"{'Game':<32}{'Mode':<8}{'Days':<6}{'Qty':<5}Line total")
    for item in logic.items_for_order(db, order):
        mode = "Buy" if item.mode == "BUY" else "Rent"
        days = "-" if item.mode == "BUY" else str(item.rental_days)
        print(f"{col(logic.game_title(db, item.game_id), 32)}{col(mode, 8)}"
              f"{col(days, 6)}{col(item.quantity, 5)}"
              f"{logic.format_money(item.line_total)}")
    print(f"Total  : {logic.format_money(order.total)}")
    pause()


def order_history_screen(db, user):
    orders = logic.orders_for(db, user)
    if not orders:
        print_title("ORDER HISTORY")
        print(logic.MSG_NO_ORDERS)
        pause()
        return
    while True:
        print_title("ORDER HISTORY")
        print(f"{'ID':<6}{'Date':<12}{'Method':<11}{'Total':<14}Status")
        for o in orders:
            print(f"{col(o.order_id, 6)}{col(o.order_date.isoformat(), 12)}"
                  f"{col(o.delivery_method, 11)}"
                  f"{col(logic.format_money(o.total), 14)}{o.status}")
        text = read_line(
            "Enter an order ID to view its items (0 to go back): ")
        if text is None:
            continue
        if text == "0":
            return
        order = logic.find_order(db, user, text)
        if order is None:
            print(logic.MSG_ORDER_NOT_FOUND)
        else:
            order_detail_screen(db, order)


def collect_cart_request(db, user, game, mode, hint=True):
    """Run the Buy/Rent checks, then the prompts. Return (quantity, days), or
    None after printing why (a failed check, or the user cancelled). Pass
    hint=False when the form's hint was already printed."""
    error = logic.check_can_add(db, user, game, mode)
    if error:
        print(error)
        return None
    asks_quantity = game.format != "Digital"  # digital games always use 1
    if hint and (asks_quantity or mode == "RENT"):
        form_hint()
    quantity = 1
    if asks_quantity:
        def convert_quantity(text):
            number = logic.parse_quantity(text)
            if number is None:
                return None, logic.MSG_BAD_QUANTITY
            return number, logic.check_quantity(db, user, game, number)
        quantity = ask_field("Quantity: ", convert_quantity)
        if quantity is None:
            return None
    days = 0
    if mode == "RENT":
        days = ask_field("Rental period (3, 7, or 14 days): ",
                         parsed(logic.parse_rental_days, logic.MSG_BAD_PERIOD))
        if days is None:
            return None
    return quantity, days


def print_game_details(game):
    print(f"{game.game_id}  {game.title}")
    print(f"Format : {game.format}")
    print(f"Price  : {logic.format_money(game.price)}")
    if game.is_rentable and game.format != "Digital":
        print(f"Rent   : 3 days {logic.format_money(game.rental_fee_3)} | "
              f"7 days {logic.format_money(game.rental_fee_7)} | "
              f"14 days {logic.format_money(game.rental_fee_14)}")
    else:
        print("Rent   : Not rentable")
    if game.format == "Digital":
        print("Stock  : Digital (unlimited)")
    else:
        print(f"Stock  : {game.stock} available")
    print(f"Status : {game.status}")


def game_details_screen(db, user, game):
    """A successful Buy, Rent or Add to wishlist goes back to the game list;
    a rejected one stays here so the user can pick something else."""
    while True:
        screen_gap()
        print_game_details(game)
        print()
        print("1. Buy")
        print("2. Rent")
        print("3. Add to wishlist")
        print("0. Back")
        choice = read_menu_choice(3)
        if choice == 0:
            return
        if choice in (1, 2):
            mode = "BUY" if choice == 1 else "RENT"
            request = collect_cart_request(db, user, game, mode)
            if request is not None:
                quantity, days = request
                logic.add_to_cart(db, user, game, mode, days, quantity)
                print(logic.MSG_ADDED_TO_CART)
                return
        elif choice == 3:
            error = logic.add_to_wishlist(db, user, game)
            if error:
                print(error)
            else:
                print(logic.MSG_WISHLIST_ADDED)
                return


def browse_screen(db, user):
    games = logic.visible_games(db)
    while True:
        print_title("BROWSE GAMES")
        print(f"{'ID':<6}{'Title':<32}{'Format':<10}{'Price':<14}Status")
        for g in games:
            print(f"{col(g.game_id, 6)}{col(g.title, 32)}{col(g.format, 10)}"
                  f"{col(logic.format_money(g.price), 14)}{g.status}")
        text = read_line("Enter a game ID to view details (0 to go back): ")
        if text is None:
            continue
        if text == "0":
            return
        game = logic.find_visible_game(db, text)
        if game is None:
            print(logic.MSG_GAME_NOT_FOUND)
        else:
            game_details_screen(db, user, game)


def read_item_number(count, prompt):
    """Return a 0-based list index, or None if the user cancelled."""
    form_hint()
    number = ask_field(prompt,
                       number_in_range(1, count, logic.MSG_BAD_ITEM_NUMBER))
    return None if number is None else number - 1


def wishlist_screen(db, user):
    while True:
        items = logic.wishlist_for(db, user)
        print_title("MY WISHLIST")
        if not items:
            print(logic.MSG_WISHLIST_EMPTY)
            pause()
            return
        print(f"{'#':<3}{'Game':<27}{'Format':<10}Price")
        for n, (_, game) in enumerate(items, start=1):
            print(f"{n:<3}{col(game.title, 27)}{col(game.format, 10)}"
                  f"{logic.format_money(game.price)}")
        print()
        print("1. Remove an item")
        print("2. Move an item to cart")
        print("0. Back")
        choice = read_menu_choice(2)
        if choice == 0:
            return
        if choice == 1:
            index = read_item_number(len(items), "Item number to remove: ")
            if index is not None:
                logic.remove_from_wishlist(db, user, items[index][1])
                print(logic.MSG_WISHLIST_REMOVED)
        elif choice == 2:
            index = read_item_number(len(items),
                                     "Item number to move to cart: ")
            if index is not None:
                game = items[index][1]
                request = collect_cart_request(db, user, game, "BUY",
                                               hint=False)
                if request is not None:
                    logic.move_to_cart(db, user, game, request[0])
                    print(logic.MSG_MOVED_TO_CART)


def ask_yes_no(prompt):
    """A confirmation. y says yes; n or an empty line says no (the caller
    prints its own message). Anything else asks again, like a form field."""
    return ask_field(prompt, yes_no, cancel_message=None) is True


def checkout_flow(db, user, lines):
    """Ask for delivery and payment, then check out. Return True if an order
    was placed. A rejected or cancelled checkout prints why and returns False."""
    method = None
    address = "N/A"
    if logic.needs_delivery(lines):
        while True:
            screen_gap()
            print("Delivery method:")
            print("1. Pick-up")
            print("2. Delivery")
            print("0. Cancel")
            choice = read_menu_choice(2)
            if choice is not None:  # a bad choice shows the menu again
                break
        if choice == 0:
            print(logic.MSG_CHECKOUT_CANCELLED)
            return False
        method = "Pick-up" if choice == 1 else "Delivery"
        if method == "Delivery":
            form_hint()
            address = ask_field("Delivery address: ",
                                checked(logic.check_address),
                                cancel_message=logic.MSG_CHECKOUT_CANCELLED)
            if address is None:
                return False
    total = logic.cart_total(lines)
    print(f"Total to pay: {logic.format_money(total)} "
          f"(wallet balance: {logic.format_money(user.wallet_balance)})")
    if not ask_yes_no("Confirm payment? (y/n) "):
        print(logic.MSG_CHECKOUT_CANCELLED)
        return False
    orders, error = logic.checkout(db, user, method, address)
    if error:
        print(error)
        return False
    for order in orders:
        print(f"Order {order.order_id} placed ({order.delivery_method}). "
              f"Status: {order.status}.")
        print(f"Total paid: {logic.format_money(order.total)}.")
    return True


def cart_screen(db, user):
    while True:
        lines = logic.cart_lines(db, user)
        print_title("MY CART")
        if not lines:
            print(logic.MSG_CART_EMPTY)
            pause()
            return
        print(f"{'#':<3}{'Game':<27}{'Type':<14}{'Qty':<5}Amount")
        for n, (item, game) in enumerate(lines, start=1):
            print(f"{n:<3}{col(game.title, 27)}"
                  f"{col(logic.item_type(item), 14)}{item.quantity:<5}"
                  f"{logic.format_money(logic.line_amount(item, game))}")
        total = logic.format_money(logic.cart_total(lines))
        print(f"Subtotal: {total}")
        print(f"Total   : {total}")
        print()
        print("1. Remove an item")
        print("2. Checkout")
        print("0. Back")
        choice = read_menu_choice(2)
        if choice == 0:
            return
        if choice == 1:
            index = read_item_number(len(lines), "Item number to remove: ")
            if index is not None:
                logic.remove_cart_item(db, lines[index][0])
                print(logic.MSG_ITEM_REMOVED)
        elif choice == 2:
            if checkout_flow(db, user, lines):
                return  # the cart is now empty: back to the Customer Menu


# ---- Admin screens ----
def read_fees():
    """Ask for the three rental fees. A bad fee is asked again; fees out of
    order ask all three again. Return (fee_3, fee_7, fee_14), or None if the
    user cancelled."""
    while True:
        fees = []
        for days in (3, 7, 14):
            fee = ask_field(f"Rental fee for {days} days: ",
                            parsed(logic.parse_fee, logic.MSG_BAD_FEES))
            if fee is None:
                return None
            fees.append(fee)
        error = logic.check_fee_order(*fees)
        if not error:
            return tuple(fees)
        print(error)


def read_rental_setting():
    """Ask whether the game is rentable and, if so, for its three fees.
    Return (True, fees), (True, None) for 'not rentable', or (False, None)
    if the user cancelled."""
    rentable = ask_field("Rentable? (y/n) ", yes_no)
    if rentable is None:
        return False, None
    if not rentable:
        return True, None
    fees = read_fees()
    return fees is not None, fees


def view_all_games_screen(db):
    print_title("ALL GAMES")
    print(f"{'ID':<6}{'Title':<32}{'Format':<10}{'Price':<14}"
          f"{'Status':<14}Stock")
    for g in db.games:
        stock = "-" if g.format == "Digital" else str(g.stock)
        print(f"{col(g.game_id, 6)}{col(g.title, 32)}{col(g.format, 10)}"
              f"{col(logic.format_money(g.price), 14)}{col(g.status, 14)}"
              f"{stock}")
    pause()


def add_game_screen(db):
    """Each value is asked again until it is valid; an empty line cancels."""
    form_hint()
    title = ask_field("Title: ", checked(logic.check_title))
    if title is None:
        return
    choice = ask_field("Format (1=Digital, 2=Physical, 3=Board): ",
                       number_in_range(
                           1, 3, "Invalid choice. Enter a number from 1 to 3."))
    if choice is None:
        return
    game_format = ("Digital", "Physical", "Board")[choice - 1]
    price = ask_field("Price: ", parsed(logic.parse_money, logic.MSG_BAD_PRICE))
    if price is None:
        return

    rental_fees = None
    stock = -1
    if game_format != "Digital":
        ok, rental_fees = read_rental_setting()
        if not ok:
            return
        stock = ask_field("Starting stock: ",
                          parsed(logic.parse_stock, logic.MSG_BAD_STOCK))
        if stock is None:
            return

    game = logic.add_game(db, title, game_format, price, rental_fees, stock)
    print(f"Game {game.game_id} added.")


def read_existing_game(db):
    """Ask for a game ID. Return the game, or None after printing why."""
    text = read_line("Game ID: ")
    if text is None:
        return None
    game = logic.find_game(db, text)
    if game is None:
        print(logic.MSG_GAME_NOT_FOUND)
    return game


def edit_game_screen(db):
    game = read_existing_game(db)
    if game is None:
        return
    while True:
        screen_gap()
        print_game_details(game)
        print()
        print("1. Edit title")
        print("2. Edit price")
        print("3. Edit rentable setting")
        print("4. Edit rental fees")
        print("0. Back")
        choice = read_menu_choice(4)
        if choice is None:  # invalid input: the message is printed, ask again
            continue
        if choice == 0:
            return
        if choice == 1:
            form_hint()
            text = ask_field("Title: ", checked(logic.check_title))
            if text is None:
                continue
            error = logic.edit_title(db, game, text)
        elif choice == 2:
            form_hint()
            price = ask_field("Price: ",
                              parsed(logic.parse_money, logic.MSG_BAD_PRICE))
            if price is None:
                continue
            logic.edit_price(db, game, price)
            error = None
        elif choice == 3:
            error = logic.check_can_edit_rentable(game)
            if not error:
                form_hint()
                ok, rental_fees = read_rental_setting()
                if not ok:
                    continue
                logic.set_rental(db, game, rental_fees)
        elif choice == 4:
            error = logic.check_can_edit_fees(game)
            if not error:
                form_hint()
                rental_fees = read_fees()
                if rental_fees is None:
                    continue
                logic.set_rental(db, game, rental_fees)
        print(error if error else f"Game {game.game_id} updated.")


def delist_game_screen(db):
    game = read_existing_game(db)
    if game is None:
        return
    if game.status == "Delisted":
        print(logic.MSG_ALREADY_DELISTED)
        return
    if not ask_yes_no(f"Delist {game.title}? (y/n) "):
        return  # the spec gives no message for answering no
    logic.delist_game(db, game)
    print(f"Game {game.game_id} delisted.")


def manage_games_menu(db):
    while True:
        print_menu(["1. View all games", "2. Add a game", "3. Edit a game",
                    "4. Delist a game", "0. Back"], title="MANAGE GAMES")
        choice = read_menu_choice(4)
        if choice == 0:
            return
        if choice == 1:
            view_all_games_screen(db)
        elif choice == 2:
            add_game_screen(db)
        elif choice == 3:
            edit_game_screen(db)
        elif choice == 4:
            delist_game_screen(db)


def restock_screen(db):
    game = read_existing_game(db)
    if game is None:
        return
    error = logic.check_can_restock(game)
    if error:
        print(error)
        return
    form_hint()
    copies = ask_field("Copies to add: ",
                       parsed(logic.parse_copies, logic.MSG_BAD_COPIES))
    if copies is None:
        return
    logic.restock(db, game, copies)
    print(f"{game.title} restocked. Stock is now {game.stock}.")


def update_order_status_screen(db):
    while True:
        orders = logic.pending_orders(db)
        print_title("UPDATE ORDER STATUS")
        if not orders:
            print(logic.MSG_NO_ORDERS_TO_UPDATE)
            pause()
            return
        print(f"{'ID':<6}{'Date':<12}{'Customer':<14}{'Method':<11}Status")
        for o in orders:
            print(f"{col(o.order_id, 6)}{col(o.order_date.isoformat(), 12)}"
                  f"{col(logic.username_of(db, o.user_id), 14)}"
                  f"{col(o.delivery_method, 11)}{o.status}")
        text = read_line("Order ID (0 to go back): ")
        if text is None:
            continue
        if text == "0":
            return
        order = logic.find_updatable_order(db, text)
        if order is None:
            print(logic.MSG_ORDER_NOT_UPDATABLE)
        elif ask_yes_no(f"Mark order {order.order_id} as "
                        f"'{logic.next_status(order)}'? (y/n) "):
            status = logic.advance_order(db, order)
            print(f"Order {order.order_id} updated to {status}.")


def view_open_rentals_screen(db):
    rentals = logic.open_rentals(db)
    print_title("ACTIVE AND OVERDUE RENTALS")
    if not rentals:
        print(logic.MSG_NO_OPEN_RENTALS)
    else:
        on_date = logic.today()
        print(f"{'ID':<6}{'Customer':<14}{'Game':<20}{'Due':<12}Status")
        for r in rentals:
            print(f"{col(r.rental_id, 6)}"
                  f"{col(logic.username_of(db, r.user_id), 14)}"
                  f"{col(logic.game_title(db, r.game_id), 20)}"
                  f"{col(r.due_date.isoformat(), 12)}"
                  f"{logic.rental_status(r, on_date)}")
    pause()


def mark_returned_screen(db):
    text = read_line("Rental ID: ")
    if text is None:
        return
    rental = logic.find_rental(db, text)
    if rental is None:
        print(logic.MSG_RENTAL_NOT_FOUND)
        return
    if rental.return_date is not None:
        print(logic.MSG_ALREADY_RETURNED)
        return
    if ask_yes_no(f"Mark rental {rental.rental_id} as returned? (y/n) "):
        logic.mark_returned(db, rental)
        print(f"Rental {rental.rental_id} marked as returned.")


def rental_management_menu(db):
    while True:
        print_menu(["1. View active and overdue rentals",
                    "2. Mark a rental as returned", "0. Back"],
                   title="RENTAL MANAGEMENT")
        choice = read_menu_choice(2)
        if choice == 0:
            return
        if choice == 1:
            view_open_rentals_screen(db)
        elif choice == 2:
            mark_returned_screen(db)


def read_customer(db):
    """Ask for a customer ID. Return the customer, or None after printing why."""
    text = read_line("Customer ID: ")
    if text is None:
        return None
    customer = logic.find_customer(db, text)
    if customer is None:
        print(logic.MSG_CUSTOMER_NOT_FOUND)
    return customer


def view_customers_screen(db):
    print_title("CUSTOMERS")
    print(f"{'ID':<6}{'Username':<14}{'Full name':<23}{'Wallet':<14}Status")
    for u in logic.customers(db):
        print(f"{col(u.user_id, 6)}{col(u.username, 14)}"
              f"{col(u.full_name, 23)}"
              f"{col(logic.format_money(u.wallet_balance), 14)}{u.status}")
    pause()


def customer_rentals_screen(db):
    customer = read_customer(db)
    if customer is None:
        return
    rentals = logic.rentals_for(db, customer)
    print_title("CUSTOMER RENTALS")
    if not rentals:
        print(logic.MSG_CUSTOMER_NO_RENTALS)
    else:
        print_rentals_table(db, rentals)
    pause()


def deactivate_customer_screen(db):
    customer = read_customer(db)
    if customer is None:
        return
    if customer.status == "Deactivated":
        print(logic.MSG_ALREADY_DEACTIVATED)
        return
    if ask_yes_no(f"Deactivate {customer.username}? (y/n) "):
        logic.deactivate(db, customer)
        print(f"Account {customer.user_id} deactivated.")


def manage_customers_menu(db):
    while True:
        print_menu(["1. View customers", "2. View a customer's rentals",
                    "3. Deactivate a customer", "0. Back"],
                   title="MANAGE CUSTOMERS")
        choice = read_menu_choice(3)
        if choice == 0:
            return
        if choice == 1:
            view_customers_screen(db)
        elif choice == 2:
            customer_rentals_screen(db)
        elif choice == 3:
            deactivate_customer_screen(db)


def summary_screen(db):
    s = logic.summary(db)
    print_title("SALES AND RENTAL SUMMARY")
    print(f"{'Orders placed':<23}: {s['orders']}")
    print(f"{'Sales (purchases)':<23}: {logic.format_money(s['sales'])}")
    print(f"{'Rental income':<23}: {logic.format_money(s['rental_income'])}")
    print(f"{'Total income':<23}: {logic.format_money(s['total_income'])}")
    print(f"{'Active rentals':<23}: {s['active']}")
    print(f"{'Overdue rentals':<23}: {s['overdue']}")
    print(f"{'Returned rentals':<23}: {s['returned']}")
    pause()


def role_menu(title, lines, handlers):
    """Customer/Admin menu. handlers maps a menu number to its screen."""
    while True:
        screen_gap()
        print_heading(title)
        for line in lines:
            print(line)
        choice = read_menu_choice(len(lines) - 1)
        if choice == 0:
            return
        if choice in handlers:
            handlers[choice]()


def customer_menu(db, user):
    role_menu("CUSTOMER MENU", CUSTOMER_MENU, {
        1: lambda: browse_screen(db, user),
        2: lambda: cart_screen(db, user),
        3: lambda: wishlist_screen(db, user),
        4: lambda: wallet_screen(db, user),
        5: lambda: library_screen(db, user),
        6: lambda: rentals_screen(db, user),
        7: lambda: order_history_screen(db, user),
        8: lambda: profile_screen(db, user),
    })


def start_menu(db):
    while True:
        print_menu(["1. Login", "2. Register", "0. Exit"])
        choice = read_menu_choice(2)
        if choice == 0:
            print("Goodbye!")
            return
        if choice == 1:
            user = login_screen(db)
            if user is not None:
                if user.role == "admin":
                    role_menu("ADMIN MENU", ADMIN_MENU, {
                        1: lambda: manage_games_menu(db),
                        2: lambda: restock_screen(db),
                        3: lambda: update_order_status_screen(db),
                        4: lambda: rental_management_menu(db),
                        5: lambda: manage_customers_menu(db),
                        6: lambda: summary_screen(db),
                    })
                else:
                    customer_menu(db, user)
        elif choice == 2:
            register_screen(db)


def run(db):
    print(BANNER)
    start_menu(db)
