#pragma once
// field names follow the columns in docs/DATA_DESIGN.md.
// categorical fields (status, mode, format...) are kept as the exact CSV strings,
// so saving a file never changes how a value is written.
#include <string>

using Cents = long long;  // money in centavos: 2500.00 is stored as 250000

// allowed values
namespace Role          { inline const std::string USER = "user", ADMIN = "admin"; }
namespace AccountStatus { inline const std::string ACTIVE = "Active", DEACTIVATED = "Deactivated"; }
namespace Format        { inline const std::string DIGITAL = "Digital", PHYSICAL = "Physical", BOARD = "Board"; }
namespace GameStatus    { inline const std::string AVAILABLE = "Available", OUT_OF_STOCK = "Out of Stock", DELISTED = "Delisted"; }
namespace Mode          { inline const std::string BUY = "BUY", RENT = "RENT"; }
namespace Delivery      { inline const std::string EMAIL = "Email", PICKUP = "Pick-up", DELIVERY = "Delivery"; }
namespace OrderStatus   { inline const std::string PROCESSING = "Processing", READY_FOR_PICKUP = "Ready for Pick-up",
                                                   OUT_FOR_DELIVERY = "Out for Delivery", COMPLETED = "Completed"; }
namespace RentalStatus  { inline const std::string ACTIVE = "Active", OVERDUE = "Overdue", RETURNED = "Returned"; }
namespace TxType        { inline const std::string TOP_UP = "TOP_UP", PURCHASE = "PURCHASE", RENTAL = "RENTAL"; }

inline const std::string NA = "N/A";
constexpr int STOCK_NOT_TRACKED = -1;  // digital games

// records (one struct per CSV row)
struct User {
    std::string userId, username, passwordHash, fullName, email, role;
    Cents walletBalance = 0;
    std::string status;
};

struct Game {
    std::string gameId, title, format;
    Cents price = 0;
    bool isRentable = false;
    Cents rentalFee3 = 0, rentalFee7 = 0, rentalFee14 = 0;
    int stock = 0;
    std::string status;
};

struct CartItem {
    std::string userId, gameId, mode;
    int rentalDays = 0;  // 0 for BUY
    int quantity = 1;
};

struct WishlistItem {
    std::string userId, gameId;
};

struct Order {
    std::string orderId, userId, orderDate, deliveryMethod, deliveryAddress;
    Cents total = 0;
    std::string status;
};

struct OrderItem {
    std::string orderId, gameId, mode;
    int rentalDays = 0;
    int quantity = 1;
    Cents lineTotal = 0;
};

struct Rental {
    std::string rentalId, orderId, userId, gameId, startDate, dueDate, returnDate, status;
};

struct Transaction {
    std::string transactionId, userId, date, type;
    Cents amount = 0, balanceAfter = 0;
    std::string orderId;
};