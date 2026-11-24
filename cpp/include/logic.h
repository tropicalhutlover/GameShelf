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

}
