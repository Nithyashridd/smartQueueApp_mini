import java.util.List;
import java.util.Scanner;

public class SmartQueueApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final CustomerDAO customerDAO = new CustomerDAO();
    private static final TokenDAO tokenDAO = new TokenDAO();

    public static void main(String[] args) {

        while (true) {
            System.out.println("\n===== SMART QUEUE & TOKEN MANAGEMENT (2-TABLE) =====");
            System.out.println("1. Generate New Token (Create Customer + Token)");
            System.out.println("2. View Waiting Queue");
            System.out.println("3. Serve Next Token");
            System.out.println("4. Complete Currently Serving Token");
            System.out.println("5. View Today's Token Report");
            System.out.println("6. View All Customers (optional)");
            System.out.println("7. Exit");
            System.out.print("Enter your choice: ");

            int choice = readInt();

            switch (choice) {
                case 1:
                    generateTokenUI();
                    break;
                case 2:
                    viewWaitingQueueUI();
                    break;
                case 3:
                    serveNextTokenUI();
                    break;
                case 4:
                    completeServingTokenUI();
                    break;
                case 5:
                    tokenDAO.printTodayReport();
                    break;
                case 6:
                    customerDAO.viewAllCustomers();
                    break;
                case 7:
                    System.out.println("Exiting... Goodbye!");
                    return;
                default:
                    System.out.println("Invalid choice. Try again.");
            }
        }
    }

    private static int readInt() {
        while (!scanner.hasNextInt()) {
            System.out.print("Enter a valid number: ");
            scanner.next();
        }
        int n = scanner.nextInt();
        scanner.nextLine(); // consume newline
        return n;
    }

    // Option 1: Create customer + token
    private static void generateTokenUI() {
        System.out.print("Enter customer name: ");
        String name = scanner.nextLine().trim();
        if (name.isEmpty()) {
            name = "Unknown";
        }

        System.out.print("Enter customer type (NORMAL/PRIORITY): ");
        String type = scanner.nextLine().trim().toUpperCase();
        if (!type.equals("PRIORITY")) {
            type = "NORMAL";
        }

        // 1) Add customer
        int customerId = customerDAO.addCustomer(name, type);
        if (customerId == -1) {
            System.out.println("Failed to create customer. Token not generated.");
            return;
        }

        // 2) Create token for this customer
        tokenDAO.createToken(customerId, type);
    }

    // Option 2: View waiting queue
    private static void viewWaitingQueueUI() {
        List<Token> list = tokenDAO.getWaitingTokens();

        if (list.isEmpty()) {
            System.out.println("No waiting tokens.");
            return;
        }

        System.out.println("\n===== WAITING QUEUE =====");
        System.out.printf("%-5s %-8s %-15s %-10s %-20s%n",
                "ID", "Token", "Name", "Type", "Created At");

        for (Token t : list) {
            System.out.printf("%-5d %-8s %-15s %-10s %-20s%n",
                    t.tokenId,
                    t.tokenNumber,
                    t.customerName,
                    t.customerType,
                    t.createdAt != null ? t.createdAt.toString() : "-");
        }
    }

    // Option 3: Serve next token
    private static void serveNextTokenUI() {
        Token current = tokenDAO.getCurrentServingToken();
        if (current != null) {
            System.out.println("Already serving Token " + current.tokenNumber +
                    " (ID: " + current.tokenId + ", Name: " + current.customerName + ").");
            System.out.println("Complete it first before serving next.");
            return;
        }

        Token next = tokenDAO.getNextWaitingToken();
        if (next == null) {
            System.out.println("No waiting tokens to serve.");
            return;
        }

        System.out.println("Next token to serve: " + next.tokenNumber +
                " | Name: " + next.customerName +
                " | Type: " + next.customerType);
        tokenDAO.markTokenServing(next.tokenId);
    }

    // Option 4: Complete current serving token
    private static void completeServingTokenUI() {
        Token current = tokenDAO.getCurrentServingToken();
        if (current == null) {
            System.out.println("No token is currently in SERVING state.");
            return;
        }

        System.out.println("Completing token: " + current.tokenNumber +
                " (ID: " + current.tokenId + ", Name: " + current.customerName + ")");
        tokenDAO.markTokenCompleted(current.tokenId);
    }
}
