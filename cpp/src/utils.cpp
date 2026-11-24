#include "utils.h"

#include <cstdlib>
#include <ctime>
#include <iostream>
#include <limits>
#include <stdexcept>

using namespace std;

namespace util {

string trim(const string& s) {
    const char* ws = " \t\r\n";
    size_t start = s.find_first_not_of(ws);
    if (start == string::npos) return "";
    size_t end = s.find_last_not_of(ws);
    return s.substr(start, end - start + 1);
}

bool hasControlChars(const string& s) {
    for (unsigned char c : s) {
        if (c < 32 || c == 127) return true;
    }
    return false;
}

bool isAscii(const string& s) {
    for (unsigned char c : s) {
        if (c < 32 || c > 126) return false;
    }
    return true;
}

string padRight(const string& text, size_t width) {
    if (text.size() >= width) return text;
    return text + string(width - text.size(), ' ');
}

string fit(const string& text, size_t width) {
    if (width < 3) return text.substr(0, width);
    if (text.size() > width) return text.substr(0, width - 3) + "...";
    return padRight(text, width);
}

bool parseSignedInt(const string& s, int& out) {
    if (s.empty() || s.size() > 12) return false;
    size_t i = 0;
    bool negative = false;
    if (s[0] == '-' || s[0] == '+') {
        negative = s[0] == '-';
        i = 1;
    }
    if (i >= s.size()) return false;
    long long value = 0;
    for (; i < s.size(); ++i) {
        if (s[i] < '0' || s[i] > '9') return false;
        value = value * 10 + (s[i] - '0');
        if (value > 2147483647LL) return false;
    }
    out = static_cast<int>(negative ? -value : value);
    return true;
}

bool parseWholeInt(const string& s, int& out) {
    if (s.empty() || s.size() > 12) return false;
    long long value = 0;
    for (char c : s) {
        if (c < '0' || c > '9') return false;
        value = value * 10 + (c - '0');
        if (value > 2147483647LL) return false;
    }
    out = static_cast<int>(value);
    return true;
}

bool parseMoney(const string& s, Cents& out, bool allowNegative) {
    if (s.empty()) return false;
    size_t i = 0;
    bool negative = false;
    if (s[0] == '-') {
        if (!allowNegative) return false;
        negative = true;
        i = 1;
    }
    size_t dot = s.find('.', i);
    string whole = s.substr(i, dot == string::npos ? string::npos : dot - i);
    string frac = dot == string::npos ? "" : s.substr(dot + 1);
    if (whole.empty() || whole.size() > 12) return false;
    if (dot != string::npos && (frac.empty() || frac.size() > 2)) return false;
    for (char c : whole) {
        if (c < '0' || c > '9') return false;
    }
    for (char c : frac) {
        if (c < '0' || c > '9') return false;
    }
    Cents value = 0;
    for (char c : whole) {
        value = value * 10 + (c - '0');
    }
    value *= 100;
    if (frac.size() == 1) value += (frac[0] - '0') * 10;
    if (frac.size() == 2) value += (frac[0] - '0') * 10 + (frac[1] - '0');
    out = negative ? -value : value;
    return true;
}

string formatAmount(Cents c) {
    string sign = c < 0 ? "-" : "";
    if (c < 0) c = -c;
    Cents whole = c / 100;
    Cents frac = c % 100;
    return sign + to_string(whole) + "." + (frac < 10 ? "0" : "") + to_string(frac);
}

string formatMoney(Cents c) {
    return "PHP " + formatAmount(c);
}

bool isValidEmail(const string& s) {
    return s.find('@') != string::npos && s.find('.') != string::npos;
}

static bool isLeap(int y) {
    return (y % 4 == 0 && y % 100 != 0) || y % 400 == 0;
}

static int daysInMonth(int y, int m) {
    static const int days[] = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
    if (m == 2 && isLeap(y)) return 29;
    return days[m - 1];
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

static bool parseDate(const string& s, int& y, int& m, int& d) {
    if (s.size() != 10 || s[4] != '-' || s[7] != '-') return false;
    for (size_t i = 0; i < s.size(); ++i) {
        if (i == 4 || i == 7) continue;
        if (s[i] < '0' || s[i] > '9') return false;
    }
    y = stoi(s.substr(0, 4));
    m = stoi(s.substr(5, 2));
    d = stoi(s.substr(8, 2));
    return y >= 1 && m >= 1 && m <= 12 && d >= 1 && d <= daysInMonth(y, m);
}

static string formatDate(int y, int m, int d) {
    auto two = [](int n) { return (n < 10 ? "0" : "") + to_string(n); };
    string year = to_string(y);
    while (year.size() < 4) year = "0" + year;
    return year + "-" + two(m) + "-" + two(d);
}

bool isValidDate(const string& s) {
    int y = 0;
    int m = 0;
    int d = 0;
    return parseDate(s, y, m, d);
}

string today() {
    const char* env = getenv("GAME_STORE_TODAY");
    if (env != nullptr && isValidDate(env)) return env;
    time_t now = time(nullptr);
    tm* local = localtime(&now);
    return formatDate(local->tm_year + 1900, local->tm_mon + 1, local->tm_mday);
}

string addDays(const string& date, int days) {
    int y = 0;
    int m = 0;
    int d = 0;
    if (!parseDate(date, y, m, d)) return date;
    civilFromDays(daysFromCivil(y, m, d) + days, y, m, d);
    return formatDate(y, m, d);
}

string idSuffix(const string& prefix, const string& id) {
    if (id.size() <= prefix.size()) return "";
    if (id.compare(0, prefix.size(), prefix) != 0) return "";
    string suffix = id.substr(prefix.size());
    for (char c : suffix) {
        if (c < '0' || c > '9') return "";
    }
    return suffix;
}

string nextId(const string& prefix, const vector<string>& ids) {
    long long highest = 0;
    for (const string& id : ids) {
        string suffix = idSuffix(prefix, id);
        if (suffix.empty()) continue;
        try {
            long long value = stoll(suffix);
            if (value > highest) highest = value;
        } catch (...) {
        }
    }
    string number = to_string(highest + 1);
    while (number.size() < 3) number = "0" + number;
    return prefix + number;
}

vector<string> splitCsvLine(const string& rawLine) {
    string line = rawLine;
    if (!line.empty() && line.back() == '\r') line.pop_back();
    vector<string> fields;
    string current;
    bool inQuotes = false;
    bool atFieldStart = true;
    bool afterQuote = false;
    for (size_t i = 0; i < line.size(); ++i) {
        char c = line[i];
        if (inQuotes) {
            if (c == '"') {
                if (i + 1 < line.size() && line[i + 1] == '"') {
                    current += '"';
                    ++i;
                } else {
                    inQuotes = false;
                    afterQuote = true;
                }
            } else {
                current += c;
            }
        } else if (c == ',') {
            fields.push_back(current);
            current.clear();
            atFieldStart = true;
            afterQuote = false;
        } else if (afterQuote) {
            throw runtime_error("unexpected character after closing quote");
        } else if (c == '"') {
            if (!atFieldStart) throw runtime_error("quote in the middle of a field");
            inQuotes = true;
            atFieldStart = false;
        } else {
            current += c;
            atFieldStart = false;
        }
    }
    if (inQuotes) throw runtime_error("unterminated quote");
    fields.push_back(current);
    return fields;
}

static string escapeCsvField(const string& field) {
    if (field.find_first_of(",\"\r\n") == string::npos) return field;
    string out = "\"";
    for (char c : field) {
        if (c == '"') out += "\"\"";
        else out += c;
    }
    out += '"';
    return out;
}

string joinCsvLine(const vector<string>& fields) {
    string out;
    for (size_t i = 0; i < fields.size(); ++i) {
        if (i > 0) out += ',';
        out += escapeCsvField(fields[i]);
    }
    return out;
}

string readLine(const string& prompt) {
    while (true) {
        cout << prompt << flush;
        string line;
        if (!getline(cin, line)) {
            cout << "\nGoodbye!\n";
            exit(0);
        }
        string trimmed = trim(line);
        if (hasControlChars(trimmed)) {
            cout << "Input contains invalid characters.\n";
            continue;
        }
        return trimmed;
    }
}

int readMenuChoice(int last) {
    while (true) {
        string s = readLine("> ");
        int n = 0;
        if (!parseSignedInt(s, n)) {
            cout << "Invalid input. Enter a number.\n";
        } else if (n < 0 || n > last) {
            cout << "Invalid choice. Enter a number from 0 to " << last << ".\n";
        } else {
            return n;
        }
    }
}

bool readYesNoStrict(const string& prompt, bool& value) {
    while (true) {
        string s = readLine(prompt);
        if (s == "y" || s == "Y") {
            value = true;
            return true;
        }
        if (s == "n" || s == "N") {
            value = false;
            return true;
        }
        cout << "Answer y or n.\n";
    }
}

bool readConfirm(const string& message) {
    string s = readLine(message);
    return s == "y" || s == "Y";
}

void pressEnter() {
    cout << "Press Enter to continue..." << flush;
    string dummy;
    if (!getline(cin, dummy)) {
        cout << "\nGoodbye!\n";
        exit(0);
    }
}

void printLine(char c, int width) {
    cout << string(width, c) << "\n";
}

void printHeading(const string& title) {
    printLine();
    cout << "  " << title << "\n";
    printLine();
}

void printTitle(const string& title) {
    cout << "\n" << title << "\n";
}

}
