#pragma once

#include <string>
#include <vector>

#include "models.h"

using namespace std;

namespace logic {

struct Result {
    bool ok = false;
    string message;
    vector<string> lines;
    int changed = Table::NONE;
};

struct Summary {
    int orders = 0;
    Cents sales = 0;
    Cents rentalIncome = 0;
    int activeRentals = 0;
    int overdueRentals = 0;
    int returnedRentals = 0;
};

string validateUsername(const Database& db, const string& value);
string validatePassword(const string& value);
string validateFullName(const string& value);
string validateEmail(const string& value);
string validateAddress(const string& value);

bool ownsDigitalGame(const Database& db, const User& user, const string& gameId);
bool hasOverdueRental(const Database& db, const string& userId);
string rentalStatus(const Rental& rental);
Cents cartItemTotal(const Database& db, const CartItem& item);

Result login(const Database& db, const string& username, const string& password, User*& out);
Result registerUser(Database& db, const string& username, const string& password,
                    const string& fullName, const string& email);
Result editProfile(Database& db, User& user, const string& fullName, const string& email);
Result topUp(Database& db, User& user, Cents amount);

Result addToCart(Database& db, User& user, const string& gameId, const string& mode,
                 int rentalDays, int quantity);
Result removeCartItem(Database& db, User& user, int index);
Result checkout(Database& db, User& user, const string& deliveryMethod, const string& address);

Result addToWishlist(Database& db, User& user, const string& gameId);
Result removeWishlist(Database& db, User& user, const string& gameId);
Result moveWishlistToCart(Database& db, User& user, const string& gameId, int quantity);

string validateGameTitle(const string& value);
Result addGame(Database& db, const string& title, const string& format, Cents price,
               bool isRentable, Cents fee3, Cents fee7, Cents fee14, int stock);
Result editGame(Database& db, const string& gameId, const string& title, Cents price,
                bool isRentable, Cents fee3, Cents fee7, Cents fee14);
Result delistGame(Database& db, const string& gameId);
Result restockGame(Database& db, const string& gameId, int copies);
Result updateOrderStatus(Database& db, const string& orderId);
Result returnRental(Database& db, const string& rentalId);
Result deactivateCustomer(Database& db, const string& userId);
Summary salesSummary(const Database& db);

}
