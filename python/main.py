import sys

import menus
import storage


def main():
    # Stored text could contain characters the console cannot show; print a
    # replacement character instead of crashing.
    try:
        sys.stdout.reconfigure(errors="replace")
    except (AttributeError, ValueError):
        pass

    try:
        db = storage.load_database()
        menus.run(db)
    except storage.DataFileMissing as e:
        print(f"Data file not found: {e.path}")
        sys.exit(1)
    except storage.DataFileError as e:
        print(f"Data file is damaged: {e.path} (line {e.line})")
        sys.exit(1)
    except (EOFError, KeyboardInterrupt):
        # Input ended (Ctrl+Z / Ctrl+D / Ctrl+C): leave cleanly, no traceback.
        print()
        print("Goodbye!")
    except OSError as e:
        if e.filename is None:  # not a data file problem (e.g. a closed pipe)
            raise
        # A file could not be read or saved. Saving is all-or-nothing, so the
        # files on disk are intact; exiting also drops the unsaved changes held
        # in memory.
        print(f"Cannot access data file: {e.filename}")
        sys.exit(1)


if __name__ == "__main__":
    main()
