package com.stocktrading.service;

import com.stocktrading.model.User;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * User Manager – handles registration, login, and persistent storage of user data.
 * Persists user objects to disk using Java Object Serialization (File I/O).
 */
public class UserManager {

    private static final String DATA_DIR  = "data";
    private static final String USERS_FILE = DATA_DIR + File.separator + "users.dat";

    private final Map<String, User> users = new HashMap<>();
    private User loggedInUser = null;
    private int  userIdCounter = 1;

    public UserManager() {
        createDataDirectory();
        loadUsers();
    }

    // ── Registration & Authentication ─────────────────────────────────────────

    /**
     * Registers a new user. Throws if username already taken.
     */
    public User register(String username, String password, double initialDeposit) {
        if (username == null || username.isBlank())
            throw new IllegalArgumentException("Username cannot be empty.");
        if (password == null || password.length() < 4)
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        if (initialDeposit < 100)
            throw new IllegalArgumentException("Minimum initial deposit is $100.");
        if (users.containsKey(username.toLowerCase()))
            throw new IllegalArgumentException("Username '" + username + "' is already taken.");

        String userId = String.format("USR-%04d", userIdCounter++);
        User newUser  = new User(userId, username, password, initialDeposit);
        users.put(username.toLowerCase(), newUser);
        saveUsers();
        return newUser;
    }

    /**
     * Authenticates a user. Returns the user on success.
     */
    public User login(String username, String password) {
        User user = users.get(username.toLowerCase());
        if (user == null)
            throw new IllegalArgumentException("No account found for username: " + username);
        if (!user.authenticate(password))
            throw new IllegalArgumentException("Incorrect password.");
        loggedInUser = user;
        return user;
    }

    public void logout() {
        loggedInUser = null;
    }

    public User getLoggedInUser()  { return loggedInUser; }
    public boolean isLoggedIn()    { return loggedInUser != null; }

    /** Looks up a user by username (case-insensitive). Returns null if not found. */
    public User getUserByUsername(String username) {
        if (username == null) return null;
        return users.get(username.toLowerCase());
    }

    // ── Persistence (File I/O) ────────────────────────────────────────────────

    /**
     * Persists all user data to disk via Java Object Serialization.
     */
    @SuppressWarnings("unchecked")
    public void saveUsers() {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new BufferedOutputStream(new FileOutputStream(USERS_FILE)))) {
            oos.writeInt(userIdCounter);
            oos.writeObject(users);
            System.out.println("  [DATA] User data saved successfully.");
        } catch (IOException e) {
            System.err.println("  [ERROR] Failed to save user data: " + e.getMessage());
        }
    }

    /**
     * Loads user data from disk. Silently starts fresh if no file exists.
     */
    @SuppressWarnings("unchecked")
    private void loadUsers() {
        File file = new File(USERS_FILE);
        if (!file.exists()) return;

        try (ObjectInputStream ois = new ObjectInputStream(
                new BufferedInputStream(new FileInputStream(file)))) {
            userIdCounter = ois.readInt();
            Map<String, User> loaded = (Map<String, User>) ois.readObject();
            users.putAll(loaded);
            System.out.println("  [DATA] Loaded " + users.size() + " user account(s) from disk.");
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("  [WARN] Could not load user data: " + e.getMessage());
        }
    }

    private void createDataDirectory() {
        Path dir = Paths.get(DATA_DIR);
        if (!Files.exists(dir)) {
            try {
                Files.createDirectories(dir);
            } catch (IOException e) {
                System.err.println("  [ERROR] Could not create data directory: " + e.getMessage());
            }
        }
    }

    public Collection<User> getAllUsers() {
        return users.values();
    }

    public boolean usernameExists(String username) {
        return users.containsKey(username.toLowerCase());
    }
}
