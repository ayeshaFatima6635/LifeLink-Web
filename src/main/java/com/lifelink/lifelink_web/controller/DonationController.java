package com.lifelink.lifelink_web.controller;

import java.sql.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/donations")
public class DonationController {

    private final JdbcTemplate jdbc;

    public DonationController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private void loadData(Model model, String keyword) {

        String sql = """
            SELECT d.DonationID, d.DonorID, d.AdminID,
                   d.DonationDate, d.UnitsDonated, d.DonationStatus,
                   dr.FullName AS DonorName, dr.Phone,
                   bg.BloodGroupName
            FROM Donations d
            JOIN Donors dr ON d.DonorID = dr.DonorID
            JOIN BloodGroups bg ON dr.BloodGroupID = bg.BloodGroupID
            WHERE dr.FullName LIKE ?
               OR dr.Phone LIKE ?
               OR bg.BloodGroupName LIKE ?
            ORDER BY d.DonationID DESC
            """;

        List<Map<String, Object>> donations = jdbc.query(
            sql,
            (rs, rowNum) -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getInt("DonationID"));
                m.put("donorId", rs.getInt("DonorID"));
                m.put("adminId", rs.getInt("AdminID"));
                m.put("donor", rs.getString("DonorName"));
                m.put("phone", rs.getString("Phone"));
                m.put("bloodGroup", rs.getString("BloodGroupName"));
                m.put("date", rs.getDate("DonationDate"));
                m.put("units", rs.getInt("UnitsDonated"));
                m.put("status", rs.getString("DonationStatus"));
                return m;
            },
            "%" + keyword + "%",
            "%" + keyword + "%",
            "%" + keyword + "%"
        );

        List<Map<String, Object>> donors = jdbc.query(
            "SELECT DonorID, FullName, Phone FROM Donors ORDER BY FullName",
            (rs, rowNum) -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getInt("DonorID"));
                m.put("name", rs.getString("FullName"));
                m.put("phone", rs.getString("Phone"));
                return m;
            }
        );

        List<Map<String, Object>> admins = jdbc.query(
            "SELECT AdminID, FullName FROM Admins ORDER BY FullName",
            (rs, rowNum) -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getInt("AdminID"));
                m.put("name", rs.getString("FullName"));
                return m;
            }
        );

        model.addAttribute("donations", donations);
        model.addAttribute("donors", donors);
        model.addAttribute("admins", admins);
        model.addAttribute("keyword", keyword);
    }

    @GetMapping
    public String showDonations(
            @RequestParam(defaultValue = "") String keyword,
            Model model) {
        loadData(model, keyword);
        return "donations";
    }

    @GetMapping("/search")
    public String search(
            @RequestParam(defaultValue = "") String keyword,
            Model model) {
        loadData(model, keyword);
        return "donations";
    }

    @PostMapping("/add")
    public String addDonation(
            @RequestParam int donorId,
            @RequestParam int adminId,
            @RequestParam String donationDate,
            @RequestParam int unitsDonated,
            @RequestParam String donationStatus) {

        try {
            jdbc.execute("SET XACT_ABORT ON; BEGIN TRANSACTION");
            jdbc.update("""
                INSERT INTO Donations
                (DonorID, AdminID, DonationDate, UnitsDonated, DonationStatus)
                VALUES (?, ?, ?, ?, ?)
                """,
                donorId, adminId, Date.valueOf(donationDate),
                unitsDonated, donationStatus);

            if ("Accepted".equals(donationStatus)) {
                changeStock(donorId, unitsDonated);
            }

            jdbc.execute("COMMIT TRANSACTION");
        } catch (Exception e) {
            rollback();
            e.printStackTrace();
        }

        return "redirect:/admin/donations";
    }

    @PostMapping("/update/{id}")
    public String updateDonation(
            @PathVariable int id,
            @RequestParam int donorId,
            @RequestParam int adminId,
            @RequestParam String donationDate,
            @RequestParam int unitsDonated,
            @RequestParam String donationStatus) {

        try {
            jdbc.execute("SET XACT_ABORT ON; BEGIN TRANSACTION");

            Map<String, Object> old = jdbc.queryForMap(
                "SELECT DonorID, UnitsDonated, DonationStatus FROM Donations WHERE DonationID=?",
                id
            );

            int oldDonor = ((Number) old.get("DonorID")).intValue();
            int oldUnits = ((Number) old.get("UnitsDonated")).intValue();
            String oldStatus = (String) old.get("DonationStatus");

            if ("Accepted".equals(oldStatus)) {
                changeStock(oldDonor, -oldUnits);
            }

            jdbc.update("""
                UPDATE Donations
                SET DonorID=?, AdminID=?, DonationDate=?,
                    UnitsDonated=?, DonationStatus=?
                WHERE DonationID=?
                """,
                donorId, adminId, Date.valueOf(donationDate),
                unitsDonated, donationStatus, id);

            if ("Accepted".equals(donationStatus)) {
                changeStock(donorId, unitsDonated);
            }

            jdbc.execute("COMMIT TRANSACTION");

        } catch (Exception e) {
            rollback();
            e.printStackTrace();
        }

        return "redirect:/admin/donations";
    }

    @PostMapping("/delete/{id}")
    public String deleteDonation(@PathVariable int id) {

        try {
            jdbc.execute("SET XACT_ABORT ON; BEGIN TRANSACTION");

            Map<String, Object> old = jdbc.queryForMap(
                "SELECT DonorID, UnitsDonated, DonationStatus FROM Donations WHERE DonationID=?",
                id
            );

            if ("Accepted".equals(old.get("DonationStatus"))) {
                int donorId = ((Number) old.get("DonorID")).intValue();
                int units = ((Number) old.get("UnitsDonated")).intValue();
                changeStock(donorId, -units);
            }

            jdbc.update("DELETE FROM Donations WHERE DonationID=?", id);
            jdbc.execute("COMMIT TRANSACTION");

        } catch (Exception e) {
            rollback();
            e.printStackTrace();
        }

        return "redirect:/admin/donations";
    }

    private void changeStock(int donorId, int units) {

        Integer bloodGroupId = jdbc.queryForObject(
            "SELECT BloodGroupID FROM Donors WHERE DonorID=?",
            Integer.class, donorId
        );

        int updated = jdbc.update("""
            UPDATE BloodStock
            SET AvailableUnits = AvailableUnits + ?,
                LastUpdated = GETDATE()
            WHERE BloodGroupID = ?
              AND AvailableUnits + ? >= 0
            """,
            units, bloodGroupId, units
        );

        if (updated == 0) {
            throw new IllegalStateException(
                "Blood stock record missing or insufficient stock."
            );
        }
    }

    private void rollback() {
        try {
            jdbc.execute("IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION");
        } catch (Exception ignored) {
        }
    }
}
