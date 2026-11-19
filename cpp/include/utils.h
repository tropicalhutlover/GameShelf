#pragma once
#include <string>
#include <vector>
#include "models.h"

namespace util {

// text
std::string trim(const std::string& s);                      // removes spaces, tabs, \r, \n at both ends
bool hasControlChars(const std::string& s);                  // true if any character is below ASCII 32 or is 127
std::string fit(const std::string& text, size_t width);      // pad to width; if longer, cut to width-3 + "..."
std::string padRight(const std::string& text, size_t width); // pad only, never cuts
bool parseInt(const std::string& s, int& out);               // whole numbers only, optional leading '-'
bool isValidEmail(const std::string& s);                     // must contain '@' and '.'

// splitCsvLine throws std::runtime_error if the line is malformed (storage turns that
// into "Data file is damaged: <path> (line <n>)").
std::vector<std::string> splitCsvLine(const std::string& line);
std::string joinCsvLine(const std::vector<std::string>& fields);

// money
bool parseMoney(const std::string& s, Cents& out);   // "2500", "2500.5", "2500.00" -> centavos. No sign, max 2 decimals.
std::string formatAmount(Cents c);                   // "2500.00"      (CSV format)
std::string formatMoney(Cents c);                    // "PHP 2500.00"  (screen format)

// dates (YYYY-MM-DD strings; they compare correctly with < and >)
bool isValidDate(const std::string& s);
std::string today();                                 // GAME_STORE_TODAY if set and valid, else the system date
std::string addDays(const std::string& date, int days);

// console input
std::string readLine(const std::string& prompt);     // re-asks on control characters; exits cleanly on end of input
int readMenuChoice(int last);                        // prints "> ", validates 0..last, with the spec's messages
void pressEnter();                                   // "Press Enter to continue..."
void printHeading(const std::string& title);         // 60 '=' / "  TITLE" / 60 '='
void printLine(char c = '=', int width = 60);

} 