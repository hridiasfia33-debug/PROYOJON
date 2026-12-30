
package com.proyojon.app;

import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;

import java.sql.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class RequestController {

    private void ensureDb() {
        try {
            Class.forName("org.sqlite.JDBC");

            try (Connection c = Database.getConnection();
                 Statement s = c.createStatement()) {

                boolean hasUserId = false;

                try (ResultSet r = s.executeQuery("PRAGMA table_info(requests)")) {
                    while (r.next()) {
                        if ("user_id".equals(r.getString("name"))) {
                            hasUserId = true;
                        }
                    }
                }

                if (!hasUserId) {
                    s.executeUpdate(
                        "ALTER TABLE requests ADD COLUMN user_id INTEGER"
                    );
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Database initialization failed", e);
        }
    }

    private String required(Map<String, String> b, String key) {
        String value = b.getOrDefault(key, "").trim();

        if (value.isEmpty()) {
            throw new IllegalArgumentException(key + " is required");
        }

        return value;
    }

    private Integer loggedInUser(HttpSession session) {
        return (Integer) session.getAttribute("userId");
    }

    // REGISTER
    @PostMapping("/register")
    public Map<String, Object> register(
            @RequestBody Map<String, String> b) {

        String name = required(b, "name");
        String email = required(b, "email").toLowerCase();
        String password = required(b, "password");

        if (password.length() < 8) {
            return Map.of(
                "success", false,
                "message", "Password must be at least 8 characters"
            );
        }

        String hashedPassword = PasswordUtil.hashPassword(password);

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                 "INSERT INTO users(name,email,password) VALUES(?,?,?)")) {

            p.setString(1, name);
            p.setString(2, email);
            p.setString(3, hashedPassword);
            p.executeUpdate();

            return Map.of(
                "success", true,
                "message", "Account created successfully"
            );

        } catch (SQLException e) {
            return Map.of(
                "success", false,
                "message", "Email may already be registered"
            );
        }
    }

    // LOGIN
    @PostMapping("/login")
    public Map<String, Object> login(
            @RequestBody Map<String, String> b,
            HttpSession session) {

        String email = b.getOrDefault("email", "")
                        .trim().toLowerCase();

        String password = b.getOrDefault("password", "");

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                 "SELECT id,name,email,password,role FROM users WHERE email=?")) {

            p.setString(1, email);

            try (ResultSet r = p.executeQuery()) {

                if (r.next()) {

                    int id = r.getInt("id");
                    String stored = r.getString("password");

                    boolean valid;

                    if (stored.contains(":")) {
                        valid = PasswordUtil.verifyPassword(password, stored);
                    } else {
                        valid = stored.equals(password);

                        if (valid) {
                            try (PreparedStatement update = c.prepareStatement(
                                    "UPDATE users SET password=? WHERE id=?")) {

                                update.setString(
                                    1, PasswordUtil.hashPassword(password)
                                );

                                update.setInt(2, id);
                                update.executeUpdate();
                            }
                        }
                    }

                    if (valid) {
                        session.setAttribute("userId", id);
                        session.setAttribute("userName", r.getString("name"));
                        session.setAttribute("userEmail", r.getString("email"));

                        return Map.of(
                            "success", true,
                            "name", r.getString("name"),
                            "email", r.getString("email"),
                            "role", r.getString("role")
                        );
                    }
                }
            }

            return Map.of(
                "success", false,
                "message", "Invalid email or password"
            );

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // CHECK CURRENT USER
    @GetMapping("/me")
    public Map<String, Object> me(HttpSession session) {

        Integer id = loggedInUser(session);

        if (id == null) {
            return Map.of("loggedIn", false);
        }

        return Map.of(
            "loggedIn", true,
            "id", id,
            "name", session.getAttribute("userName"),
            "email", session.getAttribute("userEmail")
        );
    }

    // LOGOUT
    @PostMapping("/logout")
    public Map<String, Object> logout(HttpSession session) {
        session.invalidate();

        return Map.of(
            "success", true,
            "message", "Logged out successfully"
        );
    }

    // SHOW REQUESTS
    @GetMapping("/requests")
    public List<Map<String, Object>> all(
            @RequestParam(required = false) String module,
            HttpSession session) {

        ensureDb();

        List<Map<String, Object>> out = new ArrayList<>();
        Integer userId = loggedInUser(session);

        String sql = "SELECT * FROM requests";

        if (module != null && !module.isBlank()) {
            sql += " WHERE module=?";
        }

        sql += " ORDER BY id DESC";

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            if (module != null && !module.isBlank()) {
                p.setString(1, module);
            }

            try (ResultSet r = p.executeQuery()) {

                while (r.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();

                    int ownerId = r.getInt("user_id");

                    for (String k : List.of(
                            "id", "module", "title", "details",
                            "contact", "status", "created_at")) {
                        m.put(k, r.getObject(k));
                    }

                    m.put("canManage",
                        userId != null && userId == ownerId);

                    out.add(m);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return out;
    }

    // CREATE REQUEST
    @PostMapping("/requests")
    public Map<String, Object> create(
            @RequestBody Map<String, String> body,
            HttpSession session) {

        ensureDb();

        Integer userId = loggedInUser(session);

        if (userId == null) {
            return Map.of(
                "success", false,
                "message", "Please login first"
            );
        }

        String module = required(body, "module");
        String title = required(body, "title");
        String details = required(body, "details");
        String contact = required(body, "contact");

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                 "INSERT INTO requests(module,title,details,contact,user_id) VALUES(?,?,?,?,?)")) {

            p.setString(1, module);
            p.setString(2, title);
            p.setString(3, details);
            p.setString(4, contact);
            p.setInt(5, userId);

            p.executeUpdate();

            return Map.of(
                "success", true,
                "message", "Request saved successfully"
            );

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // UPDATE REQUEST STATUS
    @PutMapping("/requests/{id}/status")
    public Map<String, Object> update(
            @PathVariable int id,
            @RequestBody Map<String, String> body,
            HttpSession session) {

        Integer userId = loggedInUser(session);

        if (userId == null) {
            return Map.of("success", false, "message", "Please login first");
        }

        String status = body.getOrDefault("status", "Open");

        if (!status.equals("Open") && !status.equals("Closed")) {
            return Map.of("success", false, "message", "Invalid status");
        }

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                 "UPDATE requests SET status=? WHERE id=? AND user_id=?")) {

            p.setString(1, status);
            p.setInt(2, id);
            p.setInt(3, userId);

            return Map.of("success", p.executeUpdate() > 0);

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // DELETE REQUEST
    @DeleteMapping("/requests/{id}")
    public Map<String, Object> delete(
            @PathVariable int id,
            HttpSession session) {

        Integer userId = loggedInUser(session);

        if (userId == null) {
            return Map.of("success", false, "message", "Please login first");
        }

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                 "DELETE FROM requests WHERE id=? AND user_id=?")) {

            p.setInt(1, id);
            p.setInt(2, userId);

            return Map.of("success", p.executeUpdate() > 0);

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
