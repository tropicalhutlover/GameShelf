#include "utils.h"

#include <cstdlib>
#include <ctime>
#include <iostream>
#include <stdexcept>

namespace util {

// text
std::string trim(const std::string& s) {
    const char* ws = " \t\r\n";
    size_t start = s.find_first_not_of(ws);
    if (start == std::string::npos) return "";
    size_t end = s.find_last_not_of(ws);
    return s.substr(start, end - start + 1);
}

bool hasControlChars(const std::string& s) {
    for (unsigned char c : s) {
        if (c < 32 || c == 127) return true;
    }
    return false;
}

std::string padRight(const std::string& text, size_t width) {
    if (text.size() >= width) return text;
    return text + std::string(width - text.size(), ' ');
}

std::string fit(const std::string& text, size_t width) {
    if (text.size() > width) return text.substr(0, width - 3) + "...";
    return padRight(text, width);
}

bool parseInt(const std::string& s, int& out) {
    if (s.empty() || s.size() > 10) return false;
    size_t i = 0;
    bool negative = false;
    if (s[0] == '-') { negative = true; i = 1; }
    if (i >= s.size()) return false;
    long long value = 0;
    for (; i < s.size(); ++i) {
        if (s[i] < '0' || s[i] > '9') return false;
        value = value * 10 + (s[i] - '0');
    }
    if (negative) value = -value;
    if (value > 2147483647LL || value < -2147483647LL) return false;
    out = static_cast<int>(value);
    return true;
}

bool isValidEmail(const std::string& s) {
    return s.find('@') != std::string::npos && s.find('.') != std::string::npos;
}

// csv

std::vector<std::string> splitCsvLine(const std::string& rawLine) {
    std::string line = rawLine;
    if (!line.empty() && line.back() == '\r') line.pop_back();

    std::vector<std::string> fields;
    std::string cur;
    bool inQuotes = false;
    bool atFieldStart = true;   // nothing read yet for this field
    bool afterQuote = false;    // a quoted field just closed; only ',' or end may follow

    for (size_t i = 0; i < line.size(); ++i) {
        char c = line[i];
        if (inQuotes) {
            if (c == '"') {
                if (i + 1 < line.size() && line[i + 1] == '"') { cur += '"'; ++i; }
                else { inQuotes = false; afterQuote = true; }
            } else {
                cur += c;
            }
        } else if (c == ',') {
            fields.push_back(cur);
            cur.clear();
            atFieldStart = true;
            afterQuote = false;
        } else if (afterQuote) {
            throw std::runtime_error("unexpected character after closing quote");
        } else if (c == '"') {
            if (!atFieldStart) throw std::runtime_error("quote in the middle of a field");
            inQuotes = true;
            atFieldStart = false;
        } else {
            cur += c;
            atFieldStart = false;
        }
    }
    if (inQuotes) throw std::runtime_error("unterminated quote");
    fields.push_back(cur);
    return fields;
}

static std::string escapeCsvField(const std::string& f) {
    if (f.find_first_of(",\"\r\n") == std::string::npos) return f;
    std::string out = "\"";
    for (char c : f) {
        if (c == '"') out += "\"\"";
        else out += c;
    }
    out += '"';
    return out;
}

std::string joinCsvLine(const std::vector<std::string>& fields) {
    std::string out;
    for (size_t i = 0; i < fields.size(); ++i) {
        if (i > 0) out += ',';
        out += escapeCsvField(fields[i]);
    }
    return out;
}

// money

bool parseMoney(const std::string& s, Cents& out) {
    if (s.empty()) return false;
    size_t dot = s.find('.');
    std::string whole = (dot == std::string::npos) ? s : s.substr(0, dot);
    std::string frac  = (dot == std::string::npos) ? "" : s.substr(dot + 1);

    if (whole.empty() || whole.size() > 12) return false;
    if (dot != std::string::npos && (frac.empty() || frac.size() > 2)) return false;
    for (char c : whole) if (c < '0' || c > '9') return false;
    for (char c : frac)  if (c < '0' || c > '9') return false;

    Cents value = 0;
    for (char c : whole) value = value * 10 + (c - '0');
    value *= 100;
    if (frac.size() == 1) value += (frac[0] - '0') * 10;
    if (frac.size() == 2) value += (frac[0] - '0') * 10 + (frac[1] - '0');
    out = value;
    return true;
}

std::string formatAmount(Cents c) {
    std::string sign = c < 0 ? "-" : "";
    if (c < 0) c = -c;
    Cents whole = c / 100, frac = c % 100;
    return sign + std::to_string(whole) + "." + (frac < 10 ? "0" : "") + std::to_string(frac);
}

std::string formatMoney(Cents c) { return "PHP " + formatAmount(c); }

// dates
// calendar math by day count (no time zones, no mktime), so results are the same on every OS.

static bool isLeap(int y) { return (y % 4 == 0 && y % 100 != 0) || y % 400 == 0; }

static int daysInMonth(int y, int m) {
    static const int d[] = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
    return (m == 2 && isLeap(y)) ? 29 : d[m - 1];
}

static long long daysFromCivil(int y, int m, int d) {
    y -= m <= 2;
    long long era = (y >= 0 ? y : y - 399) / 400;
    long long yoe = y - era * 400;
    long long doy = (153 * (m + (m > 2 ? -3 : 9)) + 2) / 5 + d - 1;
    long long doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
    return era * 146097 + doe - 719468;
}

static void civilFromDays(long long z, int& y, int& m, int& d) {
    z += 719468;
    long long era = (z >= 0 ? z : z - 146096) / 146097;
    long long doe = z - era * 146097;
    long long yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365;
    long long yy = yoe + era * 400;
    long long doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
    long long mp = (5 * doy + 2) / 153;
    d = static_cast<int>(doy - (153 * mp + 2) / 5 + 1);
    m = static_cast<int>(mp < 10 ? mp + 3 : mp - 9);
    y = static_cast<int>(yy + (m <= 2));
}

static bool parseDate(const std::string& s, int& y, int& m, int& d) {
    if (s.size() != 10 || s[4] != '-' || s[7] != '-') return false;
    for (size_t i = 0; i < s.size(); ++i) {
        if (i == 4 || i == 7) continue;
        if (s[i] < '0' || s[i] > '9') return false;
    }
    y = std::stoi(s.substr(0, 4));
    m = std::stoi(s.substr(5, 2));
    d = std::stoi(s.substr(8, 2));
    return y >= 1 && m >= 1 && m <= 12 && d >= 1 && d <= daysInMonth(y, m);
}

static std::string formatDate(int y, int m, int d) {
    auto two = [](int n) { return (n < 10 ? "0" : "") + std::to_string(n); };
    std::string year = std::to_string(y);
    while (year.size() < 4) year = "0" + year;
    return year + "-" + two(m) + "-" + two(d);
}

bool isValidDate(const std::string& s) {
    int y, m, d;
    return parseDate(s, y, m, d);
}

std::string today() {
    const char* env = std::getenv("GAME_STORE_TODAY");
    if (env != nullptr && isValidDate(env)) return env;

    std::time_t now = std::time(nullptr);
    std::tm* t = std::localtime(&now);
    return formatDate(t->tm_year + 1900, t->tm_mon + 1, t->tm_mday);
}

std::string addDays(const std::string& date, int days) {
    int y, m, d;
    if (!parseDate(date, y, m, d)) return date;
    civilFromDays(daysFromCivil(y, m, d) + days, y, m, d);
    return formatDate(y, m, d);
}

// console

std::string readLine(const std::string& prompt) {
    while (true) {
        std::cout << prompt << std::flush;
        std::string line;
        if (!std::getline(std::cin, line)) {   // Ctrl+D / Ctrl+Z or closed input
            std::cout << "\nGoodbye!\n";
            std::exit(0);
        }
        if (hasControlChars(trim(line))) {
            std::cout << "Input contains invalid characters.\n";
            continue;
        }
        return trim(line);
    }
}

int readMenuChoice(int last) {
    while (true) {
        std::string s = readLine("> ");
        int n;
        if (!parseInt(s, n)) {
            std::cout << "Invalid input. Enter a number.\n";
        } else if (n < 0 || n > last) {
            std::cout << "Invalid choice. Enter a number from 0 to " << last << ".\n";
        } else {
            return n;
        }
    }
}

void pressEnter() {
    std::cout << "Press Enter to continue..." << std::flush;
    std::string dummy;
    std::getline(std::cin, dummy);
}

void printLine(char c, int width) { std::cout << std::string(width, c) << "\n"; }

void printHeading(const std::string& title) {
    printLine();
    std::cout << "  " << title << "\n";
    printLine();
}

}