import java.sql.*;
import java.util.*;
import java.text.SimpleDateFormat;
import java.util.Date;

class LinkedListBr {
    class Node {
        BusRoute data;
        Node next;

        Node(BusRoute data) {
            this.data = data;
            this.next = null;
        }
    }

    Node first;

    void add(BusRoute data) {
        Node n = new Node(data);
        if (first == null) {
            first = n;
        } else {
            Node current = first;
            while (current.next != null) {
                current = current.next;
            }
            current.next = n;
        }
    }

    void printList() {
        Node current = first;
        while (current != null) {
            System.out.println(current.data);
            current = current.next;
            System.out.println("-------------------------------------");
        }
    }

    BusRoute findRoute(String startLocation, String endLocation) {
        Node current = first;
        while (current != null) {
            if (current.data.getStartLocation().equalsIgnoreCase(startLocation) &&
                    current.data.getEndLocation().equalsIgnoreCase(endLocation)) {
                return current.data;
            }
            current = current.next;
        }
        return null;
    }
}

class BusRoute {
    private String busId;
    private String startLocation;
    private String endLocation;
    private double charge;

    BusRoute(String busId, String startLocation, String endLocation, double charge) {
        this.busId = busId;
        this.startLocation = startLocation;
        this.endLocation = endLocation;
        this.charge = charge;
    }

    public String getStartLocation() {
        return startLocation;
    }

    public String getEndLocation() {
        return endLocation;
    }

    public double getCharge() {
        return charge;
    }

    @Override
    public String toString() {
        return "Bus ID: " + busId +
                "\nRoute: " + startLocation + " to " + endLocation +
                "\nCharge: " + charge + " Rs";
    }
}

public class BRTS {

    static Connection con;
    static Scanner sc = new Scanner(System.in);
    String startLocation, endLocation;
    LinkedListBr busRoutesList = new LinkedListBr();

    public static void main(String[] args) throws Exception {
        String dburl = "jdbc:mysql://localhost:3306/BR";
        String dbuser = "root";
        String dbpass = "";
        String driver = "com.mysql.cj.jdbc.Driver";

        Class.forName(driver);
        con = DriverManager.getConnection(dburl, dbuser, dbpass);
        if (con != null)
            System.out.println("Connection established successfully.");
        else
            System.out.println("Failed to establish connection.");

        BRTS portal = new BRTS();
        portal.loadBusRoutes();
        portal.mainMenu();
    }

    void mainMenu() throws SQLException {
        int choice;
        do {
            System.out.println();
            System.out.println("╔═════════════════════════════════════════════╗");
            System.out.println("║          Welcome to the BRTS Portal         ║");
            System.out.println("╚═════════════════════════════════════════════╝");
            System.out.println("\n1. Registered User");
            System.out.println("2. Non-Registered User");
            System.out.println("3. Bus Routes");
            System.out.println("4. Exit");
            System.out.print("\nEnter Your Choice: ");
            choice = sc.nextInt();

            switch (choice) {
                case 1:
                    checkUser();
                    break;
                case 2:
                    nonRegisterUserMenu();
                    break;
                case 3:
                    System.out.println();
                    System.out.println("1. Know About All Bus Routes");
                    System.out.println("2. Search Bus Routes by Partial Location Names");
                    System.out.print("Enter Your Choice: ");
                    int ch = sc.nextInt();
                    System.out.println();

                    switch (ch) {
                        case 1:
                            displayBusRoutes();
                            break;
                        case 2:
                            searchRoutesByPartialName();
                            break;
                        default:
                            System.out.println("Enter a valid choice!");
                    }
                    break;
                case 4:
                    System.out.println("Exiting...");
                    con.close();
                    System.exit(0);
                    break;
                default:
                    System.out.println("Enter a valid choice!");
            }
        } while (true);
    }

    void checkUser() throws SQLException {
        System.out.print("Enter your name: ");
        String name = sc.next();
        System.out.print("Enter your card number: ");
        String cardNumber = sc.next();

        String checkUserSQL = "SELECT * FROM registered_user WHERE card_number = ?";
        PreparedStatement pstmt = con.prepareStatement(checkUserSQL);
        pstmt.setString(1, cardNumber);
        ResultSet rs = pstmt.executeQuery();

        if (rs.next()) {
            userMenu(cardNumber);
        } else {
            System.out.println("Card number doesn't exist. Redirecting to registration...");
            nonRegisterUserMenu();
        }
    }

    void registerUserMenu() throws SQLException {
        System.out.print("Enter your name: ");
        String name = sc.next();
        System.out.print("Are you a student? (yes/no): ");
        String isStudentStr = sc.next();
        boolean isStudent = isStudentStr.equalsIgnoreCase("yes");

        String cardNumber = generateCardNumber();
        double initialBalance = isStudent ? 2000 : 3500;
        Date expiryDate = new Date(System.currentTimeMillis() + 180L * 24 * 60 * 60 * 1000);

        String insertUserSQL = "INSERT INTO registered_user (name, card_number) VALUES (?, ?)";
        PreparedStatement pst = con.prepareStatement(insertUserSQL);
        pst.setString(1, name);
        pst.setString(2, cardNumber);
        pst.executeUpdate();

        String insertCardSQL = "INSERT INTO card_details (card_number, balance, expiry_date, is_student) VALUES (?, ?, ?, ?)";
        pst = con.prepareStatement(insertCardSQL);
        pst.setString(1, cardNumber);
        pst.setDouble(2, initialBalance);
        pst.setDate(3, new java.sql.Date(expiryDate.getTime()));
        pst.setBoolean(4, isStudent);
        pst.executeUpdate();

        System.out.println("Registration successful! Your card number is " + cardNumber);
        userMenu(cardNumber);
    }

    void nonRegisterUserMenu() throws SQLException {
        System.out.print("Do you want to register? (yes/no): ");
        String registerChoice = sc.next();
        if (registerChoice.equalsIgnoreCase("yes")) {
            registerUserMenu();
        } else {
            bookTicket(false, null);
        }
    }

    void userMenu(String cardNumber) throws SQLException {
        System.out.println("\nWelcome, registered user!");
        String userName = getUserNameByCard(cardNumber);
        bookTicket(true, cardNumber);
    }

    String getUserNameByCard(String cardNumber) throws SQLException {
        String sql = "SELECT name FROM registered_user WHERE card_number = ?";
        PreparedStatement pst = con.prepareStatement(sql);
        pst.setString(1, cardNumber);
        ResultSet rs = pst.executeQuery();
        if (rs.next()) {
            return rs.getString("name");
        } else {
            return "Unknown";
        }
    }

    void saveRegisteredUserTravelHistory(String name, String cardNumber, String startLocation, String endLocation, double charge, int feedback) throws SQLException {
        String insertSQL = "INSERT INTO registered_user_travelhistory (name, card_number, current_location, destination_location, charge, feedback) VALUES (?, ?, ?, ?, ?, ?)";
        PreparedStatement pst = con.prepareStatement(insertSQL);
        pst.setString(1, name);
        pst.setString(2, cardNumber);
        pst.setString(3, startLocation);
        pst.setString(4, endLocation);
        pst.setDouble(5, charge);
        pst.setInt(6, feedback);
        pst.executeUpdate();
        System.out.println("Transaction recorded for registered user.");
    }

    void saveUnRegisteredUserTravelHistory(String startLocation, String endLocation, double charge, int feedback) throws SQLException {
        String insertSQL = "INSERT INTO unregistered_user_travelhistory (current_location, destination_location, charge, feedback) VALUES (?, ?, ?, ?)";
        PreparedStatement pst = con.prepareStatement(insertSQL);
        pst.setString(1, startLocation);
        pst.setString(2, endLocation);
        pst.setDouble(3, charge);
        pst.setInt(4, feedback);
        pst.executeUpdate();
        System.out.println("Transaction recorded for Unregistered user.");
    }

    void searchRoutesByPartialName() {
        System.out.println("Select a location to search for bus routes:");
        System.out.println("Press [1] for Naroda Gam");
        System.out.println("Press [2] for Sanand Circle");
        System.out.println("Press [3] for Iskcon Temple");
        System.out.print("Enter your choice: ");
        int locationChoice = sc.nextInt();

        String selectedLocation = null;
        switch (locationChoice) {
            case 1:
                selectedLocation = "Naroda Gam";
                break;
            case 2:
                selectedLocation = "Sanand Circle";
                break;
            case 3:
                selectedLocation = "Iskcon Temple";
                break;
            default:
                System.out.println("Invalid choice!");
                return;
        }

        LinkedListBr.Node current = busRoutesList.first;
        boolean found = false;

        System.out.println();
        System.out.println("========================================");
        System.out.println("        *** Matching Bus Routes ***     ");
        System.out.println("========================================");

        while (current != null) {
            if (current.data.getStartLocation().equalsIgnoreCase(selectedLocation) ||
                    current.data.getEndLocation().equalsIgnoreCase(selectedLocation)) {
                System.out.println(current.data);
                System.out.println("-----------------------------------");
                found = true;
            }
            current = current.next;
        }

        if (!found) {
            System.out.println("No routes found for the selected location: " + selectedLocation);
        }
    }

    void bookTicket(boolean isRegisteredUser, String cardNumber) throws SQLException {
        System.out.println("Press [1] for Naroda Gam");
        System.out.println("Press [2] for Sanand Circle");
        System.out.println("Press [3] for Iskcon Temple");
        System.out.print("Enter Your Current Location: ");
        int ch1 = sc.nextInt();
        System.out.print("Enter Your Destination Location: ");
        int ch2 = sc.nextInt();

        if (ch1 == 1 && ch2 == 2) {
            startLocation = "Naroda Gam";
            endLocation = "Sanand Circle";
        } else if (ch1 == 1 && ch2 == 3) {
            startLocation = "Naroda Gam";
            endLocation = "Iskcon Temple";
        } else if (ch1 == 2 && ch2 == 1) {
            startLocation = "Sanand Circle";
            endLocation = "Naroda Gam";
        } else if (ch1 == 2 && ch2 == 3) {
            startLocation = "Sanand Circle";
            endLocation = "Iskcon Temple";
        } else if (ch1 == 3 && ch2 == 1) {
            startLocation = "Iskcon Temple";
            endLocation = "Naroda Gam";
        } else if (ch1 == 3 && ch2 == 2) {
            startLocation = "Iskcon Temple";
            endLocation = "Sanand Circle";
        } else {
            System.out.println("Invalid choice!");
            return;
        }

        double charge = getCharge(startLocation, endLocation);
        System.out.println("Your Payable Charge Is: " + charge + " Rs");

        if (isRegisteredUser) {
            handlePaymentByCard(cardNumber, charge);
        } else {
            handlePaymentByCash(charge);
        }
    }

    double getCharge(String startLocation, String endLocation) throws SQLException {
        BusRoute route = busRoutesList.findRoute(startLocation, endLocation);
        if (route != null) {
            return route.getCharge();
        } else {
            System.out.println("Route not found.");
            return -1;
        }
    }

    void handlePaymentByCard(String cardNumber, double charge) throws SQLException {
        System.out.print("Enter your card number: ");
        String enteredCardNumber = sc.next();
        if (enteredCardNumber.equals(cardNumber)) {
            String sql = "SELECT balance FROM card_details WHERE card_number = ?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, cardNumber);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                double balance = rs.getDouble("balance");
                if (balance >= charge) {
                    balance -= charge;
                    String updateSQL = "UPDATE card_details SET balance = ? WHERE card_number = ?";
                    pst = con.prepareStatement(updateSQL);
                    pst.setDouble(1, balance);
                    pst.setString(2, cardNumber);
                    pst.executeUpdate();

                    System.out.println("Payment successful! Your new balance is " + balance + " Rs");
                    printTicket(startLocation, endLocation, charge, true, cardNumber);
                } else {
                    System.out.println("Insufficient balance on your card!");
                }
            }
        } else {
            System.out.println("Invalid card number!");
        }
    }

    void handlePaymentByCash(double charge) throws SQLException {
        System.out.println("Please pay " + charge + " Rs by cash.");
        System.out.println("Payment successful!");
        printTicket(startLocation, endLocation, charge, false, null);
    }

    void printTicket(String startLocation, String endLocation, double charge, boolean isRegisteredUser, String cardNumber) throws SQLException {
        SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        Date date = new Date();
        System.out.println("=========================================");
        System.out.println("            *** BRTS Ticket ***         ");
        System.out.println("=========================================");
        System.out.println("Date & Time          : " + formatter.format(date));
        System.out.println("Current Location     : " + startLocation);
        System.out.println("Destination Location : " + endLocation);
        System.out.println("Charge               : " + charge + " Rs");
        System.out.println();
        System.out.println("      Thank you. Have a Nice Trip.");
        System.out.println("=========================================");

        System.out.print("Do you want to provide feedback? (yes/no): ");
        String feedbackChoice = sc.next();
        int rating = -1;
        if (feedbackChoice.equalsIgnoreCase("yes")) {
            System.out.print("Please rate your experience out of 5: ");
            rating = sc.nextInt();
            System.out.println("Thank you for your feedback!");
        }

        if (isRegisteredUser) {
            String userName = getUserNameByCard(cardNumber);
            saveRegisteredUserTravelHistory(userName, cardNumber, startLocation, endLocation, charge, rating);
        } else {
            saveUnRegisteredUserTravelHistory(startLocation, endLocation, charge, rating);
        }
    }

    void displayBusRoutes() {
        System.out.println("========================================");
        System.out.println("        *** Buses and Routes ***         ");
        System.out.println("========================================");
        busRoutesList.printList();
    }

    void loadBusRoutes() throws SQLException {
        String sql = "SELECT * FROM bus_routes";
        Statement stmt = con.createStatement();
        ResultSet rs = stmt.executeQuery(sql);
        while (rs.next()) {
            String busId = rs.getString("bus_id");
            String startLocation = rs.getString("start_location");
            String endLocation = rs.getString("end_location");
            double charge = rs.getDouble("charge");
            BusRoute route = new BusRoute(busId, startLocation, endLocation, charge);
            busRoutesList.add(route);
        }
    }

    String generateCardNumber() {
        Random rand = new Random();
        StringBuilder cardNumber = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            cardNumber.append(rand.nextInt(10));
        }
        return cardNumber.toString();
    }
}
