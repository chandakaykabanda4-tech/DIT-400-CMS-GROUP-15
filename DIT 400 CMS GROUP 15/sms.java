import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class sms {

	// Data directory and CSV files
	private static final String DATA_DIR = "data";
	private static final String USERS_CSV = DATA_DIR + File.separator + "users.csv"; // id,name,role,password
	private static final String COURSES_CSV = DATA_DIR + File.separator + "courses.csv"; // code,title,units,description

	// Simple in-memory session
	private static class Session {
		String userId;
		String userName;
		String role; // STUDENT or STAFF
		boolean isLoggedIn() { return userId != null; }
	}

	private static class User {
		String id; // unique
		String name;
		String role; // STUDENT or STAFF
		String password; // pin or password
	}

	private static class Course {
		String code; // unique course code
		String title;
		String units; // keep as string for simplicity
		String description;
	}

	public static void main(String[] args) {
		ensureStorage();
		Scanner scanner = new Scanner(System.in);
		Session session = new Session();
		while (true) {
			if (!session.isLoggedIn()) {
				showWelcomeMenu();
				String choice = prompt(scanner, "Choose option: ");
				switch (choice) {
					case "1":
						register(scanner);
						break;
					case "2":
						login(scanner, session);
						break;
					case "0":
						println("Goodbye!");
						return;
					default:
						println("Invalid option.");
				}
			} else {
				if ("STAFF".equalsIgnoreCase(session.role)) {
					showStaffMenu(session);
					String choice = prompt(scanner, "Choose option: ");
					switch (choice) {
						case "1":
							addCourse(scanner);
							break;
						case "2":
							searchCourses(scanner);
							break;
						case "3":
							updateCourse(scanner);
							break;
						case "4":
							deleteCourse(scanner);
							break;
						case "9":
							logout(session);
							break;
						default:
							println("Invalid option.");
					}
				} else {
					showStudentMenu(session);
					String choice = prompt(scanner, "Choose option: ");
					switch (choice) {
						case "1":
							searchCourses(scanner);
							break;
						case "9":
							logout(session);
							break;
						default:
							println("Invalid option.");
					}
				}
			}
		}
	}

	// Menus
	private static void showWelcomeMenu() {
		println("\n=== Student Management System ===");
		println("1) Register");
		println("2) Login");
		println("0) Exit");
	}

	private static void showStaffMenu(Session session) {
		println("\n=== Staff Menu (" + session.userName + ") ===");
		println("1) Add Course");
		println("2) Search Courses");
		println("3) Update Course");
		println("4) Delete Course");
		println("9) Logout");
	}

	private static void showStudentMenu(Session session) {
		println("\n=== Student Menu (" + session.userName + ") ===");
		println("1) Search Courses");
		println("9) Logout");
	}

	// Registration & Login
	private static void register(Scanner scanner) {
		println("\n--- Register ---");
		String id = prompt(scanner, "Enter ID: ");
		String name = prompt(scanner, "Enter Name: ");
		String role = prompt(scanner, "Enter Role (STUDENT/STAFF): ").toUpperCase();
		if (!role.equals("STUDENT") && !role.equals("STAFF")) {
			println("Invalid role. Must be STUDENT or STAFF.");
			return;
		}
		String password = prompt(scanner, "Enter PIN/Password: ");

		Map<String, User> users = readUsers();
		if (users.containsKey(id)) {
			println("User already registered.");
			return;
		}
		User u = new User();
		u.id = id; u.name = name; u.role = role; u.password = password;
		users.put(id, u);
		writeUsers(users);
		println("Registration successful.");
	}

	private static void login(Scanner scanner, Session session) {
		println("\n--- Login ---");
		String id = prompt(scanner, "Enter ID: ");
		String password = prompt(scanner, "Enter PIN/Password: ");
		Map<String, User> users = readUsers();
		User u = users.get(id);
		if (u == null) {
			println("Wrong ID or not registered.");
			return;
		}
		if (!u.password.equals(password)) {
			println("Wrong PIN/Password.");
			return;
		}
		session.userId = u.id;
		session.userName = u.name;
		session.role = u.role;
		println("Login successful as " + u.role + ".");
	}

	private static void logout(Session session) {
		session.userId = null;
		session.userName = null;
		session.role = null;
		println("Logged out.");
	}

	// Course operations (Staff add/update/delete; both can search)
	private static void addCourse(Scanner scanner) {
		println("\n--- Add Course ---");
		String code = prompt(scanner, "Course Code: ").toUpperCase();
		String title = prompt(scanner, "Title: ");
		String units = prompt(scanner, "Units: ");
		String description = prompt(scanner, "Description: ");
		Map<String, Course> courses = readCourses();
		if (courses.containsKey(code)) {
			println("Course already exists.");
			return;
		}
		Course c = new Course();
		c.code = code; c.title = title; c.units = units; c.description = description;
		courses.put(code, c);
		writeCourses(courses);
		println("Course added.");
	}

	private static void searchCourses(Scanner scanner) {
		println("\n--- Search Courses ---");
		String query = prompt(scanner, "Enter code/title keyword (empty = list all): ").trim().toLowerCase();
		Map<String, Course> courses = readCourses();
		List<Course> results = new ArrayList<>();
		for (Course c : courses.values()) {
			if (query.isEmpty() || c.code.toLowerCase().contains(query) || c.title.toLowerCase().contains(query)) {
				results.add(c);
			}
		}
		if (results.isEmpty()) {
			println("No courses found.");
			return;
		}
		println("Found " + results.size() + " course(s):");
		for (Course c : results) {
			println(c.code + " | " + c.title + " | Units: " + c.units + " | " + c.description);
		}
	}

	private static void updateCourse(Scanner scanner) {
		println("\n--- Update Course ---");
		String code = prompt(scanner, "Enter existing Course Code: ").toUpperCase();
		Map<String, Course> courses = readCourses();
		Course c = courses.get(code);
		if (c == null) {
			println("Course not found.");
			return;
		}
		String title = prompt(scanner, "New Title (leave empty to keep): ");
		String units = prompt(scanner, "New Units (leave empty to keep): ");
		String description = prompt(scanner, "New Description (leave empty to keep): ");
		if (!title.trim().isEmpty()) c.title = title;
		if (!units.trim().isEmpty()) c.units = units;
		if (!description.trim().isEmpty()) c.description = description;
		courses.put(code, c);
		writeCourses(courses);
		println("Course updated.");
	}

	private static void deleteCourse(Scanner scanner) {
		println("\n--- Delete Course ---");
		String code = prompt(scanner, "Enter Course Code: ").toUpperCase();
		Map<String, Course> courses = readCourses();
		if (!courses.containsKey(code)) {
			println("Course not found.");
			return;
		}
		courses.remove(code);
		writeCourses(courses);
		println("Course deleted.");
	}

	// CSV storage helpers
	private static void ensureStorage() {
		try {
			Path dir = Paths.get(DATA_DIR);
			if (!Files.exists(dir)) {
				Files.createDirectories(dir);
			}
			File usersFile = new File(USERS_CSV);
			if (!usersFile.exists()) {
				try (BufferedWriter bw = new BufferedWriter(new FileWriter(usersFile))) {
					bw.write("id,name,role,password\n");
				}
			}
			File coursesFile = new File(COURSES_CSV);
			if (!coursesFile.exists()) {
				try (BufferedWriter bw = new BufferedWriter(new FileWriter(coursesFile))) {
					bw.write("code,title,units,description\n");
				}
			}
		} catch (IOException e) {
			println("Failed to initialize storage: " + e.getMessage());
			System.exit(1);
		}
	}

	private static Map<String, User> readUsers() {
		Map<String, User> map = new HashMap<>();
		try (BufferedReader br = new BufferedReader(new FileReader(USERS_CSV))) {
			String line;
			boolean first = true;
			while ((line = br.readLine()) != null) {
				if (first) { first = false; continue; }
				String[] parts = parseCsvLine(line, 4);
				if (parts == null) continue;
				User u = new User();
				u.id = parts[0]; u.name = parts[1]; u.role = parts[2]; u.password = parts[3];
				map.put(u.id, u);
			}
		} catch (IOException e) {
			println("Error reading users: " + e.getMessage());
		}
		return map;
	}

	private static void writeUsers(Map<String, User> users) {
		try (BufferedWriter bw = new BufferedWriter(new FileWriter(USERS_CSV))) {
			bw.write("id,name,role,password\n");
			for (User u : users.values()) {
				bw.write(escape(u.id) + "," + escape(u.name) + "," + escape(u.role) + "," + escape(u.password) + "\n");
			}
		} catch (IOException e) {
			println("Error writing users: " + e.getMessage());
		}
	}

	private static Map<String, Course> readCourses() {
		Map<String, Course> map = new HashMap<>();
		try (BufferedReader br = new BufferedReader(new FileReader(COURSES_CSV))) {
			String line;
			boolean first = true;
			while ((line = br.readLine()) != null) {
				if (first) { first = false; continue; }
				String[] parts = parseCsvLine(line, 4);
				if (parts == null) continue;
				Course c = new Course();
				c.code = parts[0]; c.title = parts[1]; c.units = parts[2]; c.description = parts[3];
				map.put(c.code, c);
			}
		} catch (IOException e) {
			println("Error reading courses: " + e.getMessage());
		}
		return map;
	}

	private static void writeCourses(Map<String, Course> courses) {
		try (BufferedWriter bw = new BufferedWriter(new FileWriter(COURSES_CSV))) {
			bw.write("code,title,units,description\n");
			for (Course c : courses.values()) {
				bw.write(escape(c.code) + "," + escape(c.title) + "," + escape(c.units) + "," + escape(c.description) + "\n");
			}
		} catch (IOException e) {
			println("Error writing courses: " + e.getMessage());
		}
	}

	// Minimal CSV helpers (commas and quotes)
	private static String escape(String value) {
		if (value == null) return "";
		boolean needQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
		String v = value.replace("\"", "\"\"");
		return needQuotes ? ("\"" + v + "\"") : v;
	}

	private static String[] parseCsvLine(String line, int expected) {
		List<String> cols = new ArrayList<>();
		StringBuilder sb = new StringBuilder();
		boolean inQuotes = false;
		for (int i = 0; i < line.length(); i++) {
			char ch = line.charAt(i);
			if (inQuotes) {
				if (ch == '\\') { // backslash, keep literal
					sb.append(ch);
				} else if (ch == '"') {
					if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
						sb.append('"');
						i++;
					} else {
						inQuotes = false;
					}
				} else {
					sb.append(ch);
				}
			} else {
				if (ch == '"') {
					inQuotes = true;
				} else if (ch == ',') {
					cols.add(sb.toString());
					sb.setLength(0);
				} else {
					sb.append(ch);
				}
			}
		}
		cols.add(sb.toString());
		if (cols.size() != expected) return null;
		return cols.toArray(new String[0]);
	}

	// IO helpers
	private static void println(String s) { System.out.println(s); }
	private static String prompt(Scanner scanner, String label) {
		System.out.print(label);
		return scanner.nextLine();
	}
}
