package com.lifelink.lifelink_web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.security.MessageDigest;

@Controller
public class AdminController {

    private final DataSource dataSource;

    public AdminController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/admin-login")
    public String showLoginPage() {
        return "admin-login";
    }

    @PostMapping("/admin-login")
    public String login(
            @RequestParam String username,
            @RequestParam String password,
            HttpServletRequest request,
            Model model) {

        String sql = "SELECT AdminID, FullName, PasswordHash "
                   + "FROM Admins WHERE Username = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    String storedHash = result.getString("PasswordHash");
                    String enteredHash = generateSHA256(password);

                    if (storedHash != null &&
                        storedHash.equalsIgnoreCase(enteredHash)) {

                        HttpSession session = request.getSession(true);
                        request.changeSessionId();

                        session.setAttribute("adminId",
                                result.getInt("AdminID"));
                        session.setAttribute("adminName",
                                result.getString("FullName"));

                        return "admin-dashboard";
                    }
                }

                model.addAttribute("error",
                        "Invalid username or password!");
                return "admin-login";
            }

        } catch (Exception e) {
            model.addAttribute("error",
                    "Login failed. Please try again.");
            return "admin-login";
        }
    }

    @GetMapping("/admin-logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/admin-login";
    }

    private String generateSHA256(String password) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        byte[] hash = digest.digest(
                password.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        StringBuilder hex = new StringBuilder();

        for (byte b : hash) {
            hex.append(String.format("%02x", b));
        }

        return hex.toString();
    }
}
