import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    public String today() {
        String override = System.getenv("GAME_STORE_TODAY");
        if (override != null && !override.trim().isEmpty()) {
            try {
                return LocalDate.parse(override.trim()).toString();
            } catch (DateTimeParseException ignored) {
            }
        }
        return LocalDate.now().toString();
    }

    public Game findGameByIdIncludingDelisted(String gameId) {
        for (Game g : storage.games) {
            if (g.gameId.equalsIgnoreCase(gameId)) {
                return g;
            }
        }
        return null;
    }

    public void updateFullName(User user, String newFullName) {
        validateNoControlChars(newFullName);
        if (newFullName.isEmpty() || newFullName.length() > 40) {
            throw new SystemException("Full name must be 1-40 characters.");
        }
        user.fullName = newFullName;
        storage.saveUsers();
    }

    public void updateEmail(User user, String newEmail) {
        validateNoControlChars(newEmail);
        if (!newEmail.contains("@") || !newEmail.contains(".")) {
            throw new SystemException("Enter a valid email address.");
        }
        user.email = newEmail;
        storage.saveUsers();
    }

    public void addFunds(User user, double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new SystemException("Invalid amount. Enter a number greater than 0.");
        }
        if (amount > 100000.00) {
            throw new SystemException("The maximum top-up is PHP 100000.00.");
        }
        user.walletBalance += amount;

        List<String> txIds = new ArrayList<>();
        for (Transaction t : storage.transactions) txIds.add(t.transactionId);
        String txId = nextId("T", txIds);

        Transaction tx = new Transaction(
                txId, user.userId, today(), "TOP_UP",
                amount, user.walletBalance, "N/A"
        );
        storage.transactions.add(tx);
        storage.saveUsers();
        storage.saveTransactions();
    }

    public List<Transaction> getUserTransactions(String userId) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : storage.transactions) {
            if (t.userId.equals(userId)) {
                result.add(t);
            }
        }
        return result;
    }

    public static class LibraryEntry {
        public final String gameId;
        public final String title;
        public final String purchasedDate;

        public LibraryEntry(String gameId, String title, String purchasedDate) {
            this.gameId = gameId;
            this.title = title;
            this.purchasedDate = purchasedDate;
        }
    }

    public List<LibraryEntry> getUserLibrary(String userId) {
        List<LibraryEntry> library = new ArrayList<>();
        for (Order o : storage.orders) {
            if (!o.userId.equals(userId)) continue;
            for (OrderItem item : storage.orderItems) {
                if (!item.orderId.equals(o.orderId)) continue;
                if (!"BUY".equals(item.mode)) continue;
                Game g = findGameByIdIncludingDelisted(item.gameId);
                if (g != null && "Digital".equals(g.format)) {
                    library.add(new LibraryEntry(g.gameId, g.title, o.orderDate));
                }
            }
        }
        return library;
    }

    public List<Order> getUserOrders(String userId) {
        List<Order> result = new ArrayList<>();
        for (Order o : storage.orders) {
            if (o.userId.equals(userId)) {
                result.add(o);
            }
        }
        return result;
    }

    public Order findUserOrder(String userId, String orderId) {
        for (Order o : storage.orders) {
            if (o.userId.equals(userId) && o.orderId.equalsIgnoreCase(orderId)) {
                return o;
            }
        }
        throw new SystemException("Order not found.");
    }

    public List<OrderItem> getOrderItems(String orderId) {
        List<OrderItem> result = new ArrayList<>();
        for (OrderItem item : storage.orderItems) {
            if (item.orderId.equals(orderId)) {
                result.add(item);
            }
        }
        return result;
    }

    public boolean ownsDigitalGame(String userId, String gameId) {
        for (Order o : storage.orders) {
            if (!o.userId.equals(userId)) continue;
            for (OrderItem item : storage.orderItems) {
                if (item.orderId.equals(o.orderId)
                        && "BUY".equals(item.mode)
                        && item.gameId.equalsIgnoreCase(gameId)) {
                    return true;
                }
            }
        }
        return false;
    }

    public String getEffectiveRentalStatus(Rental r) {
        if ((r.returnDate == null || r.returnDate.isEmpty())
                && today().compareTo(r.dueDate) > 0) {
            return "Overdue";
        }
        return r.status;
    }

    public boolean hasOverdueRental(String userId) {
        for (Rental r : storage.rentals) {
            if (r.userId.equals(userId) && "Overdue".equals(getEffectiveRentalStatus(r))) {
                return true;
            }
        }
        return false;
    }

    public List<Rental> getUserRentals(String userId) {
        List<Rental> result = new ArrayList<>();
        for (Rental r : storage.rentals) {
            if (r.userId.equals(userId)) {
                result.add(r);
            }
        }
        return result;
    }

    public int getCartQuantityForGame(String userId, String gameId) {
        int total = 0;
        for (CartItem c : storage.cart) {
            if (c.userId.equals(userId) && c.gameId.equalsIgnoreCase(gameId)) {
                total += c.quantity;
            }
        }
        return total;
    }

    public void addToCart(User user, String gameId, String mode, int rentalDays, int quantity) {
        Game g = findVisibleGame(gameId);

        if ("RENT".equals(mode)) {
            if ("Digital".equals(g.format)) {
                throw new SystemException("Digital games cannot be rented.");
            }
            if (!g.isRentable) {
                throw new SystemException("This game is not available for rent.");
            }
            if (hasOverdueRental(user.userId)) {
                throw new SystemException("You have an overdue rental. Return it before renting again.");
            }
            if (rentalDays != 3 && rentalDays != 7 && rentalDays != 14) {
                throw new SystemException("Rental period must be 3, 7, or 14 days.");
            }
        } else {
            rentalDays = 0;
        }

        if ("Digital".equals(g.format)) {
            if (ownsDigitalGame(user.userId, g.gameId)) {
                throw new SystemException("You already own this game.");
            }
            if (getCartQuantityForGame(user.userId, g.gameId) > 0) {
                throw new SystemException("This game is already in your cart.");
            }
            storage.cart.add(new CartItem(user.userId, g.gameId, "BUY", 0, 1));
            storage.saveCart();
            return;
        }

        if (quantity < 1) {
            throw new SystemException("Invalid quantity. Enter a whole number of 1 or more.");
        }
        if ("Out of Stock".equals(g.status) || g.stock <= 0) {
            throw new SystemException("This game is out of stock.");
        }
        int alreadyInCart = getCartQuantityForGame(user.userId, g.gameId);
        if (alreadyInCart + quantity > g.stock) {
            throw new SystemException("Only " + g.stock + " copies available.");
        }

        for (CartItem existing : storage.cart) {
            if (existing.userId.equals(user.userId)
                    && existing.gameId.equals(g.gameId)
                    && existing.mode.equals(mode)
                    && existing.rentalDays == rentalDays) {
                existing.quantity += quantity;
                storage.saveCart();
                return;
            }
        }

        storage.cart.add(new CartItem(user.userId, g.gameId, mode, rentalDays, quantity));
        storage.saveCart();
    }

    public List<CartItem> getUserCart(String userId) {
        List<CartItem> result = new ArrayList<>();
        for (CartItem c : storage.cart) {
            if (c.userId.equals(userId)) {
                result.add(c);
            }
        }
        return result;
    }

    public double getCartItemLineTotal(CartItem item) {
        Game g = findGameByIdIncludingDelisted(item.gameId);
        if (g == null) return 0.0;
        double unitPrice = "RENT".equals(item.mode) ? g.getRentalFee(item.rentalDays) : g.price;
        return unitPrice * item.quantity;
    }

    public void removeFromCart(User user, int oneBasedIndex) {
        List<CartItem> userCart = getUserCart(user.userId);
        if (oneBasedIndex < 1 || oneBasedIndex > userCart.size()) {
            throw new SystemException("Invalid item number.");
        }
        CartItem toRemove = userCart.get(oneBasedIndex - 1);
        storage.cart.remove(toRemove);
        storage.saveCart();
    }

    public void addToWishlist(User user, String gameId) {
        Game g = findVisibleGame(gameId);
        for (WishlistItem w : storage.wishlist) {
            if (w.userId.equals(user.userId) && w.gameId.equals(g.gameId)) {
                throw new SystemException("Game is already in your wishlist.");
            }
        }
        storage.wishlist.add(new WishlistItem(user.userId, g.gameId));
        storage.saveWishlist();
    }

    public List<Game> getUserWishlistGames(String userId) {
        List<Game> result = new ArrayList<>();
        for (WishlistItem w : storage.wishlist) {
            if (w.userId.equals(userId)) {
                Game g = findGameByIdIncludingDelisted(w.gameId);
                if (g != null && !"Delisted".equals(g.status)) {
                    result.add(g);
                }
            }
        }
        return result;
    }

    public void removeFromWishlist(User user, int oneBasedIndex) {
        List<Game> games = getUserWishlistGames(user.userId);
        if (oneBasedIndex < 1 || oneBasedIndex > games.size()) {
            throw new SystemException("Invalid item number.");
        }
        String targetGameId = games.get(oneBasedIndex - 1).gameId;
        storage.wishlist.removeIf(w -> w.userId.equals(user.userId) && w.gameId.equals(targetGameId));
        storage.saveWishlist();
    }

    public void moveWishlistToCart(User user, int oneBasedIndex) {
        List<Game> games = getUserWishlistGames(user.userId);
        if (oneBasedIndex < 1 || oneBasedIndex > games.size()) {
            throw new SystemException("Invalid item number.");
        }
        String targetGameId = games.get(oneBasedIndex - 1).gameId;
        addToCart(user, targetGameId, "BUY", 0, 1);
        storage.wishlist.removeIf(w -> w.userId.equals(user.userId) && w.gameId.equals(targetGameId));
        storage.saveWishlist();
    }

    public boolean cartHasPhysicalOrBoard(String userId) {
        for (CartItem item : getUserCart(userId)) {
            Game g = findGameByIdIncludingDelisted(item.gameId);
            if (g != null && !"Digital".equals(g.format)) {
                return true;
            }
        }
        return false;
    }

    public List<Order> checkout(User user, String physicalDeliveryMethod, String deliveryAddress) {
        List<CartItem> userCart = getUserCart(user.userId);
        if (userCart.isEmpty()) {
            throw new SystemException("Your cart is empty.");
        }

        boolean hasPhysical = cartHasPhysicalOrBoard(user.userId);
        String cleanAddress = "N/A";
        if (hasPhysical) {
            if ("Delivery".equals(physicalDeliveryMethod)) {
                if (deliveryAddress == null || deliveryAddress.trim().isEmpty()) {
                    throw new SystemException("A delivery address is required.");
                }
                validateNoControlChars(deliveryAddress.trim());
                cleanAddress = deliveryAddress.trim();
            } else {
                physicalDeliveryMethod = "Pick-up";
            }
        }

        double grandTotal = 0.0;
        boolean hasRentals = false;
        Map<String, Integer> requestedStockByGame = new HashMap<>();

        for (CartItem item : userCart) {
            Game g = findGameByIdIncludingDelisted(item.gameId);
            if (g == null || "Delisted".equals(g.status)) {
                throw new SystemException("Game not found.");
            }
            grandTotal += getCartItemLineTotal(item);
            if ("RENT".equals(item.mode)) {
                hasRentals = true;
            }
            if (!"Digital".equals(g.format)) {
                requestedStockByGame.merge(g.gameId, item.quantity, Integer::sum);
            }
        }

        if (user.walletBalance + 1e-9 < grandTotal) {
            throw new SystemException("Insufficient wallet balance. Total is PHP "
                    + CsvUtil.formatDecimal(grandTotal) + " but you have PHP "
                    + CsvUtil.formatDecimal(user.walletBalance) + ".");
        }

        for (Map.Entry<String, Integer> entry : requestedStockByGame.entrySet()) {
            Game g = findGameByIdIncludingDelisted(entry.getKey());
            if ("Out of Stock".equals(g.status) || g.stock < entry.getValue()) {
                throw new SystemException("Not enough stock for " + g.title + ".");
            }
        }

        for (CartItem item : userCart) {
            Game g = findGameByIdIncludingDelisted(item.gameId);
            if ("Digital".equals(g.format) && ownsDigitalGame(user.userId, g.gameId)) {
                throw new SystemException("You already own " + g.title + ".");
            }
        }

        if (hasRentals && hasOverdueRental(user.userId)) {
            throw new SystemException("You have an overdue rental. Return it before renting again.");
        }

        String currentDate = today();
        user.walletBalance -= grandTotal;
        if (user.walletBalance < 0) user.walletBalance = 0.0;

        for (Map.Entry<String, Integer> entry : requestedStockByGame.entrySet()) {
            Game g = findGameByIdIncludingDelisted(entry.getKey());
            g.stock -= entry.getValue();
            if (g.stock <= 0) {
                g.stock = 0;
                g.status = "Out of Stock";
            }
        }

        List<CartItem> digitalItems = new ArrayList<>();
        List<CartItem> physicalItems = new ArrayList<>();
        for (CartItem item : userCart) {
            Game g = findGameByIdIncludingDelisted(item.gameId);
            if ("Digital".equals(g.format)) {
                digitalItems.add(item);
            } else {
                physicalItems.add(item);
            }
        }

        double runningBalance = user.walletBalance + grandTotal;
        List<Order> createdOrders = new ArrayList<>();

        if (!digitalItems.isEmpty()) {
            runningBalance = createOrderAndRecords(
                    user, digitalItems, currentDate, "Email", "N/A", "Completed",
                    runningBalance, createdOrders
            );
        }
        if (!physicalItems.isEmpty()) {
            createOrderAndRecords(
                    user, physicalItems, currentDate, physicalDeliveryMethod, cleanAddress, "Processing",
                    runningBalance, createdOrders
            );
        }

        storage.cart.removeIf(c -> c.userId.equals(user.userId));

        storage.saveUsers();
        storage.saveGames();
        storage.saveOrders();
        storage.saveOrderItems();
        storage.saveRentals();
        storage.saveTransactions();
        storage.saveCart();

        return createdOrders;
    }

    private double createOrderAndRecords(User user, List<CartItem> items, String currentDate,
                                         String deliveryMethod, String deliveryAddress,
                                         String status, double balanceBeforeOrder,
                                         List<Order> createdOrders) {
        List<String> orderIds = new ArrayList<>();
        for (Order o : storage.orders) orderIds.add(o.orderId);
        String orderId = nextId("O", orderIds);

        double orderTotal = 0.0;
        double buySum = 0.0;
        double rentSum = 0.0;

        for (CartItem item : items) {
            double lineTotal = getCartItemLineTotal(item);
            orderTotal += lineTotal;
            if ("BUY".equals(item.mode)) {
                buySum += lineTotal;
            } else {
                rentSum += lineTotal;
                String dueDate = LocalDate.parse(currentDate).plusDays(item.rentalDays).toString();
                for (int copy = 0; copy < item.quantity; copy++) {
                    List<String> rentalIds = new ArrayList<>();
                    for (Rental r : storage.rentals) rentalIds.add(r.rentalId);
                    String rentalId = nextId("R", rentalIds);
                    storage.rentals.add(new Rental(
                            rentalId, orderId, user.userId, item.gameId,
                            currentDate, dueDate, "", "Active"
                    ));
                }
            }
            storage.orderItems.add(new OrderItem(
                    orderId, item.gameId, item.mode, item.rentalDays, item.quantity, lineTotal
            ));
        }

        Order order = new Order(
                orderId, user.userId, currentDate, deliveryMethod,
                deliveryAddress, orderTotal, status
        );
        storage.orders.add(order);
        createdOrders.add(order);

        double balance = balanceBeforeOrder;
        if (buySum > 0) {
            balance -= buySum;
            if (balance < 0) balance = 0.0;
            List<String> txIds = new ArrayList<>();
            for (Transaction t : storage.transactions) txIds.add(t.transactionId);
            storage.transactions.add(new Transaction(
                    nextId("T", txIds), user.userId, currentDate, "PURCHASE",
                    buySum, balance, orderId
            ));
        }
        if (rentSum > 0) {
            balance -= rentSum;
            if (balance < 0) balance = 0.0;
            List<String> txIds = new ArrayList<>();
            for (Transaction t : storage.transactions) txIds.add(t.transactionId);
            storage.transactions.add(new Transaction(
                    nextId("T", txIds), user.userId, currentDate, "RENTAL",
                    rentSum, balance, orderId
            ));
        }
        return balance;
    }

    public List<Game> getAllGames() {
        return new ArrayList<>(storage.games);
    }

    public Game requireGameById(String gameId) {
        Game g = findGameByIdIncludingDelisted(gameId);
        if (g == null) {
            throw new SystemException("Game not found.");
        }
        return g;
    }

    public Game addGame(String title, String format, double price, boolean isRentable,
                        double fee3, double fee7, double fee14, int stock) {
        validateNoControlChars(title);
        if (title == null || title.isEmpty() || title.length() > 40) {
            throw new SystemException("Title must be 1-40 characters.");
        }
        if (!"Digital".equals(format) && !"Physical".equals(format) && !"Board".equals(format)) {
            throw new SystemException("Invalid format.");
        }
        if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0) {
            throw new SystemException("Price must be greater than 0.");
        }

        if ("Digital".equals(format)) {
            isRentable = false;
            fee3 = 0.0;
            fee7 = 0.0;
            fee14 = 0.0;
            stock = 0;
        } else {
            if (isRentable) {
                if (Double.isNaN(fee3) || Double.isInfinite(fee3) || fee3 < 0
                        || Double.isNaN(fee7) || Double.isInfinite(fee7) || fee7 < 0
                        || Double.isNaN(fee14) || Double.isInfinite(fee14) || fee14 < 0) {
                    throw new SystemException("Rental fees must be 0 or more.");
                }
                if (fee3 > fee7 || fee7 > fee14) {
                    throw new SystemException("Rental fees must not decrease: 3 days <= 7 days <= 14 days.");
                }
            } else {
                fee3 = 0.0;
                fee7 = 0.0;
                fee14 = 0.0;
            }
            if (stock < 0) {
                throw new SystemException("Stock must be a whole number of 0 or more.");
            }
        }

        String status = ("Digital".equals(format) || stock > 0) ? "Available" : "Out of Stock";

        List<String> ids = new ArrayList<>();
        for (Game g : storage.games) ids.add(g.gameId);
        String newId = nextId("G", ids);

        Game game = new Game(newId, title, format, price, isRentable, fee3, fee7, fee14, stock, status);
        storage.games.add(game);
        storage.saveGames();
        return game;
    }

    public void editGame(Game game, String newTitle, double newPrice, boolean newIsRentable,
                         double newFee3, double newFee7, double newFee14) {
        validateNoControlChars(newTitle);
        if (newTitle == null || newTitle.isEmpty() || newTitle.length() > 40) {
            throw new SystemException("Title must be 1-40 characters.");
        }
        if (Double.isNaN(newPrice) || Double.isInfinite(newPrice) || newPrice <= 0) {
            throw new SystemException("Price must be greater than 0.");
        }

        if ("Digital".equals(game.format)) {
            newIsRentable = false;
            newFee3 = 0.0;
            newFee7 = 0.0;
            newFee14 = 0.0;
        } else {
            if (newIsRentable) {
                if (Double.isNaN(newFee3) || Double.isInfinite(newFee3) || newFee3 < 0
                        || Double.isNaN(newFee7) || Double.isInfinite(newFee7) || newFee7 < 0
                        || Double.isNaN(newFee14) || Double.isInfinite(newFee14) || newFee14 < 0) {
                    throw new SystemException("Rental fees must be 0 or more.");
                }
                if (newFee3 > newFee7 || newFee7 > newFee14) {
                    throw new SystemException("Rental fees must not decrease: 3 days <= 7 days <= 14 days.");
                }
            } else {
                newFee3 = 0.0;
                newFee7 = 0.0;
                newFee14 = 0.0;
            }
        }

        game.title = newTitle;
        game.price = newPrice;
        game.isRentable = newIsRentable;
        game.rentalFee3 = newFee3;
        game.rentalFee7 = newFee7;
        game.rentalFee14 = newFee14;
        storage.saveGames();
    }

    public void delistGame(Game game) {
        if ("Delisted".equals(game.status)) {
            throw new SystemException("Game is already delisted.");
        }
        game.status = "Delisted";
        storage.saveGames();
    }

    public void restockGame(Game game, int copies) {
        if ("Digital".equals(game.format)) {
            throw new SystemException("Digital games do not use stock.");
        }
        if ("Delisted".equals(game.status)) {
            throw new SystemException("Delisted games cannot be restocked.");
        }
        if (copies < 1) {
            throw new SystemException("Copies must be a whole number of 1 or more.");
        }
        game.stock += copies;
        if ("Out of Stock".equals(game.status)) {
            game.status = "Available";
        }
        storage.saveGames();
    }


    public List<Order> getPendingOrders() {
        List<Order> result = new ArrayList<>();
        for (Order o : storage.orders) {
            if (!"Completed".equals(o.status)) {
                result.add(o);
            }
        }
        return result;
    }

    public String getUsernameById(String userId) {
        for (User u : storage.users) {
            if (u.userId.equals(userId)) {
                return u.username;
            }
        }
        return userId;
    }

    public Order requirePendingOrder(String orderId) {
        for (Order o : storage.orders) {
            if (o.orderId.equalsIgnoreCase(orderId) && !"Completed".equals(o.status)) {
                return o;
            }
        }
        throw new SystemException("Order not found or already completed.");
    }

    public String getNextOrderStatus(Order order) {
        if ("Completed".equals(order.status)) {
            throw new SystemException("Order not found or already completed.");
        }
        if ("Processing".equals(order.status)) {
            if ("Pick-up".equals(order.deliveryMethod)) {
                return "Ready for Pick-up";
            } else if ("Delivery".equals(order.deliveryMethod)) {
                return "Out for Delivery";
            }
            return "Completed";
        }
        if ("Ready for Pick-up".equals(order.status) || "Out for Delivery".equals(order.status)) {
            return "Completed";
        }
        throw new SystemException("Order not found or already completed.");
    }

    public void advanceOrderStatus(Order order) {
        order.status = getNextOrderStatus(order);
        storage.saveOrders();
    }

    public List<Rental> getUnreturnedRentals() {
        List<Rental> result = new ArrayList<>();
        for (Rental r : storage.rentals) {
            if (r.returnDate == null || r.returnDate.isEmpty()) {
                result.add(r);
            }
        }
        return result;
    }

    public Rental requireRentalById(String rentalId) {
        for (Rental r : storage.rentals) {
            if (r.rentalId.equalsIgnoreCase(rentalId)) {
                return r;
            }
        }
        throw new SystemException("Rental not found.");
    }

    public void markRentalReturned(Rental rental) {
        if ("Returned".equals(rental.status) || (rental.returnDate != null && !rental.returnDate.isEmpty())) {
            throw new SystemException("This rental has already been returned.");
        }
        rental.returnDate = today();
        rental.status = "Returned";

        Game g = findGameByIdIncludingDelisted(rental.gameId);
        if (g != null && !"Digital".equals(g.format)) {
            g.stock += 1;
            if ("Out of Stock".equals(g.status)) {
                g.status = "Available";
            }
        }

        storage.saveRentals();
        storage.saveGames();
    }

    public List<User> getCustomers() {
        List<User> result = new ArrayList<>();
        for (User u : storage.users) {
            if (!"admin".equals(u.role)) {
                result.add(u);
            }
        }
        return result;
    }

    public User requireCustomerById(String userId) {
        for (User u : storage.users) {
            if (!"admin".equals(u.role) && u.userId.equalsIgnoreCase(userId)) {
                return u;
            }
        }
        throw new SystemException("Customer not found.");
    }

    public void deactivateCustomer(User customer) {
        if ("Deactivated".equals(customer.status)) {
            throw new SystemException("This account is already deactivated.");
        }
        customer.status = "Deactivated";
        storage.saveUsers();
    }

    public static class SalesRentalSummary {
        public final int ordersPlaced;
        public final double salesTotal;
        public final double rentalIncome;
        public final double totalIncome;
        public final int activeRentals;
        public final int overdueRentals;
        public final int returnedRentals;

        public SalesRentalSummary(int ordersPlaced, double salesTotal, double rentalIncome,
                                  double totalIncome, int activeRentals, int overdueRentals,
                                  int returnedRentals) {
            this.ordersPlaced = ordersPlaced;
            this.salesTotal = salesTotal;
            this.rentalIncome = rentalIncome;
            this.totalIncome = totalIncome;
            this.activeRentals = activeRentals;
            this.overdueRentals = overdueRentals;
            this.returnedRentals = returnedRentals;
        }
    }

    public SalesRentalSummary getSalesAndRentalSummary() {
        int ordersPlaced = storage.orders.size();

        double salesTotal = 0.0;
        double rentalIncome = 0.0;
        for (OrderItem item : storage.orderItems) {
            if ("BUY".equals(item.mode)) {
                salesTotal += item.lineTotal;
            } else if ("RENT".equals(item.mode)) {
                rentalIncome += item.lineTotal;
            }
        }
        double totalIncome = salesTotal + rentalIncome;

        int activeRentals = 0;
        int overdueRentals = 0;
        int returnedRentals = 0;
        for (Rental r : storage.rentals) {
            if ("Returned".equals(r.status) || (r.returnDate != null && !r.returnDate.isEmpty())) {
                returnedRentals++;
            } else if ("Overdue".equals(getEffectiveRentalStatus(r))) {
                overdueRentals++;
            } else {
                activeRentals++;
            }
        }

        return new SalesRentalSummary(
                ordersPlaced, salesTotal, rentalIncome, totalIncome,
                activeRentals, overdueRentals, returnedRentals
        );
    }
}