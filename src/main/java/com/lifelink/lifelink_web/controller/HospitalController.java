package com.lifelink.lifelink_web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

@Controller
@RequestMapping("/admin/hospitals")
public class HospitalController {

    private final DataSource dataSource;

    public HospitalController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping
    public String showHospitals(Model model) {
        loadHospitals(model, "");
        return "hospitals";
    }

    private void loadHospitals(Model model, String keyword) {
        List<Map<String, Object>> hospitals = new ArrayList<>();

        String sql = """
            SELECT HospitalID, HospitalName, Phone, City, Address
            FROM Hospitals
            WHERE HospitalName LIKE ?
               OR Phone LIKE ?
               OR City LIKE ?
            ORDER BY HospitalID DESC
            """;

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            String search = "%" + keyword + "%";
            for (int i = 1; i <= 3; i++) {
                ps.setString(i, search);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> hospital = new HashMap<>();
                    hospital.put("id", rs.getInt("HospitalID"));
                    hospital.put("name", rs.getString("HospitalName"));
                    hospital.put("phone", rs.getString("Phone"));
                    hospital.put("city", rs.getString("City"));
                    hospital.put("address", rs.getString("Address"));
                    hospitals.add(hospital);
                }
            }

            model.addAttribute("hospitals", hospitals);

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
    }

    @GetMapping("/search")
    public String searchHospitals(
            @RequestParam(defaultValue = "") String keyword,
            Model model) {
        loadHospitals(model, keyword);
        model.addAttribute("keyword", keyword);
        return "hospitals";
    }

    @PostMapping("/add")
    public String addHospital(
            @RequestParam String hospitalName,
            @RequestParam String phone,
            @RequestParam String city,
            @RequestParam(required = false, defaultValue = "") String address,
            Model model) {

        String sql = """
            INSERT INTO Hospitals
            (HospitalName, Phone, City, Address)
            VALUES (?, ?, ?, ?)
            """;

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, hospitalName);
            ps.setString(2, phone);
            ps.setString(3, city);
            ps.setString(4, address);
            ps.executeUpdate();

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }

        return "redirect:/admin/hospitals";
    }

    @PostMapping("/update/{id}")
    public String updateHospital(
            @PathVariable int id,
            @RequestParam String hospitalName,
            @RequestParam String phone,
            @RequestParam String city,
            @RequestParam(required = false, defaultValue = "") String address) {

        String sql = """
            UPDATE Hospitals
            SET HospitalName = ?, Phone = ?, City = ?, Address = ?
            WHERE HospitalID = ?
            """;

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, hospitalName);
            ps.setString(2, phone);
            ps.setString(3, city);
            ps.setString(4, address);
            ps.setInt(5, id);
            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "redirect:/admin/hospitals";
    }

    @PostMapping("/delete/{id}")
    public String deleteHospital(@PathVariable int id) {

        String sql = "DELETE FROM Hospitals WHERE HospitalID = ?";

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "redirect:/admin/hospitals";
    }
}
