
package com.lifelink.lifelink_web.controller;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/blood-request")
public class PublicBloodRequestController {

    private final JdbcTemplate jdbcTemplate;

    public PublicBloodRequestController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public String showBloodRequestPage(Model model) {

        List<Map<String, Object>> hospitals = jdbcTemplate.queryForList(
            "SELECT HospitalID, HospitalName FROM Hospitals ORDER BY HospitalName"
        );

        List<Map<String, Object>> bloodGroups = jdbcTemplate.queryForList(
            "SELECT BloodGroupID, BloodGroupName FROM BloodGroups ORDER BY BloodGroupName"
        );

        model.addAttribute("hospitals", hospitals);
        model.addAttribute("bloodGroups", bloodGroups);

        return "public-blood-request";
    }

    @PostMapping
    public String submitBloodRequest(
            @RequestParam String patientName,
            @RequestParam int hospitalId,
            @RequestParam int bloodGroupId,
            @RequestParam int unitsRequired,
            @RequestParam String urgency,
            @RequestParam String contactPhone,
            RedirectAttributes redirectAttributes) {

        try {
            if (patientName.isBlank() || contactPhone.isBlank()
                    || unitsRequired <= 0 || unitsRequired > 100) {

                redirectAttributes.addFlashAttribute(
                    "message", "Please enter valid information."
                );

                return "redirect:/blood-request";
            }

            if (!List.of("Normal", "Urgent", "Emergency").contains(urgency)) {
                redirectAttributes.addFlashAttribute(
                    "message", "Please select a valid urgency."
                );

                return "redirect:/blood-request";
            }

            String sql = """
                INSERT INTO BloodRequests
                (PatientName, HospitalID, BloodGroupID,
                 UnitsRequired, Urgency, Status, ContactPhone)
                VALUES (?, ?, ?, ?, ?, 'Pending', ?)
                """;

            jdbcTemplate.update(
                sql,
                patientName.trim(),
                hospitalId,
                bloodGroupId,
                unitsRequired,
                urgency,
                contactPhone.trim()
            );

            redirectAttributes.addFlashAttribute(
                "message",
                "Blood request submitted successfully! Our team will review it."
            );

        } catch (Exception e) {
            e.printStackTrace();

            redirectAttributes.addFlashAttribute(
                "message",
                "Request failed. Please check your information and try again."
            );
        }

        return "redirect:/blood-request";
    }
}
