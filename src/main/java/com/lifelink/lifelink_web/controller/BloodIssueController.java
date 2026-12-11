package com.lifelink.lifelink_web.controller;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/issues")
public class BloodIssueController {

    private final JdbcTemplate jdbc;

    public BloodIssueController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private void loadData(Model model, String keyword) {

        String sql = """
            SELECT bi.IssueID AS id,
                   bi.RequestID AS requestId,
                   bi.AdminID AS adminId,
                   br.PatientName AS patient,
                   bg.BloodGroupName AS bloodGroup,
                   bi.UnitsIssued AS units,
                   bi.IssueDate AS issueDate,
                   a.FullName AS adminName
            FROM BloodIssues bi
            INNER JOIN BloodRequests br ON bi.RequestID = br.RequestID
            INNER JOIN BloodGroups bg ON br.BloodGroupID = bg.BloodGroupID
            INNER JOIN Admins a ON bi.AdminID = a.AdminID
            WHERE br.PatientName LIKE ?
               OR bg.BloodGroupName LIKE ?
            ORDER BY bi.IssueID DESC
            """;

        List<Map<String, Object>> issues =
            jdbc.queryForList(sql, "%" + keyword + "%", "%" + keyword + "%");

        model.addAttribute("issues", issues);
        model.addAttribute("requests", jdbc.queryForList(
            "SELECT RequestID AS id, PatientName AS patient FROM BloodRequests ORDER BY RequestID DESC"
        ));
        model.addAttribute("admins", jdbc.queryForList(
            "SELECT AdminID AS id, FullName AS name FROM Admins ORDER BY FullName"
        ));
        model.addAttribute("keyword", keyword);
    }

    @GetMapping
    public String showIssues(Model model) {
        loadData(model, "");
        return "issues";
    }

    @GetMapping("/search")
    public String searchIssues(
            @RequestParam(defaultValue = "") String keyword,
            Model model) {
        loadData(model, keyword);
        return "issues";
    }

    @PostMapping("/add")
    public String addIssue(
            @RequestParam int requestId,
            @RequestParam int adminId,
            @RequestParam int unitsIssued) {

        if (unitsIssued <= 0) {
            return "redirect:/admin/issues";
        }

        try {
            jdbc.execute("SET XACT_ABORT ON; BEGIN TRANSACTION");

            Integer bloodGroupId = jdbc.queryForObject(
                "SELECT BloodGroupID FROM BloodRequests WHERE RequestID = ?",
                Integer.class, requestId
            );

            if (bloodGroupId == null) {
                throw new IllegalArgumentException("Invalid request");
            }

            int stockUpdated = jdbc.update("""
                UPDATE BloodStock
                SET AvailableUnits = AvailableUnits - ?,
                    LastUpdated = GETDATE()
                WHERE BloodGroupID = ?
                  AND AvailableUnits >= ?
                """, unitsIssued, bloodGroupId, unitsIssued);

            if (stockUpdated == 0) {
                throw new IllegalArgumentException("Insufficient stock");
            }

            jdbc.update("""
                INSERT INTO BloodIssues (RequestID, AdminID, UnitsIssued)
                VALUES (?, ?, ?)
                """, requestId, adminId, unitsIssued);

            jdbc.update("""
                UPDATE BloodRequests
                SET Status = 'Fulfilled'
                WHERE RequestID = ?
                """, requestId);

            jdbc.execute("COMMIT TRANSACTION");

        } catch (Exception e) {
            jdbc.execute("IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION");
            e.printStackTrace();
        }

        return "redirect:/admin/issues";
    }

    @PostMapping("/update/{id}")
    public String updateIssue(
            @PathVariable int id,
            @RequestParam int unitsIssued) {

        if (unitsIssued <= 0) {
            return "redirect:/admin/issues";
        }

        try {
            jdbc.execute("SET XACT_ABORT ON; BEGIN TRANSACTION");

            Map<String, Object> old = jdbc.queryForMap("""
                SELECT bi.UnitsIssued, br.BloodGroupID, bi.RequestID
                FROM BloodIssues bi
                INNER JOIN BloodRequests br ON bi.RequestID = br.RequestID
                WHERE bi.IssueID = ?
                """, id);

            int oldUnits = ((Number) old.get("UnitsIssued")).intValue();
            int bloodGroupId = ((Number) old.get("BloodGroupID")).intValue();

            int difference = unitsIssued - oldUnits;

            if (difference > 0) {
                int updated = jdbc.update("""
                    UPDATE BloodStock
                    SET AvailableUnits = AvailableUnits - ?,
                        LastUpdated = GETDATE()
                    WHERE BloodGroupID = ?
                      AND AvailableUnits >= ?
                    """, difference, bloodGroupId, difference);

                if (updated == 0) {
                    throw new IllegalArgumentException("Insufficient stock");
                }
            } else if (difference < 0) {
                jdbc.update("""
                    UPDATE BloodStock
                    SET AvailableUnits = AvailableUnits + ?,
                        LastUpdated = GETDATE()
                    WHERE BloodGroupID = ?
                    """, -difference, bloodGroupId);
            }

            jdbc.update(
                "UPDATE BloodIssues SET UnitsIssued = ? WHERE IssueID = ?",
                unitsIssued, id
            );

            jdbc.execute("COMMIT TRANSACTION");

        } catch (Exception e) {
            jdbc.execute("IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION");
            e.printStackTrace();
        }

        return "redirect:/admin/issues";
    }

    @PostMapping("/delete/{id}")
    public String deleteIssue(@PathVariable int id) {

        try {
            jdbc.execute("SET XACT_ABORT ON; BEGIN TRANSACTION");

            Map<String, Object> old = jdbc.queryForMap("""
                SELECT bi.UnitsIssued, br.BloodGroupID, bi.RequestID
                FROM BloodIssues bi
                INNER JOIN BloodRequests br ON bi.RequestID = br.RequestID
                WHERE bi.IssueID = ?
                """, id);

            int units = ((Number) old.get("UnitsIssued")).intValue();
            int bloodGroupId = ((Number) old.get("BloodGroupID")).intValue();
            int requestId = ((Number) old.get("RequestID")).intValue();

            jdbc.update("""
                UPDATE BloodStock
                SET AvailableUnits = AvailableUnits + ?,
                    LastUpdated = GETDATE()
                WHERE BloodGroupID = ?
                """, units, bloodGroupId);

            jdbc.update("DELETE FROM BloodIssues WHERE IssueID = ?", id);

            jdbc.update("""
                UPDATE BloodRequests
                SET Status = 'Approved'
                WHERE RequestID = ?
                """, requestId);

            jdbc.execute("COMMIT TRANSACTION");

        } catch (Exception e) {
            jdbc.execute("IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION");
            e.printStackTrace();
        }

        return "redirect:/admin/issues";
    }
}
