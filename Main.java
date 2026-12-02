import java.io.*;
import java.util.*;

/**
 * Movie Ticket Booking - PS No. 15
 * Concepts: 2D Array, PriorityQueue, HashMap (hashing), Sorting, Methods, File Handling
 */
public class Main {

    // ---------- Data classes ----------
    static class Booking {
        String id, name, seat;
        Booking(String id, String name, String seat) { this.id = id; this.name = name; this.seat = seat; }
    }

    static class Customer {
        String name; boolean gold; long order;   // order = arrival time (FIFO inside same priority)
        Customer(String name, boolean gold, long order) { this.name = name; this.gold = gold; this.order = order; }
        String type() { return gold ? "Gold" : "Regular"; }
    }

    // ---------- Global state ----------
    static final int ROWS = 5, COLS = 5;
    static final String FILE = "tickets.txt";
    static String[][] hall = new String[ROWS][COLS];               // null = free, else booking ID
    static HashMap<String, Booking> bookings = new HashMap<>();    // ID -> Booking
    static PriorityQueue<Customer> waiting = new PriorityQueue<>((a, b) -> {
        if (a.gold != b.gold) return a.gold ? -1 : 1;              // Gold first
        return Long.compare(a.order, b.order);                     // then earliest arrival
    });
    static int nextId = 101;
    static long counter = 0;
    static Scanner sc = new Scanner(System.in);

    // ---------- Helpers ----------
    static String seatName(int r, int c) { return "" + (char) ('A' + r) + (c + 1); }

    /** Returns {row, col} or null if the seat text is invalid. */
    static int[] parseSeat(String s) {
        s = s.trim().toUpperCase();
        if (s.length() != 2) return null;
        int r = s.charAt(0) - 'A', c = s.charAt(1) - '1';
        if (r < 0 || r >= ROWS || c < 0 || c >= COLS) return null;
        return new int[]{r, c};
    }

    static boolean isFull() {
        for (String[] row : hall) for (String s : row) if (s == null) return false;
        return true;
    }

    static String newId() { return "T" + (nextId++); }

    // ---------- Features ----------
    static void viewSeats() {
        System.out.println("\n        Seats  1  2  3  4  5");
        System.out.println("        --------SCREEN--------");
        for (int r = 0; r < ROWS; r++) {
            System.out.print("          " + (char) ('A' + r) + "   ");
            for (int c = 0; c < COLS; c++) System.out.print(hall[r][c] == null ? "[ ]" : "[X]");
            System.out.println();
        }
        System.out.println("   [ ] = free   [X] = booked");
    }

    static void bookSeat() {
        System.out.print("Name: ");
        String name = sc.nextLine().trim();
        if (name.isEmpty()) { System.out.println("Name cannot be empty."); return; }

        if (isFull()) {                                   // hall full -> waiting list
            System.out.print("Hall full. Membership (G = Gold, R = Regular): ");
            boolean gold = sc.nextLine().trim().toUpperCase().startsWith("G");
            Customer c = new Customer(name, gold, counter++);
            waiting.add(c);
            System.out.println("Hall full. " + name + " added to waiting list (" + c.type() + ").");
            return;
        }
        System.out.print("Seat (e.g. B3): ");
        int[] p = parseSeat(sc.nextLine());
        if (p == null) { System.out.println("Invalid seat. Choose rows A-E and seats 1-5."); return; }
        if (hall[p[0]][p[1]] != null) { System.out.println("Seat " + seatName(p[0], p[1]) + " is already booked."); return; }

        String id = newId();
        hall[p[0]][p[1]] = id;
        bookings.put(id, new Booking(id, name, seatName(p[0], p[1])));
        System.out.println("Booking confirmed. ID: " + id + " | " + name + " | Seat " + seatName(p[0], p[1]));
        if (isFull()) System.out.println("Hall is now full.");
    }

    static void cancelBooking() {
        System.out.print("Booking ID: ");
        String id = sc.nextLine().trim().toUpperCase();
        Booking b = bookings.get(id);                     // O(1) hash lookup
        if (b == null) { System.out.println("Booking ID not found."); return; }
        bookings.remove(id);
        int[] p = parseSeat(b.seat);
        hall[p[0]][p[1]] = null;
        System.out.println("Booking " + id + " cancelled.");

        if (!waiting.isEmpty()) {                         // give seat to highest-priority customer
            Customer c = waiting.poll();
            String nid = newId();
            hall[p[0]][p[1]] = nid;
            bookings.put(nid, new Booking(nid, c.name, b.seat));
            System.out.println("Seat " + b.seat + " given to " + c.name + " (" + c.type() + "). New ID: " + nid);
        }
    }

    static void viewWaiting() {
        if (waiting.isEmpty()) { System.out.println("Waiting list is empty."); return; }
        List<Customer> list = new ArrayList<>(waiting);
        list.sort(waiting.comparator());                  // sorted view of the queue
        System.out.println("Waiting list (in serving order):");
        int i = 1;
        for (Customer c : list) System.out.println(" " + i++ + ". " + c.name + " (" + c.type() + ")");
    }

    static void viewBookings() {
        if (bookings.isEmpty()) { System.out.println("No bookings yet."); return; }
        List<Booking> list = new ArrayList<>(bookings.values());
        list.sort((a, b) -> Integer.parseInt(a.id.substring(1)) - Integer.parseInt(b.id.substring(1)));
        for (Booking b : list) System.out.println(b.id + " | " + b.name + " | Seat " + b.seat);
    }

    // ---------- File handling ----------
    // Format:  B,ID,Name,Seat   W,Name,G/R,Order   N,nextId
    static void save() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE))) {
            pw.println("N," + nextId);
            for (Booking b : bookings.values()) pw.println("B," + b.id + "," + b.name + "," + b.seat);
            for (Customer c : waiting) pw.println("W," + c.name + "," + (c.gold ? "G" : "R") + "," + c.order);
            System.out.println("Data saved to " + FILE);
        } catch (IOException e) { System.out.println("Could not save: " + e.getMessage()); }
    }

    static void load() {
        File f = new File(FILE);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] t = line.split(",");
                if (t[0].equals("N")) nextId = Integer.parseInt(t[1]);
                else if (t[0].equals("B")) {
                    bookings.put(t[1], new Booking(t[1], t[2], t[3]));
                    int[] p = parseSeat(t[3]);
                    hall[p[0]][p[1]] = t[1];
                } else if (t[0].equals("W")) {
                    long o = Long.parseLong(t[3]);
                    waiting.add(new Customer(t[1], t[2].equals("G"), o));
                    counter = Math.max(counter, o + 1);
                }
            }
            System.out.println("Loaded " + bookings.size() + " booking(s) and " + waiting.size() + " waiting customer(s).");
        } catch (Exception e) { System.out.println("Could not read " + FILE + ": " + e.getMessage()); }
    }

    // ---------- Main ----------
    public static void main(String[] args) {
        load();
        while (true) {
            System.out.println("\n===== MOVIE TICKET BOOKING =====");
            System.out.println("1. View seats\n2. Book seat\n3. Cancel booking\n4. View waiting list\n5. View all bookings\n6. Save & Exit");
            System.out.print("Choose: ");
            if (!sc.hasNextLine()) { save(); break; }
            String ch = sc.nextLine().trim();
            switch (ch) {
                case "1": viewSeats(); break;
                case "2": bookSeat(); break;
                case "3": cancelBooking(); break;
                case "4": viewWaiting(); break;
                case "5": viewBookings(); break;
                case "6": save(); return;
                default: System.out.println("Invalid option. Enter 1-6.");
            }
        }
    }
}
