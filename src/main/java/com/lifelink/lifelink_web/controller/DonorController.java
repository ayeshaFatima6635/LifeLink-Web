package com.lifelink.lifelink_web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

@Controller
@RequestMapping("/admin/donors")
public class DonorController {

    private final DataSource dataSource;

    public DonorController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping
    public String showDonors(Model model) {
        loadDonors(model, "");
        return "donors";
    }

    @GetMapping("/search")
    public String searchDonors(
            @RequestParam(defaultValue = "") String keyword,
            Model model) {

        loadDonors(model, keyword);
        model.addAttribute("keyword", keyword);
        return "donors";
    }

    private void loadDonors(Model model, String keyword) {

        List<Map<String, Object>> donors = new ArrayList<>();

        String sql = """
            SELECT d.DonorID, d.FullName, d.Age, d.Gender,
                   d.Phone, d.City, b.BloodGroupName,
                   d.LastDonationDate, d.IsAvailable
            FROM Donors d
            INNER JOIN BloodGroups b
                ON d.BloodGroupID = b.BloodGroupID
            WHERE d.FullName LIKE ?
               OR d.Phone LIKE ?
               OR d.City LIKE ?
               OR b.BloodGroupName LIKE ?
            ORDER BY d.DonorID DESC
            """;

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            String search = "%" + keyword + "%";

            for (int i = 1; i <= 4; i++) {
                ps.setString(i, search);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {

                    Map<String, Object> donor = new HashMap<>();

                    donor.put("id", rs.getInt("DonorID"));
                    donor.put("name", rs.getString("FullName"));
                    donor.put("age", rs.getInt("Age"));
                    donor.put("gender", rs.getString("Gender"));
                    donor.put("phone", rs.getString("Phone"));
                    donor.put("city", rs.getString("City"));
                    donor.put("bloodGroup",
                            rs.getString("BloodGroupName"));
                    donor.put("lastDonation",
                            rs.getDate("LastDonationDate"));
                    donor.put("available",
                            rs.getBoolean("IsAvailable"));

                    donors.add(donor);
                }
            }

            model.addAttribute("donors", donors);

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
    }

    @PostMapping("/toggle/{id}")
    public String toggleAvailability(@PathVariable int id) {

        String sql = """
            UPDATE Donors
            SET IsAvailable = CASE
                WHEN IsAvailable = 1 THEN 0
                ELSE 1
            END
            WHERE DonorID = ?
            """;

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "redirect:/admin/donors";
    }
}
