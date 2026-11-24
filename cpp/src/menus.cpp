#include "menus.h"

#include <algorithm>
#include <iostream>
#include <string>
#include <vector>

#include "logic.h"
#include "storage.h"
#include "utils.h"

using namespace std;

namespace menus {

namespace {

struct App {
    Database& db;
    User* current = nullptr;
};

void printBanner() {
    cout << R"(============================================================
      ____                      ____  _          _  __
     / ___| __ _ _ __ ___   ___/ ___|| |__   ___| |/ _|
    | |  _ / _` | '_ ` _ \ / _ \___ \| '_ \ / _ \ | |_
    | |_| | (_| | | | | | |  __/___) | | | |  __/ |  _|
     \____|\__,_|_| |_| |_|\___|____/|_| |_|\___|_|_|

      [ DIGITAL  |  PHYSICAL  |  TABLETOP  SYSTEM ]
============================================================)" << "\n";
}

void printMenu(const vector<string>& items) {
    for (const string& item : items) cout << item << "\n";
}

string readValidated(const string& prompt, string (*validate)(const string&)) {
    while (true) {
        string value = util::readLine(prompt);
        string error = validate(value);
        if (error.empty()) return value;
        cout << error << "\n";
    }
}

int readWhole(const string& prompt, int minimum, const string& error) {
    while (true) {
        string value = util::readLine(prompt);
        int number = 0;
        if (util::parseWholeInt(value, number) && number >= minimum) return number;
        cout << error << "\n";
    }
}

Cents readMoney(const string& prompt, bool allowZero, const string& error) {
    while (true) {
        string value = util::readLine(prompt);
        Cents amount = 0;
        if (util::parseMoney(value, amount) && (allowZero || amount > 0)) return amount;
        cout << error << "\n";
    }
}

int readRentalPeriod() {
    while (true) {
        string value = util::readLine("Rental period (3, 7, or 14 days): ");
        int days = 0;
        if (util::parseWholeInt(value, days) && (days == 3 || days == 7 || days == 14)) return days;
        cout << "Rental period must be 3, 7, or 14 days.\n";
    }
}

int readItemNumber() {
    string value = util::readLine("Item number to remove: ");
    int number = 0;
    if (!util::parseWholeInt(value, number) || number < 1) return -1;
    return number;
}

void applyResult(App& app, const logic::Result& result, bool pause = false) {
    if (result.ok && result.changed != Table::NONE) storage::save(app.db, result.changed);
    if (!result.message.empty()) cout << result.message << "\n";
    for (const string& line : result.lines) cout << line << "\n";
    if (pause && result.ok) util::pressEnter();
}

Game* findGame(Database& db, const string& id) {
    auto it = find_if(db.games.begin(), db.games.end(), [&](const Game& g) { return g.gameId == id; });
    return it == db.games.end() ? nullptr : &*it;
}

string gameTitle(const Database& db, const string& id) {
    auto it = find_if(db.games.begin(), db.games.end(), [&](const Game& g) { return g.gameId == id; });
    return it == db.games.end() ? id : it->title;
}

vector<const Game*> visibleGames(const Database& db) {
    vector<const Game*> games;
    for (const Game& game : db.games) {
        if (game.status != GameStatus::DELISTED) games.push_back(&game);
    }
    return games;
}

vector<const CartItem*> cartItemsFor(const Database& db, const string& userId) {
    vector<const CartItem*> items;
    for (const CartItem& item : db.cart) {
        if (item.userId == userId) items.push_back(&item);
    }
    return items;
}

vector<const WishlistItem*> wishlistFor(const Database& db, const string& userId) {
    vector<const WishlistItem*> items;
    for (const WishlistItem& item : db.wishlist) {
        if (item.userId == userId) {
            Game* game = findGame(const_cast<Database&>(db), item.gameId);
            if (game != nullptr && game->status != GameStatus::DELISTED) items.push_back(&item);
        }
    }
    return items;
}

vector<const Rental*> rentalsFor(const Database& db, const string& userId) {
    vector<const Rental*> rentals;
    for (const Rental& rental : db.rentals) {
        if (rental.userId == userId) rentals.push_back(&rental);
    }
    return rentals;
}

vector<const Order*> ordersFor(const Database& db, const string& userId) {
    vector<const Order*> orders;
    for (const Order& order : db.orders) {
        if (order.userId == userId) orders.push_back(&order);
    }
    return orders;
}

string cartType(const CartItem& item) {
    if (item.mode == Mode::BUY) return "Buy";
    return "Rent " + to_string(item.rentalDays) + " days";
}

void printGamesTable(const vector<const Game*>& games) {
    cout << util::fit("ID", 6) << util::fit("Title", 32) << util::fit("Format", 10) <<
                 util::fit("Price", 14) << "Status\n";
    for (const Game* game : games) {
        cout << util::fit(game->gameId, 6) << util::fit(game->title, 32) <<
                     util::fit(game->format, 10) << util::fit(util::formatMoney(game->price), 14) <<
                     game->status << "\n";
    }
}

void printGameDetails(const Game& game) {
    cout << game.gameId << "  " << game.title << "\n";
    cout << "Format : " << game.format << "\n";
    cout << "Price  : " << util::formatMoney(game.price) << "\n";
    if (game.format == Format::DIGITAL || !game.isRentable) {
        cout << "Rent   : Not rentable\n";
    } else {
        cout << "Rent   : 3 days " << util::formatMoney(game.rentalFee3) << " | 7 days " <<
                     util::formatMoney(game.rentalFee7) << " | 14 days " <<
                     util::formatMoney(game.rentalFee14) << "\n";
    }
    if (game.format == Format::DIGITAL) {
        cout << "Stock  : Digital (unlimited)\n";
    } else {
        cout << "Stock  : " << game.stock << " available\n";
    }
    cout << "Status : " << game.status << "\n";
}

int startMenu() {
    printMenu({"1. Login", "2. Register", "0. Exit"});
    return util::readMenuChoice(2);
}

void registerFlow(App& app) {
    string username = "";
    while (true) {
        username = util::readLine("Username: ");
        string error = logic::validateUsername(app.db, username);
        if (error.empty()) break;
        cout << error << "\n";
    }
    string password = readValidated("Password: ", logic::validatePassword);
    string fullName = readValidated("Full name: ", logic::validateFullName);
    string email = readValidated("Email: ", logic::validateEmail);
    applyResult(app, logic::registerUser(app.db, username, password, fullName, email), true);
}

bool loginFlow(App& app) {
    string username = util::readLine("Username: ");
    string password = util::readLine("Password: ");
    User* user = nullptr;
    logic::Result result = logic::login(app.db, username, password, user);
    applyResult(app, result);
    if (!result.ok) return false;
    app.current = user;
    return true;
}

bool addToCartFlow(App& app, Game& game, const string& mode) {
    int quantity = 1;
    int days = 0;
    if (game.format != Format::DIGITAL) {
        quantity = readWhole("Quantity: ", 1, "Invalid quantity. Enter a whole number of 1 or more.");
        if (mode == Mode::RENT) days = readRentalPeriod();
    }
    logic::Result result = logic::addToCart(app.db, *app.current, game.gameId, mode, days, quantity);
    if (result.ok) {
        applyResult(app, result, true);
        return true;
    }
    applyResult(app, result);
    return false;
}

void gameDetails(App& app, Game& game) {
    while (true) {
        printGameDetails(game);
        printMenu({"1. Buy", "2. Rent", "3. Add to wishlist", "0. Back"});
        int choice = util::readMenuChoice(3);
        if (choice == 0) return;
        if (choice == 1 || choice == 2) {
            if (addToCartFlow(app, game, choice == 1 ? Mode::BUY : Mode::RENT)) return;
            continue;
        }
        logic::Result result = logic::addToWishlist(app.db, *app.current, game.gameId);
        if (result.ok) {
            applyResult(app, result, true);
            return;
        }
        applyResult(app, result);
    }
}

void browseGames(App& app) {
    util::printTitle("BROWSE GAMES");
    vector<const Game*> games = visibleGames(app.db);
    printGamesTable(games);
    string id = util::readLine("Enter a game ID to view details (0 to go back): ");
    if (id == "0") return;
    Game* game = findGame(app.db, id);
    if (game == nullptr || game->status == GameStatus::DELISTED) {
        cout << "Game not found.\n";
        return;
    }
    gameDetails(app, *game);
}

bool checkoutScreen(App& app) {
    vector<const CartItem*> items = cartItemsFor(app.db, app.current->userId);
    if (items.empty()) {
        cout << "Your cart is empty.\n";
        util::pressEnter();
        return false;
    }

    bool hasPhysical = false;
    for (const CartItem* item : items) {
        Game* game = findGame(app.db, item->gameId);
        if (game != nullptr && game->format != Format::DIGITAL) hasPhysical = true;
    }

    string method = Delivery::EMAIL;
    string address = NA;
    if (hasPhysical) {
        cout << "Delivery method:\n";
        printMenu({"1. Pick-up", "2. Delivery", "0. Cancel"});
        int choice = util::readMenuChoice(2);
        if (choice == 0) {
            cout << "Checkout cancelled.\n";
            return false;
        }
        method = choice == 1 ? Delivery::PICKUP : Delivery::DELIVERY;
        if (choice == 2) {
            while (true) {
                address = util::readLine("Delivery address: ");
                string error = logic::validateAddress(address);
                if (error.empty()) break;
                cout << error << "\n";
            }
        }
    }

    Cents total = 0;
    for (const CartItem* item : items) total += logic::cartItemTotal(app.db, *item);
    cout << "Total to pay: " << util::formatMoney(total) << " (wallet balance: " <<
                 util::formatMoney(app.current->walletBalance) << ")\n";
    if (!util::readConfirm("Confirm payment? (y/n) ")) {
        cout << "Checkout cancelled.\n";
        return false;
    }

    logic::Result result = logic::checkout(app.db, *app.current, method, address);
    applyResult(app, result, true);
    return result.ok;
}

void cartScreen(App& app) {
    while (true) {
        vector<const CartItem*> items = cartItemsFor(app.db, app.current->userId);
        if (items.empty()) {
            cout << "Your cart is empty.\n";
            util::pressEnter();
            return;
        }

        util::printTitle("MY CART");
        cout << util::fit("#", 3) << util::fit("Game", 27) << util::fit("Type", 14) <<
                     util::fit("Qty", 5) << "Amount\n";
        Cents subtotal = 0;
        for (size_t i = 0; i < items.size(); ++i) {
            Cents amount = logic::cartItemTotal(app.db, *items[i]);
            subtotal += amount;
            cout << util::fit(to_string(i + 1), 3) <<
                         util::fit(gameTitle(app.db, items[i]->gameId), 27) <<
                         util::fit(cartType(*items[i]), 14) <<
                         util::fit(to_string(items[i]->quantity), 5) <<
                         util::formatMoney(amount) << "\n";
        }
        cout << "Subtotal: " << util::formatMoney(subtotal) << "\n";
        cout << "Total   : " << util::formatMoney(subtotal) << "\n";
        printMenu({"1. Remove an item", "2. Checkout", "0. Back"});

        int choice = util::readMenuChoice(2);
        if (choice == 0) return;
        if (choice == 1) {
            int number = readItemNumber();
            applyResult(app, logic::removeCartItem(app.db, *app.current, number));
            continue;
        }
        if (checkoutScreen(app)) return;
    }
}

void wishlistScreen(App& app) {
    while (true) {
        vector<const WishlistItem*> items = wishlistFor(app.db, app.current->userId);
        if (items.empty()) {
            cout << "Your wishlist is empty.\n";
            util::pressEnter();
            return;
        }

        util::printTitle("MY WISHLIST");
        cout << util::fit("#", 3) << util::fit("Game", 27) << util::fit("Format", 10) << "Price\n";
        for (size_t i = 0; i < items.size(); ++i) {
            Game* game = findGame(app.db, items[i]->gameId);
            if (game == nullptr) continue;
            cout << util::fit(to_string(i + 1), 3) << util::fit(game->title, 27) <<
                         util::fit(game->format, 10) << util::formatMoney(game->price) << "\n";
        }
        printMenu({"1. Remove an item", "2. Move an item to cart", "0. Back"});

        int choice = util::readMenuChoice(2);
        if (choice == 0) return;
        string input = util::readLine("Item number to remove: ");
        int parsed = 0;
        if (!util::parseWholeInt(input, parsed) || parsed < 1 || parsed > static_cast<int>(items.size())) {
            cout << "Invalid item number.\n";
            continue;
        }
        const WishlistItem* selected = items[parsed - 1];
        Game* game = findGame(app.db, selected->gameId);
        if (choice == 1) {
            applyResult(app, logic::removeWishlist(app.db, *app.current, selected->gameId));
            continue;
        }
        int quantity = 1;
        if (game != nullptr && game->format != Format::DIGITAL) {
            quantity = readWhole("Quantity: ", 1, "Invalid quantity. Enter a whole number of 1 or more.");
        }
        applyResult(app, logic::moveWishlistToCart(app.db, *app.current, selected->gameId, quantity), true);
    }
}

void walletScreen(App& app) {
    while (true) {
        util::printTitle("MY WALLET");
        cout << "Balance: " << util::formatMoney(app.current->walletBalance) << "\n";
        printMenu({"1. Add funds", "2. Transaction history", "0. Back"});
        int choice = util::readMenuChoice(2);
        if (choice == 0) return;

        if (choice == 1) {
            Cents amount = readMoney("Amount to add: ", false,
                                     "Invalid amount. Enter a number greater than 0.");
            applyResult(app, logic::topUp(app.db, *app.current, amount), true);
            continue;
        }

        vector<const Transaction*> transactions;
        for (const Transaction& tx : app.db.transactions) {
            if (tx.userId == app.current->userId) transactions.push_back(&tx);
        }
        if (transactions.empty()) {
            cout << "No transactions yet.\n";
            util::pressEnter();
            return;
        }
        util::printTitle("TRANSACTION HISTORY");
        cout << util::fit("Date", 12) << util::fit("Type", 10) << util::fit("Amount", 14) <<
                     util::fit("Balance", 14) << "Order\n";
        for (const Transaction* tx : transactions) {
            cout << util::fit(tx->date, 12) << util::fit(tx->type, 10) <<
                         util::fit(util::formatMoney(tx->amount), 14) <<
                         util::fit(util::formatMoney(tx->balanceAfter), 14) << tx->orderId << "\n";
        }
        util::pressEnter();
    }
}

void libraryScreen(App& app) {
    struct Entry {
        string gameId;
        string date;
    };
    vector<Entry> entries;
    for (const Order& order : app.db.orders) {
        if (order.userId != app.current->userId) continue;
        for (const OrderItem& item : app.db.orderItems) {
            if (item.orderId != order.orderId || item.mode != Mode::BUY) continue;
            Game* game = findGame(app.db, item.gameId);
            if (game != nullptr && game->format == Format::DIGITAL) {
                entries.push_back({item.gameId, order.orderDate});
            }
        }
    }
    util::printTitle("MY LIBRARY");
    if (entries.empty()) {
        cout << "You do not own any digital games yet.\n";
        util::pressEnter();
        return;
    }
    cout << util::fit("ID", 6) << util::fit("Title", 32) << "Purchased\n";
    for (const Entry& entry : entries) {
        cout << util::fit(entry.gameId, 6) << util::fit(gameTitle(app.db, entry.gameId), 32) <<
                     entry.date << "\n";
    }
    util::pressEnter();
}

void rentalsScreenFor(App& app, const string& userId, const string& title) {
    vector<const Rental*> rentals = rentalsFor(app.db, userId);
    util::printTitle(title);
    if (rentals.empty()) {
        cout << (userId == (app.current == nullptr ? "" : app.current->userId)
                          ? "You have no rentals." : "This customer has no rentals.") << "\n";
        util::pressEnter();
        return;
    }
    cout << util::fit("ID", 6) << util::fit("Game", 26) << util::fit("Rented", 12) <<
                 util::fit("Due", 12) << util::fit("Returned", 12) << "Status\n";
    for (const Rental* rental : rentals) {
        cout << util::fit(rental->rentalId, 6) << util::fit(gameTitle(app.db, rental->gameId), 26) <<
                     util::fit(rental->startDate, 12) << util::fit(rental->dueDate, 12) <<
                     util::fit(rental->returnDate.empty() ? "-" : rental->returnDate, 12) <<
                     logic::rentalStatus(*rental) << "\n";
    }
    util::pressEnter();
}

void rentalsScreen(App& app) {
    rentalsScreenFor(app, app.current->userId, "MY RENTALS");
}

void orderHistoryScreen(App& app) {
    vector<const Order*> orders = ordersFor(app.db, app.current->userId);
    util::printTitle("ORDER HISTORY");
    if (orders.empty()) {
        cout << "You have no orders yet.\n";
        util::pressEnter();
        return;
    }
    cout << util::fit("ID", 6) << util::fit("Date", 12) << util::fit("Method", 11) <<
                 util::fit("Total", 14) << "Status\n";
    for (const Order* order : orders) {
        cout << util::fit(order->orderId, 6) << util::fit(order->orderDate, 12) <<
                     util::fit(order->deliveryMethod, 11) << util::fit(util::formatMoney(order->total), 14) <<
                     order->status << "\n";
    }
    string id = util::readLine("Enter an order ID to view its items (0 to go back): ");
    if (id == "0") return;
    const Order* selected = nullptr;
    for (const Order* order : orders) {
        if (order->orderId == id) selected = order;
    }
    if (selected == nullptr) {
        cout << "Order not found.\n";
        util::pressEnter();
        return;
    }
    util::printTitle("ORDER " + selected->orderId);
    cout << util::fit("Game", 32) << util::fit("Mode", 8) << util::fit("Days", 6) <<
                 util::fit("Qty", 5) << "Line total\n";
    for (const OrderItem& item : app.db.orderItems) {
        if (item.orderId != selected->orderId) continue;
        cout << util::fit(gameTitle(app.db, item.gameId), 32) << util::fit(item.mode, 8) <<
                     util::fit(to_string(item.rentalDays), 6) <<
                     util::fit(to_string(item.quantity), 5) <<
                     util::formatMoney(item.lineTotal) << "\n";
    }
    util::pressEnter();
}

void profileScreen(App& app) {
    while (true) {
        util::printTitle("MY PROFILE");
        cout << "Username : " << app.current->username << "\n";
        cout << "Full name: " << app.current->fullName << "\n";
        cout << "Email    : " << app.current->email << "\n";
        printMenu({"1. Edit full name", "2. Edit email", "0. Back"});
        int choice = util::readMenuChoice(2);
        if (choice == 0) return;
        if (choice == 1) {
            string fullName = readValidated("Full name: ", logic::validateFullName);
            applyResult(app, logic::editProfile(app.db, *app.current, fullName, app.current->email), true);
        } else {
            string email = readValidated("Email: ", logic::validateEmail);
            applyResult(app, logic::editProfile(app.db, *app.current, app.current->fullName, email), true);
        }
    }
}

void printAllGamesTable(const Database& db) {
    cout << util::fit("ID", 6) << util::fit("Title", 32) << util::fit("Format", 10) <<
                 util::fit("Price", 14) << util::fit("Stock", 8) << "Status\n";
    for (const Game& game : db.games) {
        string stock = game.format == Format::DIGITAL ? "-" : to_string(game.stock);
        cout << util::fit(game.gameId, 6) << util::fit(game.title, 32) <<
                     util::fit(game.format, 10) << util::fit(util::formatMoney(game.price), 14) <<
                     util::fit(stock, 8) << game.status << "\n";
    }
}

string readGameTitle() {
    while (true) {
        string title = util::readLine("Title: ");
        string error = logic::validateGameTitle(title);
        if (error.empty()) return title;
        cout << error << "\n";
    }
}

Cents readRentalFee(const string& prompt) {
    return readMoney(prompt, true, "Rental fees must be 0 or more.");
}

void manageGamesScreen(App& app) {
    while (true) {
        util::printTitle("MANAGE GAMES");
        printMenu({"1. View all games", "2. Add a game", "3. Edit a game",
                   "4. Delist a game", "0. Back"});
        int choice = util::readMenuChoice(4);
        if (choice == 0) return;

        if (choice == 1) {
            util::printTitle("ALL GAMES");
            printAllGamesTable(app.db);
            util::pressEnter();
            continue;
        }

        if (choice == 2) {
            string title = readGameTitle();
            string format;
            int formatChoice = 0;
            while (true) {
                string input = util::readLine("Format (1=Digital, 2=Physical, 3=Board): ");
                if (util::parseWholeInt(input, formatChoice) &&
                    formatChoice >= 1 && formatChoice <= 3) break;
                cout << "Invalid choice. Enter a number from 1 to 3.\n";
            }
            if (formatChoice == 1) format = Format::DIGITAL;
            else if (formatChoice == 2) format = Format::PHYSICAL;
            else format = Format::BOARD;

            Cents price = readMoney("Price: ", false, "Price must be greater than 0.");
            bool rentable = false;
            Cents fee3 = 0, fee7 = 0, fee14 = 0;
            int stock = STOCK_NOT_TRACKED;

            if (format != Format::DIGITAL) {
                bool answer = false;
                util::readYesNoStrict("Rentable? (y/n) ", answer);
                rentable = answer;
                if (rentable) {
                    fee3 = readRentalFee("Rental fee for 3 days: ");
                    fee7 = readRentalFee("Rental fee for 7 days: ");
                    fee14 = readRentalFee("Rental fee for 14 days: ");
                }
                stock = readWhole("Starting stock: ", 0,
                                  "Stock must be a whole number of 0 or more.");
            }

            applyResult(app, logic::addGame(app.db, title, format, price, rentable,
                                            fee3, fee7, fee14, stock), true);
            continue;
        }

        if (choice == 3) {
            string gameId = util::readLine("Game ID: ");
            Game* game = findGame(app.db, gameId);
            if (game == nullptr) {
                cout << "Game not found.\n";
                continue;
            }

            string title = readGameTitle();
            Cents price = readMoney("Price: ", false, "Price must be greater than 0.");
            bool rentable = false;
            Cents fee3 = 0, fee7 = 0, fee14 = 0;

            if (game->format != Format::DIGITAL) {
                util::readYesNoStrict("Rentable? (y/n) ", rentable);
                if (rentable) {
                    fee3 = readRentalFee("Rental fee for 3 days: ");
                    fee7 = readRentalFee("Rental fee for 7 days: ");
                    fee14 = readRentalFee("Rental fee for 14 days: ");
                }
            }

            applyResult(app, logic::editGame(app.db, gameId, title, price, rentable,
                                             fee3, fee7, fee14), true);
            continue;
        }

        string gameId = util::readLine("Game ID: ");
        Game* game = findGame(app.db, gameId);
        if (game == nullptr) {
            cout << "Game not found.\n";
            continue;
        }
        if (game->status == GameStatus::DELISTED) {
            cout << "Game is already delisted.\n";
            continue;
        }
        bool confirm = false;
        util::readYesNoStrict("Delist " + game->title + "? (y/n) ", confirm);
        if (confirm) applyResult(app, logic::delistGame(app.db, gameId), true);
    }
}

void restockScreen(App& app) {
    string gameId = util::readLine("Game ID: ");
    Game* game = findGame(app.db, gameId);
    if (game == nullptr) {
        cout << "Game not found.\n";
        return;
    }
    if (game->format == Format::DIGITAL) {
        cout << "Digital games do not use stock.\n";
        return;
    }
    if (game->status == GameStatus::DELISTED) {
        cout << "Delisted games cannot be restocked.\n";
        return;
    }
    int copies = readWhole("Copies to add: ", 1,
                           "Copies must be a whole number of 1 or more.");
    applyResult(app, logic::restockGame(app.db, gameId, copies), true);
}

void updateOrderStatusScreen(App& app) {
    vector<const Order*> orders;
    for (const Order& order : app.db.orders) {
        if (order.status != OrderStatus::COMPLETED) orders.push_back(&order);
    }
    if (orders.empty()) {
        cout << "No orders need updating.\n";
        util::pressEnter();
        return;
    }

    util::printTitle("UPDATE ORDER STATUS");
    cout << util::fit("ID", 6) << util::fit("Date", 12) << util::fit("Customer", 12) <<
                 util::fit("Method", 11) << "Status\n";
    for (const Order* order : orders) {
        string username = "unknown";
        for (const User& user : app.db.users) {
            if (user.userId == order->userId) {
                username = user.username;
                break;
            }
        }
        cout << util::fit(order->orderId, 6) << util::fit(order->orderDate, 12) <<
                     util::fit(username, 12) << util::fit(order->deliveryMethod, 11) <<
                     order->status << "\n";
    }

    string orderId = util::readLine("Order ID (0 to go back): ");
    if (orderId == "0") return;
    Order* order = nullptr;
    for (Order& candidate : app.db.orders) {
        if (candidate.orderId == orderId && candidate.status != OrderStatus::COMPLETED) {
            order = &candidate;
            break;
        }
    }
    if (order == nullptr) {
        cout << "Order not found or already completed.\n";
        return;
    }

    string nextStatus;
    if (order->deliveryMethod == Delivery::PICKUP) {
        nextStatus = order->status == OrderStatus::PROCESSING
                         ? OrderStatus::READY_FOR_PICKUP
                         : OrderStatus::COMPLETED;
    } else if (order->deliveryMethod == Delivery::DELIVERY) {
        nextStatus = order->status == OrderStatus::PROCESSING
                         ? OrderStatus::OUT_FOR_DELIVERY
                         : OrderStatus::COMPLETED;
    } else {
        nextStatus = OrderStatus::COMPLETED;
    }

    bool confirm = false;
    util::readYesNoStrict("Mark order " + orderId + " as '" + nextStatus + "'? (y/n) ", confirm);
    if (confirm) applyResult(app, logic::updateOrderStatus(app.db, orderId), true);
}

void rentalManagementScreen(App& app) {
    while (true) {
        util::printTitle("RENTAL MANAGEMENT");
        printMenu({"1. View active and overdue rentals",
                   "2. Mark a rental as returned", "0. Back"});
        int choice = util::readMenuChoice(2);
        if (choice == 0) return;

        if (choice == 1) {
            util::printTitle("ACTIVE AND OVERDUE RENTALS");
            bool found = false;
            cout << util::fit("ID", 6) << util::fit("Customer", 12) <<
                         util::fit("Game", 20) << util::fit("Due", 12) << "Status\n";
            for (const Rental& rental : app.db.rentals) {
                if (!rental.returnDate.empty()) continue;
                found = true;
                string username = "unknown";
                for (const User& user : app.db.users) {
                    if (user.userId == rental.userId) {
                        username = user.username;
                        break;
                    }
                }
                cout << util::fit(rental.rentalId, 6) << util::fit(username, 12) <<
                             util::fit(gameTitle(app.db, rental.gameId), 20) <<
                             util::fit(rental.dueDate, 12) << logic::rentalStatus(rental) << "\n";
            }
            if (!found) cout << "No active or overdue rentals.\n";
            util::pressEnter();
            continue;
        }

        string rentalId = util::readLine("Rental ID: ");
        const Rental* rental = nullptr;
        for (const Rental& candidate : app.db.rentals) {
            if (candidate.rentalId == rentalId) {
                rental = &candidate;
                break;
            }
        }
        if (rental == nullptr) {
            cout << "Rental not found.\n";
            continue;
        }
        if (!rental->returnDate.empty()) {
            cout << "This rental has already been returned.\n";
            continue;
        }
        bool confirm = false;
        util::readYesNoStrict("Mark rental " + rentalId + " as returned? (y/n) ", confirm);
        if (confirm) applyResult(app, logic::returnRental(app.db, rentalId), true);
    }
}

void manageCustomersScreen(App& app) {
    while (true) {
        util::printTitle("MANAGE CUSTOMERS");
        printMenu({"1. View customers", "2. View a customer's rentals",
                   "3. Deactivate a customer", "0. Back"});
        int choice = util::readMenuChoice(3);
        if (choice == 0) return;

        if (choice == 1) {
            util::printTitle("CUSTOMERS");
            cout << util::fit("ID", 6) << util::fit("Username", 12) <<
                         util::fit("Full name", 22) << util::fit("Wallet", 14) << "Status\n";
            for (const User& user : app.db.users) {
                if (user.role == Role::ADMIN) continue;
                cout << util::fit(user.userId, 6) << util::fit(user.username, 12) <<
                             util::fit(user.fullName, 22) << util::fit(util::formatMoney(user.walletBalance), 14) <<
                             user.status << "\n";
            }
            util::pressEnter();
            continue;
        }

        if (choice == 2) {
            string userId = util::readLine("Customer ID: ");
            User* customer = nullptr;
            for (User& user : app.db.users) {
                if (user.userId == userId && user.role == Role::USER) {
                    customer = &user;
                    break;
                }
            }
            if (customer == nullptr) {
                cout << "Customer not found.\n";
                continue;
            }
            rentalsScreenFor(app, customer->userId, "CUSTOMER RENTALS");
            continue;
        }

        string userId = util::readLine("Customer ID: ");
        User* customer = nullptr;
        for (User& user : app.db.users) {
            if (user.userId == userId && user.role == Role::USER) {
                customer = &user;
                break;
            }
        }
        if (customer == nullptr) {
            cout << "Customer not found.\n";
            continue;
        }
        if (customer->status == AccountStatus::DEACTIVATED) {
            cout << "This account is already deactivated.\n";
            continue;
        }
        bool confirm = false;
        util::readYesNoStrict("Deactivate " + customer->username + "? (y/n) ", confirm);
        if (confirm) applyResult(app, logic::deactivateCustomer(app.db, userId), true);
    }
}

void salesSummaryScreen(const App& app) {
    logic::Summary summary = logic::salesSummary(app.db);
    util::printTitle("SALES AND RENTAL SUMMARY");
    cout << "Orders placed          : " << summary.orders << "\n";
    cout << "Sales (purchases)      : " << util::formatMoney(summary.sales) << "\n";
    cout << "Rental income          : " << util::formatMoney(summary.rentalIncome) << "\n";
    cout << "Total income           : " << util::formatMoney(summary.sales + summary.rentalIncome) << "\n";
    cout << "Active rentals         : " << summary.activeRentals << "\n";
    cout << "Overdue rentals        : " << summary.overdueRentals << "\n";
    cout << "Returned rentals       : " << summary.returnedRentals << "\n";
    util::pressEnter();
}

void adminMenu(App& app) {
    while (app.current != nullptr) {
        util::printHeading("ADMIN MENU");
        printMenu({"1. Manage Games", "2. Restock", "3. Update Order Status",
                   "4. Rental Management", "5. Manage Customers",
                   "6. Sales and Rental Summary", "0. Logout"});
        int choice = util::readMenuChoice(6);
        switch (choice) {
            case 0: app.current = nullptr; break;
            case 1: manageGamesScreen(app); break;
            case 2: restockScreen(app); break;
            case 3: updateOrderStatusScreen(app); break;
            case 4: rentalManagementScreen(app); break;
            case 5: manageCustomersScreen(app); break;
            case 6: salesSummaryScreen(app); break;
        }
    }
}

void customerMenu(App& app) {
    while (app.current != nullptr) {
        util::printHeading("CUSTOMER MENU");
        printMenu({"1. Browse Games", "2. My Cart", "3. My Wishlist", "4. My Wallet",
                   "5. My Library", "6. My Rentals", "7. Order History", "8. My Profile",
                   "0. Logout"});
        int choice = util::readMenuChoice(8);
        switch (choice) {
            case 0: app.current = nullptr; break;
            case 1: browseGames(app); break;
            case 2: cartScreen(app); break;
            case 3: wishlistScreen(app); break;
            case 4: walletScreen(app); break;
            case 5: libraryScreen(app); break;
            case 6: rentalsScreen(app); break;
            case 7: orderHistoryScreen(app); break;
            case 8: profileScreen(app); break;
        }
    }
}

}

void run(Database& db) {
    App app{db, nullptr};
    printBanner();
    while (true) {
        int choice = startMenu();
        if (choice == 0) {
            cout << "Goodbye!\n";
            return;
        }
        if (choice == 1) {
            if (!loginFlow(app)) continue;
            if (app.current->role == Role::ADMIN) adminMenu(app);
            else customerMenu(app);
            app.current = nullptr;
        } else {
            registerFlow(app);
        }
    }
}

}
