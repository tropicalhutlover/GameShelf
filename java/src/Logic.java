import java.util.ArrayList;
import java.util.List;

public class Logic {
    private final Storage storage;

    public Logic(Storage storage) {
        this.storage = storage;
    }

    public String nextId(String prefix, List<String> existingIds) {
        int max = 0;
        for (String id : existingIds) {
            if (id != null && id.startsWith(prefix)) {
                try {
                    int num = Integer.parseInt(id.substring(prefix.length()));
                    if (num > max) max = num;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return String.format("%s%03d", prefix, max + 1);
    }

    public void validateNoControlChars(String input) {
        if (input == null) return;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c < 32 || c == 127) {
                throw new SystemException("Input contains invalid characters.");
            }
        }
    }

    public User login(String username, String password) {
        validateNoControlChars(username);
        validateNoControlChars(password);
        String hashed = CsvUtil.sha256(password);

        for (User u : storage.users) {
            if (u.username.equals(username) && u.password.equals(hashed)) {
                if ("Deactivated".equals(u.status)) {
                    throw new SystemException("This account has been deactivated.");
                }
                return u;
            }
        }
        throw new SystemException("Incorrect username or password.");
    }

    public void register(String username, String password, String fullName, String email) {
        validateNoControlChars(username);
        validateNoControlChars(password);
        validateNoControlChars(fullName);
        validateNoControlChars(email);

        if (!username.matches("^[A-Za-z0-9_]{3,20}$")) {
            throw new SystemException("Username must be 3-20 letters, numbers, or underscores.");
        }
        for (User u : storage.users) {
            if (u.username.equals(username)) {
                throw new SystemException("Username already taken.");
            }
        }
        if (password.length() < 6) {
            throw new SystemException("Password must be at least 6 characters.");
        }
        if (fullName.isEmpty() || fullName.length() > 40) {
            throw new SystemException("Full name must be 1-40 characters.");
        }
        if (!email.contains("@") || !email.contains(".")) {
            throw new SystemException("Enter a valid email address.");
        }

        List<String> ids = new ArrayList<>();
        for (User u : storage.users) ids.add(u.userId);
        String newId = nextId("U", ids);

        User newUser = new User(newId, username, CsvUtil.sha256(password),
                fullName, email, "user", 0.00, "Active");
        storage.users.add(newUser);
        storage.saveUsers();
    }

    public List<Game> getCatalogGames() {
        List<Game> visible = new ArrayList<>();
        for (Game g : storage.games) {
            if (!"Delisted".equals(g.status)) {
                visible.add(g);
            }
        }
        return visible;
    }

    public Game findVisibleGame(String gameId) {
        for (Game g : storage.games) {
            if (g.gameId.equalsIgnoreCase(gameId) && !"Delisted".equals(g.status)) {
                return g;
            }
        }
        throw new SystemException("Game not found.");
    }
}