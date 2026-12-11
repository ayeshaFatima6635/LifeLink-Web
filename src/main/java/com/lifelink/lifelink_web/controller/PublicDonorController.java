
package com.lifelink.lifelink_web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/donor-registration")
public class PublicDonorController {

    private final JdbcTemplate jdbcTemplate;

    public PublicDonorController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public String showRegistrationPage() {
        return "donor-registration";
    }

    @PostMapping
    public String registerDonor(
            @RequestParam String fullName,
            @RequestParam Integer age,
            @RequestParam String gender,
            @RequestParam String phone,
            @RequestParam String city,
            @RequestParam String bloodGroup,
            @RequestParam(required = false) String lastDonationDate,
            RedirectAttributes redirectAttributes) {

        try {
            if (age < 18 || age > 65) {
                redirectAttributes.addFlashAttribute(
                    "message", "Donor age must be between 18 and 65."
                );
                return "redirect:/donor-registration";
            }

            Integer bloodGroupId = jdbcTemplate.queryForObject(
                "SELECT BloodGroupID FROM BloodGroups WHERE BloodGroupName = ?",
                Integer.class,
                bloodGroup
            );

            LocalDate donationDate = null;

            if (lastDonationDate != null && !lastDonationDate.isBlank()) {
                donationDate = LocalDate.parse(lastDonationDate);
            }

            String sql = """
                INSERT INTO Donors
                (FullName, Age, Gender, Phone, City,
                 BloodGroupID, LastDonationDate, IsAvailable)
                VALUES (?, ?, ?, ?, ?, ?, ?, 1)
                """;

            jdbcTemplate.update(
                sql,
                fullName,
                age,
                gender,
                phone,
                city,
                bloodGroupId,
                donationDate
            );

            redirectAttributes.addFlashAttribute(
                "message",
                "Registration successful! Thank you for becoming a donor."
            );

        } catch (Exception e) {
            e.printStackTrace();

            redirectAttributes.addFlashAttribute(
                "message",
                "Registration failed. Please check your information and try again."
            );
        }

        return "redirect:/donor-registration";
    }
}
