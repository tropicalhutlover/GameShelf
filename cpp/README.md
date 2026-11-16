# C++ Version

Needs g++ with C++17 support and GNU Make. Run from the **repository root**.

Build without starting the program:

```
make -C cpp
```

Build and run:

```
make -C cpp run
```

Clean build files:

```
make -C cpp clean
```

On Windows, use a Git Bash or MSYS2 terminal (MSYS2 provides `g++` and `make`). The program is built as `cpp/build/game_store.exe`. On macOS and Linux it is `cpp/build/game_store`.

## Files (suggested)

| Files                                        | Layer   | Job                                          |
| -------------------------------------------- | ------- | -------------------------------------------- |
| `include/*.h` and `src/*.cpp` for each model | Models  | Data types only                              |
| `storage`                                    | Storage | The only code that reads or writes CSV files |
| `logic`                                      | Logic   | The rules. No `cout` and no `cin` here       |
| `menus`                                      | Menus   | Screens and input. Calls the logic           |
| `src/main.cpp`                               | Entry   | Starts the program                           |

## Follow

- `docs/DATA_DESIGN.md` for CSV columns and allowed values
- Write it the C++ way, but keep the visible behavior identical to the other versions
