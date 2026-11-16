# Java Version

JDK 17 or newer. Run everything from the **repository root**.

```
javac -d java/out java/src/*.java
java -cp java/out Main
```

Keep all `.java` files directly in `java/src/` (no subfolders or packages), or the compile command above stops working.

## Files (suggested)

| File                                        | Layer   | Job                                              |
| ------------------------------------------- | ------- | ------------------------------------------------ |
| `User.java`, `Game.java`, `Order.java`, ... | Models  | Data classes only                                |
| `Storage.java`                              | Storage | The only code that reads or writes CSV files     |
| `Logic.java`                                | Logic   | The rules. No `System.out` and no `Scanner` here |
| `Menus.java`                                | Menus   | Screens and input. Calls the logic               |
| `Main.java`                                 | Entry   | Starts the program                               |

## Follow

- `docs/DATA_DESIGN.md` for CSV columns and allowed values
- Write it the Java way (classes, exceptions, `java.nio.file`), but keep the visible behavior identical to the other versions
