"""Models: plain data holders, no behavior."""

from dataclasses import dataclass
from datetime import date
from decimal import Decimal
from typing import Optional


@dataclass
class User:
    user_id: str
    username: str
    password_hash: str
    full_name: str
    email: str
    role: str  # "user" or "admin"
    wallet_balance: Decimal
    status: str  # "Active" or "Deactivated"


@dataclass
class Game:
    game_id: str
    title: str
    format: str  # "Digital", "Physical" or "Board"
    price: Decimal
    is_rentable: bool
    rental_fee_3: Decimal
    rental_fee_7: Decimal
    rental_fee_14: Decimal
    stock: int  # -1 for Digital (not tracked)
    status: str  # "Available", "Out of Stock" or "Delisted"


@dataclass
class Order:
    order_id: str
    user_id: str
    order_date: date
    delivery_method: str  # "Email", "Pick-up" or "Delivery"
    delivery_address: str  # "N/A" unless Delivery
    total: Decimal
    status: str


@dataclass
class OrderItem:
    order_id: str
    game_id: str
    mode: str  # "BUY" or "RENT"
    rental_days: int  # 0 for BUY
    quantity: int
    line_total: Decimal


@dataclass
class Rental:
    rental_id: str
    order_id: str
    user_id: str
    game_id: str
    start_date: date
    due_date: date
    return_date: Optional[date]  # None until returned
    status: str  # as stored; the real status is worked out from today's date


@dataclass
class Transaction:
    transaction_id: str
    user_id: str
    date: date
    type: str  # "TOP_UP", "PURCHASE" or "RENTAL"
    amount: Decimal
    balance_after: Decimal
    order_id: str  # an order ID, or "N/A" for top-ups


@dataclass
class CartItem:
    user_id: str
    game_id: str
    mode: str  # "BUY" or "RENT"
    rental_days: int  # 0 for BUY
    quantity: int


@dataclass
class WishlistItem:
    user_id: str
    game_id: str


@dataclass
class Database:
    """Everything loaded from the CSV files."""
    users: list
    games: list
    cart: list
    wishlist: list
    orders: list
    order_items: list
    rentals: list
    transactions: list
