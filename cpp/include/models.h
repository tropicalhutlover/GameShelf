#pragma once

#include <string>
#include <vector>

using namespace std;

using Cents = long long;

namespace Role {
inline const string USER = "user";
inline const string ADMIN = "admin";
}

namespace AccountStatus {
inline const string ACTIVE = "Active";
inline const string DEACTIVATED = "Deactivated";
}

namespace Format {
inline const string DIGITAL = "Digital";
inline const string PHYSICAL = "Physical";
inline const string BOARD = "Board";
}

namespace GameStatus {
inline const string AVAILABLE = "Available";
inline const string OUT_OF_STOCK = "Out of Stock";
inline const string DELISTED = "Delisted";
}

namespace Mode {
inline const string BUY = "BUY";
inline const string RENT = "RENT";
}

namespace Delivery {
inline const string EMAIL = "Email";
inline const string PICKUP = "Pick-up";
inline const string DELIVERY = "Delivery";
}

namespace OrderStatus {
inline const string PROCESSING = "Processing";
inline const string READY_FOR_PICKUP = "Ready for Pick-up";
inline const string OUT_FOR_DELIVERY = "Out for Delivery";
inline const string COMPLETED = "Completed";
}

namespace RentalStatus {
inline const string ACTIVE = "Active";
inline const string OVERDUE = "Overdue";
inline const string RETURNED = "Returned";
}

namespace TxType {
inline const string TOP_UP = "TOP_UP";
inline const string PURCHASE = "PURCHASE";
inline const string RENTAL = "RENTAL";
}

namespace Table {
constexpr int NONE = 0;
constexpr int USERS = 1 << 0;
constexpr int GAMES = 1 << 1;
constexpr int CART = 1 << 2;
constexpr int WISHLIST = 1 << 3;
constexpr int ORDERS = 1 << 4;
constexpr int ORDER_ITEMS = 1 << 5;
constexpr int RENTALS = 1 << 6;
constexpr int TRANSACTIONS = 1 << 7;
constexpr int ALL = USERS | GAMES | CART | WISHLIST | ORDERS | ORDER_ITEMS | RENTALS | TRANSACTIONS;
}

inline const string NA = "N/A";
constexpr int STOCK_NOT_TRACKED = -1;
constexpr Cents MAX_TOP_UP = 10000000;

struct User {
    string userId;
    string username;
    string passwordHash;
    string fullName;
    string email;
    string role;
    Cents walletBalance = 0;
    string status;
};

struct Game {
    string gameId;
    string title;
    string format;
    Cents price = 0;
    bool isRentable = false;
    Cents rentalFee3 = 0;
    Cents rentalFee7 = 0;
    Cents rentalFee14 = 0;
    int stock = 0;
    string status;
};

struct CartItem {
    string userId;
    string gameId;
    string mode;
    int rentalDays = 0;
    int quantity = 1;
};

struct WishlistItem {
    string userId;
    string gameId;
};

struct Order {
    string orderId;
    string userId;
    string orderDate;
    string deliveryMethod;
    string deliveryAddress;
    Cents total = 0;
    string status;
};

struct OrderItem {
    string orderId;
    string gameId;
    string mode;
    int rentalDays = 0;
    int quantity = 1;
    Cents lineTotal = 0;
};

struct Rental {
    string rentalId;
    string orderId;
    string userId;
    string gameId;
    string startDate;
    string dueDate;
    string returnDate;
    string status;
};

struct Transaction {
    string transactionId;
    string userId;
    string date;
    string type;
    Cents amount = 0;
    Cents balanceAfter = 0;
    string orderId;
};

struct Database {
    vector<User> users;
    vector<Game> games;
    vector<CartItem> cart;
    vector<WishlistItem> wishlist;
    vector<Order> orders;
    vector<OrderItem> orderItems;
    vector<Rental> rentals;
    vector<Transaction> transactions;
};
