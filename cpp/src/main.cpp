#include <exception>
#include <iostream>

#include "menus.h"
#include "storage.h"

using namespace std;

int main() {
    try {
        Database db;
        storage::load(db);
        menus::run(db);
    } catch (const storage::DataFileError& error) {
        cout << error.what() << "\n";
        return 1;
    } catch (const exception&) {
        cout << "Data file is damaged: data (line 0)\n";
        return 1;
    }
    return 0;
}
