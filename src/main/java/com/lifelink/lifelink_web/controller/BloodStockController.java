package com.lifelink.lifelink_web.controller;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/stock")
public class BloodStockController {

    private final JdbcTemplate jdbc;

    public BloodStockController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private void loadData(Model model, String keyword) {
        String sql = """
            SELECT bs.StockID AS id,
                   bg.BloodGroupName AS bloodGroup,
                   bs.AvailableUnits AS units,
                   bs.LastUpdated AS lastUpdated
            FROM BloodStock bs
            INNER JOIN BloodGroups bg
                ON bs.BloodGroupID = bg.BloodGroupID
            WHERE bg.BloodGroupName LIKE ?
            ORDER BY bg.BloodGroupName
            """;

        List<Map<String, Object>> stocks =
            jdbc.queryForList(sql, "%" + keyword + "%");

        Integer total = jdbc.queryForObject(
            "SELECT COALESCE(SUM(AvailableUnits), 0) FROM BloodStock",
            Integer.class
        );

        model.addAttribute("stocks", stocks);
        model.addAttribute("totalUnits", total == null ? 0 : total);
        model.addAttribute("keyword", keyword);
    }

    @GetMapping
    public String showStock(Model model) {
        loadData(model, "");
        return "stock";
    }

    @GetMapping("/search")
    public String searchStock(
            @RequestParam(defaultValue = "") String keyword,
            Model model) {
        loadData(model, keyword);
        return "stock";
    }

    @PostMapping("/update/{id}")
    public String updateStock(
            @PathVariable int id,
            @RequestParam int units,
            @RequestParam String action) {

        if (units <= 0) {
            return "redirect:/admin/stock";
        }

        if (!action.equals("add") && !action.equals("subtract")) {
            return "redirect:/admin/stock";
        }

        String sql;

        if (action.equals("add")) {
            sql = """
                UPDATE BloodStock
                SET AvailableUnits = AvailableUnits + ?,
                    LastUpdated = GETDATE()
                WHERE StockID = ?
                """;
        } else {
            sql = """
                UPDATE BloodStock
                SET AvailableUnits = AvailableUnits - ?,
                    LastUpdated = GETDATE()
                WHERE StockID = ?
                  AND AvailableUnits >= ?
                """;

            jdbc.update(sql, units, id, units);

            return "redirect:/admin/stock";
        }

        jdbc.update(sql, units, id);
        return "redirect:/admin/stock";
    }
}
