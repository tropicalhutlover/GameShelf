#pragma once

#include <stdexcept>
#include <string>

#include "models.h"

using namespace std;

namespace storage {

class DataFileError : public runtime_error {
public:
    explicit DataFileError(const string& message);
};

void load(Database& db);
void save(const Database& db, int tables);

}
