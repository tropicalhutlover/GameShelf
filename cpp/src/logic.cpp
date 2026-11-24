#include "logic.h"

#include <algorithm>
#include <map>
#include <vector>

#include "sha256.h"
#include "utils.h"

using namespace std;

namespace logic {

namespace {

Result failure(const string& message) {
    Result result;
    result.ok = false;
    result.message = message;
    return result;
}

Result success(const string& message, int changed = Table::NONE) {
    Result result;
    result.ok = true;
    result.message = message;
    result.changed = changed;
    return result;
}

Game* findGame(Database& db, const string& id) {
    auto it = find_if(db.games.begin(), db.games.end(), [&](const Game& g) { return g.gameId == id; });
    return it == db.games.end() ? nullptr : &*it;
}

const Game* findGame(const Database& db, const string& id) {
    auto it = find_if(db.games.begin(), db.games.end(), [&](const Game& g) { return g.gameId == id; });
    return it == db.games.end() ? nullptr : &*it;
}

Order* findOrder(Database& db, const string& id) {
    auto it = find_if(db.orders.begin(), db.orders.end(), [&](const Order& o) { return o.orderId == id; });
    return it == db.orders.end() ? nullptr : &*it;
}

vector<string> idsFrom(const Database& db, int table) {
    vector<string> ids;
    switch (table) {
        case Table::USERS:
            for (const User& u : db.users) ids.push_back(u.userId);
            break;
        case Table::GAMES:
            for (const Game& g : db.games) ids.push_back(g.gameId);
            break;
        case Table::ORDERS:
            for (const Order& o : db.orders) ids.push_back(o.orderId);
            break;
        case Table::RENTALS:
            for (const Rental& r : db.rentals) ids.push_back(r.rentalId);
            break;
        case Table::TRANSACTIONS:
            for (const Transaction& t : db.transactions) ids.push_back(t.transactionId);
            break;
    }
    return ids;
}

Cents feeForDays(const Game& game, int days) {
    if (days == 3) return game.rentalFee3;
    if (days == 7) return game.rentalFee7;
    if (days == 14) return game.rentalFee14;
    return 0;
}

int cartQuantityForGame(const Database& db, const User& user, const string& gameId) {
    int total = 0;
    for (const CartItem& item : db.cart) {
        if (item.userId == user.userId && item.gameId == gameId) total += item.quantity;
    }
    return total;
}

vector<size_t> cartPositions(const Database& db, const User& user) {
    vector<size_t> positions;
    for (size_t i = 0; i < db.cart.size(); ++i) {
        if (db.cart[i].userId == user.userId) positions.push_back(i);
    }
    return positions;
}

Cents sumOrderItems(const Database& db, const string& orderId, const string& mode) {
    Cents total = 0;
    for (const OrderItem& item : db.orderItems) {
        if (item.orderId == orderId && item.mode == mode) total += item.lineTotal;
    }
    return total;
}

}

string validateUsername(const Database& db, const string& value) {
    if (value.size() < 3 || value.size() > 20) {
        return "Username must be 3-20 letters, numbers, or underscores.";
    }
    for (char c : value) {
        bool ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
                  (c >= '0' && c <= '9') || c == '_';
        if (!ok) return "Username must be 3-20 letters, numbers, or underscores.";
    }
    if (any_of(db.users.begin(), db.users.end(), [&](const User& u) { return u.username == value; })) {
        return "Username already taken.";
    }
    return "";
}

string validatePassword(const string& value) {
    if (value.size() < 6) return "Password must be at least 6 characters.";
    return "";
}

string validateFullName(const string& value) {
    if (value.empty() || value.size() > 40 || !util::isAscii(value)) {
        return "Full name must be 1-40 characters.";
    }
    return "";
}

string validateEmail(const string& value) {
    if (!util::isValidEmail(value) || !util::isAscii(value)) return "Enter a valid email address.";
    return "";
}

string validateAddress(const string& value) {
    if (value.empty() || !util::isAscii(value)) return "A delivery address is required.";
    return "";
}

bool ownsDigitalGame(const Database& db, const User& user, const string& gameId) {
    const Game* game = findGame(db, gameId);
    if (game == nullptr || game->format != Format::DIGITAL) return false;
    for (const Order& order : db.orders) {
        if (order.userId != user.userId) continue;
        for (const OrderItem& item : db.orderItems) {
            if (item.orderId == order.orderId && item.gameId == gameId && item.mode == Mode::BUY) return true;
        }
    }
    return false;
}

bool hasOverdueRental(const Database& db, const string& userId) {
    string current = util::today();
    for (const Rental& rental : db.rentals) {
        if (rental.userId == userId && rental.returnDate.empty() && rental.dueDate < current) return true;
    }
    return false;
}

string rentalStatus(const Rental& rental) {
    if (!rental.returnDate.empty()) return RentalStatus::RETURNED;
    if (rental.dueDate < util::today()) return RentalStatus::OVERDUE;
    return RentalStatus::ACTIVE;
}

Cents cartItemTotal(const Database& db, const CartItem& item) {
    const Game* game = findGame(db, item.gameId);
    if (game == nullptr) return 0;
    if (item.mode == Mode::BUY) return game->price * item.quantity;
    if (item.mode == Mode::RENT) return feeForDays(*game, item.rentalDays) * item.quantity;
    return 0;
}

Result login(const Database& db, const string& username, const string& password, User*& out) {
    string hash = sha::hash(password);
    const User* found = nullptr;
    for (const User& user : db.users) {
        if (user.username == username) {
            found = &user;
            break;
        }
    }
    if (found == nullptr || found->passwordHash != hash) {
        return failure("Incorrect username or password.");
    }
    if (found->status == AccountStatus::DEACTIVATED) {
        return failure("This account has been deactivated.");
    }
    out = const_cast<User*>(found);
    return success("Welcome, " + found->fullName + "!");
}

Result registerUser(Database& db, const string& username, const string& password,
                    const string& fullName, const string& email) {
    string error = validateUsername(db, username);
    if (!error.empty()) return failure(error);
    error = validatePassword(password);
    if (!error.empty()) return failure(error);
    error = validateFullName(fullName);
    if (!error.empty()) return failure(error);
    error = validateEmail(email);
    if (!error.empty()) return failure(error);

    User user;
    user.userId = util::nextId("U", idsFrom(db, Table::USERS));
    user.username = username;
    user.passwordHash = sha::hash(password);
    user.fullName = fullName;
    user.email = email;
    user.role = Role::USER;
    user.walletBalance = 0;
    user.status = AccountStatus::ACTIVE;
    db.users.push_back(user);
    return success("Account created. You can now log in.", Table::USERS);
}

Result editProfile(Database& db, User& user, const string& fullName, const string& email) {
    (void)db;
    string error = validateFullName(fullName);
    if (!error.empty()) return failure(error);
    error = validateEmail(email);
    if (!error.empty()) return failure(error);
    user.fullName = fullName;
    user.email = email;
    return success("Profile updated.", Table::USERS);
}

Result topUp(Database& db, User& user, Cents amount) {
    if (amount <= 0) return failure("Invalid amount. Enter a number greater than 0.");
    if (amount > MAX_TOP_UP) return failure("The maximum top-up is PHP 100000.00.");
    user.walletBalance += amount;

    Transaction tx;
    tx.transactionId = util::nextId("T", idsFrom(db, Table::TRANSACTIONS));
    tx.userId = user.userId;
    tx.date = util::today();
    tx.type = TxType::TOP_UP;
    tx.amount = amount;
    tx.balanceAfter = user.walletBalance;
    tx.orderId = NA;
    db.transactions.push_back(tx);

    return success("Added PHP " + util::formatAmount(amount) + " to your wallet. New balance: PHP " +
                   util::formatAmount(user.walletBalance) + ".", Table::USERS | Table::TRANSACTIONS);
}

Result addToCart(Database& db, User& user, const string& gameId, const string& mode,
                 int rentalDays, int quantity) {
    Game* game = findGame(db, gameId);
    if (game == nullptr || game->status == GameStatus::DELISTED) return failure("Game not found.");
    if (quantity < 1) return failure("Invalid quantity. Enter a whole number of 1 or more.");

    if (game->format != Format::DIGITAL) {
        int available = game->stock - cartQuantityForGame(db, user, gameId);
        if (available <= 0) return failure("This game is out of stock.");
        if (quantity > available) {
            return failure("Only " + to_string(available) + " copies available.");
        }
    }

    if (mode == Mode::BUY) {
        if (game->format == Format::DIGITAL) {
            if (ownsDigitalGame(db, user, gameId)) return failure("You already own this game.");
            for (const CartItem& item : db.cart) {
                if (item.userId == user.userId && item.gameId == gameId) {
                    return failure("This game is already in your cart.");
                }
            }
        }
        rentalDays = 0;
    } else if (mode == Mode::RENT) {
        if (game->format == Format::DIGITAL) return failure("Digital games cannot be rented.");
        if (!game->isRentable) return failure("This game is not available for rent.");
        if (rentalDays != 3 && rentalDays != 7 && rentalDays != 14) {
            return failure("Rental period must be 3, 7, or 14 days.");
        }
        if (hasOverdueRental(db, user.userId)) {
            return failure("You have an overdue rental. Return it before renting again.");
        }
    } else {
        return failure("Game not found.");
    }

    if (game->format == Format::DIGITAL) quantity = 1;

    for (CartItem& item : db.cart) {
        if (item.userId == user.userId && item.gameId == gameId &&
            item.mode == mode && item.rentalDays == rentalDays) {
            item.quantity += quantity;
            return success("Added to your cart.", Table::CART);
        }
    }

    CartItem item;
    item.userId = user.userId;
    item.gameId = gameId;
    item.mode = mode;
    item.rentalDays = rentalDays;
    item.quantity = quantity;
    db.cart.push_back(item);
    return success("Added to your cart.", Table::CART);
}

Result removeCartItem(Database& db, User& user, int index) {
    vector<size_t> positions = cartPositions(db, user);
    if (index < 1 || index > static_cast<int>(positions.size())) {
        return failure("Invalid item number.");
    }
    db.cart.erase(db.cart.begin() + static_cast<ptrdiff_t>(positions[index - 1]));
    return success("Item removed.", Table::CART);
}

Result checkout(Database& db, User& user, const string& deliveryMethod, const string& address) {
    vector<size_t> positions = cartPositions(db, user);
    if (positions.empty()) return failure("Your cart is empty.");

    vector<CartItem> items;
    Cents total = 0;
    for (size_t position : positions) {
        CartItem item = db.cart[position];
        total += cartItemTotal(db, item);
        items.push_back(item);
    }

    if (user.walletBalance < total) {
        return failure("Insufficient wallet balance. Total is PHP " + util::formatAmount(total) +
                       " but you have PHP " + util::formatAmount(user.walletBalance) + ".");
    }

    map<string, int> physicalQuantities;
    for (const CartItem& item : items) {
        const Game* game = findGame(db, item.gameId);
        if (game == nullptr || game->status == GameStatus::DELISTED) {
            string title = game == nullptr ? item.gameId : game->title;
            return failure("Not enough stock for " + title + ".");
        }
        if (game->format != Format::DIGITAL) physicalQuantities[item.gameId] += item.quantity;
    }
    for (const auto& entry : physicalQuantities) {
        Game* game = findGame(db, entry.first);
        if (game != nullptr && game->stock < entry.second) {
            return failure("Not enough stock for " + game->title + ".");
        }
    }

    for (const CartItem& item : items) {
        const Game* game = findGame(db, item.gameId);
        if (game != nullptr && game->format == Format::DIGITAL && item.mode == Mode::BUY &&
            ownsDigitalGame(db, user, item.gameId)) {
            return failure("You already own " + game->title + ".");
        }
    }

    bool hasRental = any_of(items.begin(), items.end(), [](const CartItem& item) {
        return item.mode == Mode::RENT;
    });
    if (hasRental && hasOverdueRental(db, user.userId)) {
        return failure("You have an overdue rental. Return it before renting again.");
    }

    string currentDate = util::today();
    vector<size_t> digitalIndexes;
    vector<size_t> physicalIndexes;
    for (size_t i = 0; i < items.size(); ++i) {
        const Game* game = findGame(db, items[i].gameId);
        if (game != nullptr && game->format == Format::DIGITAL) digitalIndexes.push_back(i);
        else physicalIndexes.push_back(i);
    }

    vector<string> createdOrderIds;
    vector<string> itemOrderIds(items.size());

    auto createOrder = [&](const string& method, const string& orderAddress,
                           const vector<size_t>& indexes, const string& status) {
        Order order;
        order.orderId = util::nextId("O", idsFrom(db, Table::ORDERS));
        order.userId = user.userId;
        order.orderDate = currentDate;
        order.deliveryMethod = method;
        order.deliveryAddress = orderAddress;
        order.total = 0;
        order.status = status;
        for (size_t index : indexes) order.total += cartItemTotal(db, items[index]);
        db.orders.push_back(order);
        createdOrderIds.push_back(order.orderId);
        for (size_t index : indexes) {
            const CartItem& item = items[index];
            OrderItem orderItem;
            orderItem.orderId = order.orderId;
            orderItem.gameId = item.gameId;
            orderItem.mode = item.mode;
            orderItem.rentalDays = item.rentalDays;
            orderItem.quantity = item.quantity;
            orderItem.lineTotal = cartItemTotal(db, item);
            db.orderItems.push_back(orderItem);
            itemOrderIds[index] = order.orderId;
        }
        return order;
    };

    if (!digitalIndexes.empty()) {
        createOrder(Delivery::EMAIL, NA, digitalIndexes, OrderStatus::COMPLETED);
    }
    if (!physicalIndexes.empty()) {
        createOrder(deliveryMethod, deliveryMethod == Delivery::DELIVERY ? address : NA,
                    physicalIndexes, OrderStatus::PROCESSING);
    }

    for (size_t index = 0; index < items.size(); ++index) {
        if (items[index].mode != Mode::RENT) continue;
        const Game* game = findGame(db, items[index].gameId);
        if (game == nullptr || game->format == Format::DIGITAL) continue;
        for (int copy = 0; copy < items[index].quantity; ++copy) {
            Rental rental;
            rental.rentalId = util::nextId("R", idsFrom(db, Table::RENTALS));
            rental.orderId = itemOrderIds[index];
            rental.userId = user.userId;
            rental.gameId = items[index].gameId;
            rental.startDate = currentDate;
            rental.dueDate = util::addDays(currentDate, items[index].rentalDays);
            rental.returnDate = "";
            rental.status = RentalStatus::ACTIVE;
            db.rentals.push_back(rental);
        }
    }

    for (const auto& entry : physicalQuantities) {
        Game* game = findGame(db, entry.first);
        if (game == nullptr) continue;
        game->stock -= entry.second;
        if (game->stock == 0 && game->status != GameStatus::DELISTED) game->status = GameStatus::OUT_OF_STOCK;
    }

    Cents runningBalance = user.walletBalance;
    for (const string& orderId : createdOrderIds) {
        Cents purchaseTotal = sumOrderItems(db, orderId, Mode::BUY);
        Cents rentalTotal = sumOrderItems(db, orderId, Mode::RENT);
        if (purchaseTotal > 0) {
            runningBalance -= purchaseTotal;
            Transaction tx;
            tx.transactionId = util::nextId("T", idsFrom(db, Table::TRANSACTIONS));
            tx.userId = user.userId;
            tx.date = currentDate;
            tx.type = TxType::PURCHASE;
            tx.amount = purchaseTotal;
            tx.balanceAfter = runningBalance;
            tx.orderId = orderId;
            db.transactions.push_back(tx);
        }
        if (rentalTotal > 0) {
            runningBalance -= rentalTotal;
            Transaction tx;
            tx.transactionId = util::nextId("T", idsFrom(db, Table::TRANSACTIONS));
            tx.userId = user.userId;
            tx.date = currentDate;
            tx.type = TxType::RENTAL;
            tx.amount = rentalTotal;
            tx.balanceAfter = runningBalance;
            tx.orderId = orderId;
            db.transactions.push_back(tx);
        }
    }
    user.walletBalance = runningBalance;

    db.cart.erase(remove_if(db.cart.begin(), db.cart.end(),
                                 [&](const CartItem& item) { return item.userId == user.userId; }),
                  db.cart.end());

    Result result;
    result.ok = true;
    result.changed = Table::USERS | Table::GAMES | Table::CART | Table::ORDERS |
                     Table::ORDER_ITEMS | Table::RENTALS | Table::TRANSACTIONS;
    for (const string& orderId : createdOrderIds) {
        Order* order = findOrder(db, orderId);
        if (order == nullptr) continue;
        result.lines.push_back("Order " + order->orderId + " placed (" + order->deliveryMethod +
                               "). Status: " + order->status + ".");
        result.lines.push_back("Total paid: PHP " + util::formatAmount(order->total) + ".");
    }
    return result;
}

Result addToWishlist(Database& db, User& user, const string& gameId) {
    const Game* game = findGame(db, gameId);
    if (game == nullptr || game->status == GameStatus::DELISTED) return failure("Game not found.");
    for (const WishlistItem& item : db.wishlist) {
        if (item.userId == user.userId && item.gameId == gameId) {
            return failure("Game is already in your wishlist.");
        }
    }
    WishlistItem item;
    item.userId = user.userId;
    item.gameId = gameId;
    db.wishlist.push_back(item);
    return success("Added to your wishlist.", Table::WISHLIST);
}

Result removeWishlist(Database& db, User& user, const string& gameId) {
    auto it = find_if(db.wishlist.begin(), db.wishlist.end(), [&](const WishlistItem& item) {
        return item.userId == user.userId && item.gameId == gameId;
    });
    if (it == db.wishlist.end()) return failure("Game not found.");
    db.wishlist.erase(it);
    return success("Removed from your wishlist.", Table::WISHLIST);
}

Result moveWishlistToCart(Database& db, User& user, const string& gameId, int quantity) {
    Result added = addToCart(db, user, gameId, Mode::BUY, 0, quantity);
    if (!added.ok) return added;
    auto it = find_if(db.wishlist.begin(), db.wishlist.end(), [&](const WishlistItem& item) {
        return item.userId == user.userId && item.gameId == gameId;
    });
    if (it != db.wishlist.end()) db.wishlist.erase(it);
    added.message = "Moved to your cart.";
    added.changed |= Table::WISHLIST;
    return added;
}

string validateGameTitle(const string& value) {
    if (value.empty() || value.size() > 40 || !util::isAscii(value)) {
        return "Title must be 1-40 characters.";
    }
    return "";
}

Result addGame(Database& db, const string& title, const string& format, Cents price,
               bool isRentable, Cents fee3, Cents fee7, Cents fee14, int stock) {
    string error = validateGameTitle(title);
    if (!error.empty()) return failure(error);
    if (format != Format::DIGITAL && format != Format::PHYSICAL && format != Format::BOARD) {
        return failure("Game not found.");
    }
    if (price <= 0) return failure("Price must be greater than 0.");

    if (format == Format::DIGITAL) {
        isRentable = false;
        fee3 = fee7 = fee14 = 0;
        stock = STOCK_NOT_TRACKED;
    } else {
        if (stock < 0) return failure("Stock must be a whole number of 0 or more.");
        if (!isRentable) fee3 = fee7 = fee14 = 0;
        if (isRentable && !(fee3 >= 0 && fee7 >= 0 && fee14 >= 0)) {
            return failure("Rental fees must be 0 or more.");
        }
        if (isRentable && !(fee3 <= fee7 && fee7 <= fee14)) {
            return failure("Rental fees must not decrease: 3 days <= 7 days <= 14 days.");
        }
    }

    if (fee3 < 0 || fee7 < 0 || fee14 < 0) {
        return failure("Rental fees must be 0 or more.");
    }

    Game game;
    game.gameId = util::nextId("G", idsFrom(db, Table::GAMES));
    game.title = title;
    game.format = format;
    game.price = price;
    game.isRentable = isRentable;
    game.rentalFee3 = fee3;
    game.rentalFee7 = fee7;
    game.rentalFee14 = fee14;
    game.stock = stock;
    game.status = format == Format::DIGITAL
                      ? GameStatus::AVAILABLE
                      : (stock == 0 ? GameStatus::OUT_OF_STOCK : GameStatus::AVAILABLE);
    db.games.push_back(game);
    return success("Game " + game.gameId + " added.", Table::GAMES);
}

Result editGame(Database& db, const string& gameId, const string& title, Cents price,
                bool isRentable, Cents fee3, Cents fee7, Cents fee14) {
    Game* game = findGame(db, gameId);
    if (game == nullptr) return failure("Game not found.");
    string error = validateGameTitle(title);
    if (!error.empty()) return failure(error);
    if (price <= 0) return failure("Price must be greater than 0.");
    if (fee3 < 0 || fee7 < 0 || fee14 < 0) {
        return failure("Rental fees must be 0 or more.");
    }
    if (game->format == Format::DIGITAL) {
        isRentable = false;
        fee3 = fee7 = fee14 = 0;
    } else if (!isRentable) {
        fee3 = fee7 = fee14 = 0;
    } else if (!(fee3 <= fee7 && fee7 <= fee14)) {
        return failure("Rental fees must not decrease: 3 days <= 7 days <= 14 days.");
    }

    game->title = title;
    game->price = price;
    game->isRentable = isRentable;
    game->rentalFee3 = fee3;
    game->rentalFee7 = fee7;
    game->rentalFee14 = fee14;
    return success("Game " + game->gameId + " updated.", Table::GAMES);
}

Result delistGame(Database& db, const string& gameId) {
    Game* game = findGame(db, gameId);
    if (game == nullptr) return failure("Game not found.");
    if (game->status == GameStatus::DELISTED) return failure("Game is already delisted.");
    game->status = GameStatus::DELISTED;
    return success("Game " + game->gameId + " delisted.", Table::GAMES);
}

Result restockGame(Database& db, const string& gameId, int copies) {
    Game* game = findGame(db, gameId);
    if (game == nullptr) return failure("Game not found.");
    if (game->format == Format::DIGITAL) return failure("Digital games do not use stock.");
    if (game->status == GameStatus::DELISTED) return failure("Delisted games cannot be restocked.");
    if (copies < 1) return failure("Copies must be a whole number of 1 or more.");

    game->stock += copies;
    if (game->stock > 0) game->status = GameStatus::AVAILABLE;
    return success(game->title + " restocked. Stock is now " + to_string(game->stock) + ".", Table::GAMES);
}

Result updateOrderStatus(Database& db, const string& orderId) {
    Order* order = findOrder(db, orderId);
    if (order == nullptr || order->status == OrderStatus::COMPLETED) {
        return failure("Order not found or already completed.");
    }

    if (order->deliveryMethod == Delivery::PICKUP) {
        if (order->status == OrderStatus::PROCESSING) {
            order->status = OrderStatus::READY_FOR_PICKUP;
        } else if (order->status == OrderStatus::READY_FOR_PICKUP) {
            order->status = OrderStatus::COMPLETED;
        }
    } else if (order->deliveryMethod == Delivery::DELIVERY) {
        if (order->status == OrderStatus::PROCESSING) {
            order->status = OrderStatus::OUT_FOR_DELIVERY;
        } else if (order->status == OrderStatus::OUT_FOR_DELIVERY) {
            order->status = OrderStatus::COMPLETED;
        }
    } else {
        order->status = OrderStatus::COMPLETED;
    }

    return success("Order " + order->orderId + " updated to " + order->status + ".", Table::ORDERS);
}

Result returnRental(Database& db, const string& rentalId) {
    Rental* rental = nullptr;
    for (Rental& candidate : db.rentals) {
        if (candidate.rentalId == rentalId) {
            rental = &candidate;
            break;
        }
    }
    if (rental == nullptr) return failure("Rental not found.");
    if (!rental->returnDate.empty() || rental->status == RentalStatus::RETURNED) {
        return failure("This rental has already been returned.");
    }

    rental->returnDate = util::today();
    rental->status = RentalStatus::RETURNED;
    Game* game = findGame(db, rental->gameId);
    if (game != nullptr && game->format != Format::DIGITAL) {
        game->stock += 1;
        if (game->status != GameStatus::DELISTED) game->status = GameStatus::AVAILABLE;
    }
    return success("Rental " + rental->rentalId + " marked as returned.",
                   Table::RENTALS | Table::GAMES);
}

Result deactivateCustomer(Database& db, const string& userId) {
    User* customer = nullptr;
    for (User& user : db.users) {
        if (user.userId == userId && user.role == Role::USER) {
            customer = &user;
            break;
        }
    }
    if (customer == nullptr) return failure("Customer not found.");
    if (customer->status == AccountStatus::DEACTIVATED) {
        return failure("This account has already been deactivated.");
    }
    customer->status = AccountStatus::DEACTIVATED;
    return success("Account " + customer->userId + " deactivated.", Table::USERS);
}

Summary salesSummary(const Database& db) {
    Summary summary;
    summary.orders = static_cast<int>(db.orders.size());
    for (const OrderItem& item : db.orderItems) {
        if (item.mode == Mode::BUY) summary.sales += item.lineTotal;
        if (item.mode == Mode::RENT) summary.rentalIncome += item.lineTotal;
    }
    for (const Rental& rental : db.rentals) {
        if (!rental.returnDate.empty()) {
            ++summary.returnedRentals;
        } else if (rental.dueDate < util::today()) {
            ++summary.overdueRentals;
        } else {
            ++summary.activeRentals;
        }
    }
    return summary;
}

}
