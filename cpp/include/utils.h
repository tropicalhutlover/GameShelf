#pragma once

#include <string>
#include <vector>

#include "models.h"

using namespace std;

namespace util {

string trim(const string& s);
bool hasControlChars(const string& s);
bool isAscii(const string& s);
string fit(const string& text, size_t width);
string padRight(const string& text, size_t width);

bool parseSignedInt(const string& s, int& out);
bool parseWholeInt(const string& s, int& out);
bool parseMoney(const string& s, Cents& out, bool allowNegative = false);
string formatAmount(Cents c);
string formatMoney(Cents c);

bool isValidEmail(const string& s);
bool isValidDate(const string& s);
string today();
string addDays(const string& date, int days);

string nextId(const string& prefix, const vector<string>& ids);
string idSuffix(const string& prefix, const string& id);

vector<string> splitCsvLine(const string& line);
string joinCsvLine(const vector<string>& fields);

string readLine(const string& prompt);
int readMenuChoice(int last);
bool readYesNoStrict(const string& prompt, bool& value);
bool readConfirm(const string& message);
void pressEnter();
void printHeading(const string& title);
void printTitle(const string& title);
void printLine(char c = '=', int width = 60);

}
