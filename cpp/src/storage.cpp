#include "storage.h"

#include <algorithm>
#include <filesystem>
#include <fstream>
#include <utility>
#include <vector>

#include "utils.h"

using namespace std;

namespace storage {

DataFileError::DataFileError(const string& message) : runtime_error(message) {}

namespace {

struct TableSpec {
    const char* name;
    const char* header;
    int columns;
};

const TableSpec SPECS[] = {
    {"users.csv", "user_id,username,password,full_name,email,role,wallet_balance,status", 8},
    {"games.csv", "game_id,title,format,price,is_rentable,rental_fee_3,rental_fee_7,rental_fee_14,stock,status", 10},
    {"cart.csv", "user_id,game_id,mode,rental_days,quantity", 5},
    {"wishlist.csv", "user_id,game_id", 2},
    {"orders.csv", "order_id,user_id,order_date,delivery_method,delivery_address,total,status", 7},
    {"order_items.csv", "order_id,game_id,mode,rental_days,quantity,line_total", 6},
    {"rentals.csv", "rental_id,order_id,user_id,game_id,start_date,due_date,return_date,status", 8},
    {"transactions.csv", "transaction_id,user_id,date,type,amount,balance_after,order_id", 7}
};

constexpr int TABLE_COUNT = static_cast<int>(sizeof(SPECS) / sizeof(SPECS[0]));
constexpr int TABLE_FLAGS[TABLE_COUNT] = {
    Table::USERS, Table::GAMES, Table::CART, Table::WISHLIST,
    Table::ORDERS, Table::ORDER_ITEMS, Table::RENTALS, Table::TRANSACTIONS
};

DataFileError missing(const string& path) {
    return DataFileError("Data file not found: " + path);
}

DataFileError damaged(const string& path, int line) {
    return DataFileError("Data file is damaged: " + path + " (line " + to_string(line) + ")");
}

DataFileError inaccessible(const string& path) {
    return DataFileError("Cannot access data file: " + path);
}

void require(bool condition, const string& path, int line) {
    if (!condition) throw damaged(path, line);
}

bool validId(const string& prefix, const string& id) {
    return !util::idSuffix(prefix, id).empty();
}

bool lowerHex64(const string& value) {
    if (value.size() != 64) return false;
    for (char c : value) {
        if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) return false;
    }
    return true;
}

bool validUsername(const string& value) {
    if (value.size() < 3 || value.size() > 20) return false;
    for (char c : value) {
        bool ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
                  (c >= '0' && c <= '9') || c == '_';
        if (!ok) return false;
    }
    return true;
}

bool validModeDays(const string& mode, int days) {
    if (mode == Mode::BUY) return days == 0;
    if (mode == Mode::RENT) return days == 3 || days == 7 || days == 14;
    return false;
}

const User* findUser(const Database& db, const string& id) {
    auto it = find_if(db.users.begin(), db.users.end(), [&](const User& u) { return u.userId == id; });
    return it == db.users.end() ? nullptr : &*it;
}

const Game* findGame(const Database& db, const string& id) {
    auto it = find_if(db.games.begin(), db.games.end(), [&](const Game& g) { return g.gameId == id; });
    return it == db.games.end() ? nullptr : &*it;
}

const Order* findOrder(const Database& db, const string& id) {
    auto it = find_if(db.orders.begin(), db.orders.end(), [&](const Order& o) { return o.orderId == id; });
    return it == db.orders.end() ? nullptr : &*it;
}

bool validOrderStatus(const Order& order) {
    if (order.deliveryMethod == Delivery::EMAIL) return order.status == OrderStatus::COMPLETED;
    if (order.deliveryMethod == Delivery::PICKUP) {
        return order.status == OrderStatus::PROCESSING ||
               order.status == OrderStatus::READY_FOR_PICKUP ||
               order.status == OrderStatus::COMPLETED;
    }
    if (order.deliveryMethod == Delivery::DELIVERY) {
        return order.status == OrderStatus::PROCESSING ||
               order.status == OrderStatus::OUT_FOR_DELIVERY ||
               order.status == OrderStatus::COMPLETED;
    }
    return false;
}

void parseUser(const vector<string>& f, Database& db, const string& path, int line) {
    User u;
    u.userId = f[0];
    u.username = f[1];
    u.passwordHash = f[2];
    u.fullName = f[3];
    u.email = f[4];
    u.role = f[5];
    require(util::parseMoney(f[6], u.walletBalance, true), path, line);
    u.status = f[7];

    require(validId("U", u.userId), path, line);
    require(validUsername(u.username), path, line);
    require(lowerHex64(u.passwordHash), path, line);
    require(!u.fullName.empty() && u.fullName.size() <= 40 && util::isAscii(u.fullName), path, line);
    require(!u.email.empty() && util::isValidEmail(u.email) && util::isAscii(u.email), path, line);
    require(u.role == Role::USER || u.role == Role::ADMIN, path, line);
    require(u.walletBalance >= 0, path, line);
    require(u.status == AccountStatus::ACTIVE || u.status == AccountStatus::DEACTIVATED, path, line);
    require(findUser(db, u.userId) == nullptr, path, line);
    require(none_of(db.users.begin(), db.users.end(),
                         [&](const User& other) { return other.username == u.username; }), path, line);
    db.users.push_back(u);
}

void parseGame(const vector<string>& f, Database& db, const string& path, int line) {
    Game g;
    g.gameId = f[0];
    g.title = f[1];
    g.format = f[2];
    require(util::parseMoney(f[3], g.price, true), path, line);
    require(f[4] == "true" || f[4] == "false", path, line);
    g.isRentable = f[4] == "true";
    require(util::parseMoney(f[5], g.rentalFee3, true), path, line);
    require(util::parseMoney(f[6], g.rentalFee7, true), path, line);
    require(util::parseMoney(f[7], g.rentalFee14, true), path, line);
    require(util::parseSignedInt(f[8], g.stock), path, line);
    g.status = f[9];

    require(validId("G", g.gameId), path, line);
    require(!g.title.empty() && g.title.size() <= 40 && util::isAscii(g.title), path, line);
    require(g.format == Format::DIGITAL || g.format == Format::PHYSICAL || g.format == Format::BOARD, path, line);
    require(g.price > 0, path, line);
    require(g.rentalFee3 >= 0 && g.rentalFee7 >= 0 && g.rentalFee14 >= 0, path, line);
    require(g.status == GameStatus::AVAILABLE || g.status == GameStatus::OUT_OF_STOCK ||
            g.status == GameStatus::DELISTED, path, line);
    require(findGame(db, g.gameId) == nullptr, path, line);

    if (g.format == Format::DIGITAL) {
        require(!g.isRentable, path, line);
        require(g.rentalFee3 == 0 && g.rentalFee7 == 0 && g.rentalFee14 == 0, path, line);
        require(g.stock == STOCK_NOT_TRACKED, path, line);
        require(g.status == GameStatus::AVAILABLE || g.status == GameStatus::DELISTED, path, line);
    } else {
        require(g.stock >= 0, path, line);
        if (g.isRentable) {
            require(g.rentalFee3 <= g.rentalFee7 && g.rentalFee7 <= g.rentalFee14, path, line);
        } else {
            require(g.rentalFee3 == 0 && g.rentalFee7 == 0 && g.rentalFee14 == 0, path, line);
        }
        if (g.status == GameStatus::OUT_OF_STOCK) require(g.stock == 0, path, line);
        if (g.status == GameStatus::AVAILABLE) require(g.stock > 0, path, line);
    }
    db.games.push_back(g);
}

void parseCart(const vector<string>& f, Database& db, const string& path, int line) {
    CartItem item;
    item.userId = f[0];
    item.gameId = f[1];
    item.mode = f[2];
    require(util::parseSignedInt(f[3], item.rentalDays), path, line);
    require(util::parseSignedInt(f[4], item.quantity), path, line);

    const User* user = findUser(db, item.userId);
    const Game* game = findGame(db, item.gameId);
    require(user != nullptr, path, line);
    require(game != nullptr, path, line);
    require(item.mode == Mode::BUY || item.mode == Mode::RENT, path, line);
    require(validModeDays(item.mode, item.rentalDays), path, line);
    require(item.quantity >= 1, path, line);
    if (game->format == Format::DIGITAL) {
        require(item.mode == Mode::BUY, path, line);
        require(item.quantity == 1, path, line);
    }
    db.cart.push_back(item);
}

void parseWishlist(const vector<string>& f, Database& db, const string& path, int line) {
    WishlistItem item;
    item.userId = f[0];
    item.gameId = f[1];
    require(findUser(db, item.userId) != nullptr, path, line);
    require(findGame(db, item.gameId) != nullptr, path, line);
    require(none_of(db.wishlist.begin(), db.wishlist.end(), [&](const WishlistItem& other) {
        return other.userId == item.userId && other.gameId == item.gameId;
    }), path, line);
    db.wishlist.push_back(item);
}

void parseOrder(const vector<string>& f, Database& db, const string& path, int line) {
    Order order;
    order.orderId = f[0];
    order.userId = f[1];
    order.orderDate = f[2];
    order.deliveryMethod = f[3];
    order.deliveryAddress = f[4];
    require(util::parseMoney(f[5], order.total, true), path, line);
    order.status = f[6];

    require(validId("O", order.orderId), path, line);
    require(findUser(db, order.userId) != nullptr, path, line);
    require(util::isValidDate(order.orderDate), path, line);
    require(order.deliveryMethod == Delivery::EMAIL || order.deliveryMethod == Delivery::PICKUP ||
            order.deliveryMethod == Delivery::DELIVERY, path, line);
    require(!order.deliveryAddress.empty() && util::isAscii(order.deliveryAddress), path, line);
    require(order.total >= 0, path, line);
    require(validOrderStatus(order), path, line);
    require(findOrder(db, order.orderId) == nullptr, path, line);
    db.orders.push_back(order);
}

void parseOrderItem(const vector<string>& f, Database& db, const string& path, int line) {
    OrderItem item;
    item.orderId = f[0];
    item.gameId = f[1];
    item.mode = f[2];
    require(util::parseSignedInt(f[3], item.rentalDays), path, line);
    require(util::parseSignedInt(f[4], item.quantity), path, line);
    require(util::parseMoney(f[5], item.lineTotal, true), path, line);

    require(findOrder(db, item.orderId) != nullptr, path, line);
    require(findGame(db, item.gameId) != nullptr, path, line);
    require(item.mode == Mode::BUY || item.mode == Mode::RENT, path, line);
    require(validModeDays(item.mode, item.rentalDays), path, line);
    require(item.quantity >= 1, path, line);
    require(item.lineTotal >= 0, path, line);
    db.orderItems.push_back(item);
}

void parseRental(const vector<string>& f, Database& db, const string& path, int line) {
    Rental rental;
    rental.rentalId = f[0];
    rental.orderId = f[1];
    rental.userId = f[2];
    rental.gameId = f[3];
    rental.startDate = f[4];
    rental.dueDate = f[5];
    rental.returnDate = f[6];
    rental.status = f[7];

    const Order* order = findOrder(db, rental.orderId);
    const User* user = findUser(db, rental.userId);
    require(validId("R", rental.rentalId), path, line);
    require(order != nullptr, path, line);
    require(user != nullptr, path, line);
    require(findGame(db, rental.gameId) != nullptr, path, line);
    require(util::isValidDate(rental.startDate), path, line);
    require(util::isValidDate(rental.dueDate), path, line);
    require(rental.returnDate.empty() || util::isValidDate(rental.returnDate), path, line);
    require(rental.status == RentalStatus::ACTIVE || rental.status == RentalStatus::OVERDUE ||
            rental.status == RentalStatus::RETURNED, path, line);
    require(order->userId == rental.userId, path, line);
    require(rental.dueDate >= rental.startDate, path, line);
    require(rental.returnDate.empty() || rental.returnDate >= rental.startDate, path, line);
    require(none_of(db.rentals.begin(), db.rentals.end(), [&](const Rental& other) {
        return other.rentalId == rental.rentalId;
    }), path, line);

    auto item = find_if(db.orderItems.begin(), db.orderItems.end(), [&](const OrderItem& oi) {
        return oi.orderId == rental.orderId && oi.gameId == rental.gameId && oi.mode == Mode::RENT;
    });
    require(item != db.orderItems.end(), path, line);
    if (item != db.orderItems.end()) {
        require(rental.dueDate == util::addDays(rental.startDate, item->rentalDays), path, line);
    }
    db.rentals.push_back(rental);
}

void parseTransaction(const vector<string>& f, Database& db, const string& path, int line) {
    Transaction tx;
    tx.transactionId = f[0];
    tx.userId = f[1];
    tx.date = f[2];
    tx.type = f[3];
    require(util::parseMoney(f[4], tx.amount, true), path, line);
    require(util::parseMoney(f[5], tx.balanceAfter, true), path, line);
    tx.orderId = f[6];

    require(validId("T", tx.transactionId), path, line);
    require(findUser(db, tx.userId) != nullptr, path, line);
    require(util::isValidDate(tx.date), path, line);
    require(tx.type == TxType::TOP_UP || tx.type == TxType::PURCHASE || tx.type == TxType::RENTAL, path, line);
    require(tx.amount > 0, path, line);
    require(tx.balanceAfter >= 0, path, line);
    require(!tx.orderId.empty(), path, line);
    require(tx.orderId == NA || findOrder(db, tx.orderId) != nullptr, path, line);
    require(none_of(db.transactions.begin(), db.transactions.end(), [&](const Transaction& other) {
        return other.transactionId == tx.transactionId;
    }), path, line);
    db.transactions.push_back(tx);
}

void parseRow(int table, const vector<string>& f, Database& db, const string& path, int line) {
    switch (table) {
        case 0: parseUser(f, db, path, line); break;
        case 1: parseGame(f, db, path, line); break;
        case 2: parseCart(f, db, path, line); break;
        case 3: parseWishlist(f, db, path, line); break;
        case 4: parseOrder(f, db, path, line); break;
        case 5: parseOrderItem(f, db, path, line); break;
        case 6: parseRental(f, db, path, line); break;
        case 7: parseTransaction(f, db, path, line); break;
    }
}

void writeCsv(const string& path, const string& header,
              const vector<vector<string>>& rows) {
    filesystem::path real(path);
    filesystem::path temp(path + ".tmp");
    filesystem::path backup(path + ".bak");
    error_code ec;

    bool hadOriginal = filesystem::exists(real, ec);
    if (hadOriginal) {
        filesystem::copy_file(real, backup, filesystem::copy_options::overwrite_existing, ec);
        if (ec) throw inaccessible(path);
    }

    ofstream out(temp, ios::binary | ios::trunc);
    if (!out) throw inaccessible(path);
    out << header << "\n";
    for (const auto& row : rows) out << util::joinCsvLine(row) << "\n";
    out.close();
    if (!out) {
        filesystem::remove(temp, ec);
        throw inaccessible(path);
    }

    if (filesystem::exists(real, ec)) filesystem::remove(real, ec);
    filesystem::rename(temp, real, ec);
    if (ec) {
        if (hadOriginal && filesystem::exists(backup, ec)) {
            filesystem::copy_file(backup, real, filesystem::copy_options::overwrite_existing, ec);
        }
        filesystem::remove(temp, ec);
        filesystem::remove(backup, ec);
        throw inaccessible(path);
    }
    filesystem::remove(backup, ec);
}

vector<vector<string>> userRows(const Database& db) {
    vector<vector<string>> rows;
    for (const User& u : db.users) {
        rows.push_back({u.userId, u.username, u.passwordHash, u.fullName, u.email, u.role,
                        util::formatAmount(u.walletBalance), u.status});
    }
    return rows;
}

vector<vector<string>> gameRows(const Database& db) {
    vector<vector<string>> rows;
    for (const Game& g : db.games) {
        rows.push_back({g.gameId, g.title, g.format, util::formatAmount(g.price),
                        g.isRentable ? "true" : "false", util::formatAmount(g.rentalFee3),
                        util::formatAmount(g.rentalFee7), util::formatAmount(g.rentalFee14),
                        to_string(g.stock), g.status});
    }
    return rows;
}

vector<vector<string>> cartRows(const Database& db) {
    vector<vector<string>> rows;
    for (const CartItem& item : db.cart) {
        rows.push_back({item.userId, item.gameId, item.mode, to_string(item.rentalDays),
                        to_string(item.quantity)});
    }
    return rows;
}

vector<vector<string>> wishlistRows(const Database& db) {
    vector<vector<string>> rows;
    for (const WishlistItem& item : db.wishlist) {
        rows.push_back({item.userId, item.gameId});
    }
    return rows;
}

vector<vector<string>> orderRows(const Database& db) {
    vector<vector<string>> rows;
    for (const Order& order : db.orders) {
        rows.push_back({order.orderId, order.userId, order.orderDate, order.deliveryMethod,
                        order.deliveryAddress, util::formatAmount(order.total), order.status});
    }
    return rows;
}

vector<vector<string>> orderItemRows(const Database& db) {
    vector<vector<string>> rows;
    for (const OrderItem& item : db.orderItems) {
        rows.push_back({item.orderId, item.gameId, item.mode, to_string(item.rentalDays),
                        to_string(item.quantity), util::formatAmount(item.lineTotal)});
    }
    return rows;
}

vector<vector<string>> rentalRows(const Database& db) {
    vector<vector<string>> rows;
    for (const Rental& rental : db.rentals) {
        rows.push_back({rental.rentalId, rental.orderId, rental.userId, rental.gameId,
                        rental.startDate, rental.dueDate, rental.returnDate, rental.status});
    }
    return rows;
}

vector<vector<string>> transactionRows(const Database& db) {
    vector<vector<string>> rows;
    for (const Transaction& tx : db.transactions) {
        rows.push_back({tx.transactionId, tx.userId, tx.date, tx.type, util::formatAmount(tx.amount),
                        util::formatAmount(tx.balanceAfter), tx.orderId});
    }
    return rows;
}

}

void load(Database& db) {
    Database loaded;
    for (int table = 0; table < TABLE_COUNT; ++table) {
        const TableSpec& spec = SPECS[table];
        string path = string("data/") + spec.name;
        ifstream in(path);
        if (!in) throw missing(path);
        string header;
        if (!getline(in, header)) throw damaged(path, 1);
        if (!header.empty() && header.back() == '\r') header.pop_back();
        if (header != spec.header) throw damaged(path, 1);

        int line = 1;
        string raw;
        while (getline(in, raw)) {
            ++line;
            vector<string> fields;
            try {
                fields = util::splitCsvLine(raw);
            } catch (...) {
                throw damaged(path, line);
            }
            require(fields.size() == static_cast<size_t>(spec.columns), path, line);
            parseRow(table, fields, loaded, path, line);
        }
        if (in.bad()) throw damaged(path, line + 1);
    }
    db = move(loaded);
}

void save(const Database& db, int tables) {
    if (tables == Table::NONE) return;
    for (int table = 0; table < TABLE_COUNT; ++table) {
        if ((tables & TABLE_FLAGS[table]) == 0) continue;
        const TableSpec& spec = SPECS[table];
        string path = string("data/") + spec.name;
        vector<vector<string>> rows;
        switch (table) {
            case 0: rows = userRows(db); break;
            case 1: rows = gameRows(db); break;
            case 2: rows = cartRows(db); break;
            case 3: rows = wishlistRows(db); break;
            case 4: rows = orderRows(db); break;
            case 5: rows = orderItemRows(db); break;
            case 6: rows = rentalRows(db); break;
            case 7: rows = transactionRows(db); break;
        }
        writeCsv(path, spec.header, rows);
    }
}

}
