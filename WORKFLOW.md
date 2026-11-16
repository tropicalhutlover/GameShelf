## Where to work

- Python in `python/`, Java in `java/`, C++ in `cpp/`.
- Work on your language's branch: `python-impl`, `java-impl`, or `cpp-impl`. Branch off `main` for anything else.

## Day to day

1. `git pull` before you start.
2. Run `scripts/reset_data.sh` (or `scripts\reset_data.bat` on Windows) before testing so you start from clean data.
3. Open a pull request into `main` when a feature works.

## Shared files: ask first

These affect all three languages. Message the group before changing them:

- `docs/DATA_DESIGN.md`
- `data_seed/`
- the behavior spec (menu text, prompts, error messages)

## Keep behavior identical

Use your language's own style inside the code, but the program must print the same menus and messages and write the same CSV changes as the other two.
