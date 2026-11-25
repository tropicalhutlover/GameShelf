
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Storage storage = new Storage();
        try {
            storage.loadAll();
        } catch (SystemException e) {
            System.out.println(e.getMessage());
            if (e.isFatal()) {
                System.exit(1);
            }
            return;
        }

        Logic logic = new Logic(storage);
        Scanner scanner = new Scanner(System.in);
        Menus menus = new Menus(logic, scanner);

        menus.printBanner();
        menus.startMenu();
    }
}