# Python Version

Python 3.10 or newer. Run everything from the **repository root**.

```
python python/main.py
```

## Files (suggested)

| File         | Layer   | Job                                                                  |
| ------------ | ------- | -------------------------------------------------------------------- |
| `models.py`  | Models  | Data classes only (User, Game, CartItem, Order, Rental, Transaction) |
| `storage.py` | Storage | The only code that reads or writes CSV files                         |
| `logic.py`   | Logic   | The rules. No `print` and no `input` here                            |
| `menus.py`   | Menus   | Screens and input. Calls the logic                                   |
| `main.py`    | Entry   | Starts the program                                                   |

## Follow

- `docs/DATA_DESIGN.md` for CSV columns and allowed values
- Write it the Python way (dictionaries, `csv` module, exceptions), but keep the visible behavior identical to the other versions
