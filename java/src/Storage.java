import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class Storage {
    private static final String DATA_DIR = "data";

    public List<User> users = new ArrayList<>();
    public List<Game> games = new ArrayList<>();

    public void loadAll() {
        users = loadUsers();
        games = loadGames();
    }

    private List<String> readLines(String filename) {
        String pathStr = DATA_DIR + "/" + filename;
        Path path = Paths.get(DATA_DIR, filename);
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new SystemException("Data file not found: " + pathStr, true);
        }
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            if (content.startsWith("\uFEFF")) {
                content = content.substring(1);
            }
            String[] rawLines = content.split("\\r?\\n");
            List<String> lines = new ArrayList<>();
            for (String line : rawLines) {
                if (!line.isEmpty()) {
                    lines.add(line);
                }
            }
            if (lines.isEmpty()) {
                throw new SystemException("Data file is damaged: " + pathStr + " (line 1)", true);
            }
            return lines;
        } catch (IOException e) {
            throw new SystemException("Data file is damaged: " + pathStr + " (line 1)", true);
        }
    }

    private SystemException damaged(String filename, int lineNum) {
        return new SystemException("Data file is damaged: " + DATA_DIR + "/" + filename + " (line " + lineNum + ")", true);
    }

    private boolean parseStrictBoolean(String val, String filename, int lineNum) {
        if ("true".equals(val)) return true;
        if ("false".equals(val)) return false;
        throw damaged(filename, lineNum);
    }

    private List<User> loadUsers() {
        String file = "users.csv";
        List<String> lines = readLines(file);
        List<User> list = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            try {
                List<String> cols = CsvUtil.parseLine(lines.get(i));
                if (cols.size() != 8) throw damaged(file, lineNum);
                double balance = Double.parseDouble(cols.get(6));
                if (balance < 0) throw damaged(file, lineNum);
                String role = cols.get(5);
                String status = cols.get(7);
                if (!role.equals("user") && !role.equals("admin")) throw damaged(file, lineNum);
                if (!status.equals("Active") && !status.equals("Deactivated")) throw damaged(file, lineNum);
                list.add(new User(cols.get(0), cols.get(1), cols.get(2), cols.get(3),
                        cols.get(4), role, balance, status));
            } catch (SystemException e) {
                throw e;
            } catch (Exception e) {
                throw damaged(file, lineNum);
            }
        }
        return list;
    }

    private List<Game> loadGames() {
        String file = "games.csv";
        List<String> lines = readLines(file);
        List<Game> list = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            try {
                List<String> cols = CsvUtil.parseLine(lines.get(i));
                if (cols.size() != 10) throw damaged(file, lineNum);
                String format = cols.get(2);
                if (!format.equals("Digital") && !format.equals("Physical") && !format.equals("Board")) {
                    throw damaged(file, lineNum);
                }
                double price = Double.parseDouble(cols.get(3));
                boolean isRentable = parseStrictBoolean(cols.get(4), file, lineNum);
                double fee3 = Double.parseDouble(cols.get(5));
                double fee7 = Double.parseDouble(cols.get(6));
                double fee14 = Double.parseDouble(cols.get(7));
                int stock = Integer.parseInt(cols.get(8));
                String status = cols.get(9);
                if (!status.equals("Available") && !status.equals("Out of Stock") && !status.equals("Delisted")) {
                    throw damaged(file, lineNum);
                }
                list.add(new Game(cols.get(0), cols.get(1), format, price, isRentable,
                        fee3, fee7, fee14, stock, status));
            } catch (SystemException e) {
                throw e;
            } catch (Exception e) {
                throw damaged(file, lineNum);
            }
        }
        return list;
    }

    private void writeLines(String filename, List<String> lines) {
        Path target = Paths.get(DATA_DIR, filename);
        Path temp = Paths.get(DATA_DIR, filename + ".tmp");
        String content = String.join("\n", lines) + "\n";
        try {
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to write data file: " + filename, e);
        }
    }

    public void saveUsers() {
        List<String> lines = new ArrayList<>();
        lines.add("user_id,username,password,full_name,email,role,wallet_balance,status");
        for (User u : users) {
            lines.add(CsvUtil.toLine(
                    u.userId, u.username, u.password, u.fullName, u.email,
                    u.role, CsvUtil.formatDecimal(u.walletBalance), u.status
            ));
        }
        writeLines("users.csv", lines);
    }

    public void saveGames() {
        List<String> lines = new ArrayList<>();
        lines.add("game_id,title,format,price,is_rentable,rental_fee_3,rental_fee_7,rental_fee_14,stock,status");
        for (Game g : games) {
            lines.add(CsvUtil.toLine(
                    g.gameId, g.title, g.format, CsvUtil.formatDecimal(g.price),
                    String.valueOf(g.isRentable), CsvUtil.formatDecimal(g.rentalFee3),
                    CsvUtil.formatDecimal(g.rentalFee7), CsvUtil.formatDecimal(g.rentalFee14),
                    String.valueOf(g.stock), g.status
            ));
        }
        writeLines("games.csv", lines);
    }
}