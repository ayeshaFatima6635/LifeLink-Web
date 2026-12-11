package com.lifelink.lifelink_web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

@Controller
@RequestMapping("/admin/requests")
public class BloodRequestController {

    private final DataSource dataSource;

    public BloodRequestController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping
    public String showRequests(Model model) {
        loadRequests(model, "");
        loadDropdowns(model);
        return "requests";
    }

    private void loadDropdowns(Model model) {
        List<Map<String, Object>> hospitals = new ArrayList<>();
        List<Map<String, Object>> bloodGroups = new ArrayList<>();

        try (Connection con = dataSource.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT HospitalID, HospitalName FROM Hospitals ORDER BY HospitalName");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> h = new HashMap<>();
                    h.put("id", rs.getInt("HospitalID"));
                    h.put("name", rs.getString("HospitalName"));
                    hospitals.add(h);
                }
            }

            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT BloodGroupID, BloodGroupName FROM BloodGroups ORDER BY BloodGroupName");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> b = new HashMap<>();
                    b.put("id", rs.getInt("BloodGroupID"));
                    b.put("name", rs.getString("BloodGroupName"));
                    bloodGroups.add(b);
                }
            }

            model.addAttribute("hospitals", hospitals);
            model.addAttribute("bloodGroups", bloodGroups);

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
    }

    private void loadRequests(Model model, String keyword) {
        List<Map<String, Object>> requests = new ArrayList<>();

        String sql = """
            SELECT r.RequestID, r.PatientName, r.UnitsRequired,
                   r.Urgency, r.RequestDate, r.Status, r.ContactPhone,
                   h.HospitalName, b.BloodGroupName
            FROM BloodRequests r
            INNER JOIN Hospitals h ON r.HospitalID = h.HospitalID
            INNER JOIN BloodGroups b ON r.BloodGroupID = b.BloodGroupID
            WHERE r.PatientName LIKE ?
               OR r.ContactPhone LIKE ?
               OR h.HospitalName LIKE ?
               OR b.BloodGroupName LIKE ?
            ORDER BY r.RequestID DESC
            """;

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            String search = "%" + keyword + "%";
            for (int i = 1; i <= 4; i++) {
                ps.setString(i, search);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> r = new HashMap<>();
                    r.put("id", rs.getInt("RequestID"));
                    r.put("patient", rs.getString("PatientName"));
                    r.put("units", rs.getInt("UnitsRequired"));
                    r.put("urgency", rs.getString("Urgency"));
                    r.put("date", rs.getTimestamp("RequestDate"));
                    r.put("status", rs.getString("Status"));
                    r.put("phone", rs.getString("ContactPhone"));
                    r.put("hospital", rs.getString("HospitalName"));
                    r.put("bloodGroup", rs.getString("BloodGroupName"));
                    requests.add(r);
                }
            }

            model.addAttribute("requests", requests);

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
    }

    @GetMapping("/search")
    public String searchRequests(
            @RequestParam(defaultValue = "") String keyword,
            Model model) {
        loadRequests(model, keyword);
        loadDropdowns(model);
        model.addAttribute("keyword", keyword);
        return "requests";
    }

    @PostMapping("/add")
    public String addRequest(
            @RequestParam String patientName,
            @RequestParam int hospitalId,
            @RequestParam int bloodGroupId,
            @RequestParam int unitsRequired,
            @RequestParam String urgency,
            @RequestParam String contactPhone) {

        String sql = """
            INSERT INTO BloodRequests
            (PatientName, HospitalID, BloodGroupID, UnitsRequired,
             Urgency, ContactPhone)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, patientName);
            ps.setInt(2, hospitalId);
            ps.setInt(3, bloodGroupId);
            ps.setInt(4, unitsRequired);
            ps.setString(5, urgency);
            ps.setString(6, contactPhone);
            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "redirect:/admin/requests";
    }

    @PostMapping("/update/{id}")
    public String updateRequest(
            @PathVariable int id,
            @RequestParam String patientName,
            @RequestParam int hospitalId,
            @RequestParam int bloodGroupId,
            @RequestParam int unitsRequired,
            @RequestParam String urgency,
            @RequestParam String status,
            @RequestParam String contactPhone) {

        String sql = """
            UPDATE BloodRequests
            SET PatientName = ?, HospitalID = ?, BloodGroupID = ?,
                UnitsRequired = ?, Urgency = ?, Status = ?, ContactPhone = ?
            WHERE RequestID = ?
            """;

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, patientName);
            ps.setInt(2, hospitalId);
            ps.setInt(3, bloodGroupId);
            ps.setInt(4, unitsRequired);
            ps.setString(5, urgency);
            ps.setString(6, status);
            ps.setString(7, contactPhone);
            ps.setInt(8, id);
            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "redirect:/admin/requests";
    }

    @PostMapping("/delete/{id}")
    public String deleteRequest(@PathVariable int id) {

        String sql = "DELETE FROM BloodRequests WHERE RequestID = ?";

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }

        return "redirect:/admin/requests";
    }
}
