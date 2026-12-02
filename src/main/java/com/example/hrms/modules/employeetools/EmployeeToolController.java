package com.example.hrms.modules.employeetools;

import com.example.hrms.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/employee-tools")
public class EmployeeToolController {

    private static final BigDecimal MONTHS = BigDecimal.valueOf(12);
    private static final BigDecimal GRATUITY_DAYS = BigDecimal.valueOf(26);
    private static final BigDecimal GRATUITY_MULTIPLIER = BigDecimal.valueOf(15);
    private static final BigDecimal STANDARD_DEDUCTION = BigDecimal.valueOf(50000);
    private static final BigDecimal PROFESSIONAL_TAX = BigDecimal.valueOf(200);

    @GetMapping("/onboarding")
    public Map<String, Object> onboarding() {
        List<Map<String, Object>> steps = new ArrayList<>();
        steps.add(step("offer", "Offer accepted", "People ops", "Before joining", "Confirm offer, background verification, and reporting manager."));
        steps.add(step("documents", "Joining documents", "Employee", "Before day one", "Upload identity, address, education, and previous employment documents."));
        steps.add(step("profile", "Employee profile", "Employee", "Before day one", "Complete personal, bank, tax, and emergency contact details."));
        steps.add(step("assets", "Assets and access", "IT", "Day one", "Assign laptop, email, SSO, and workspace access."));
        steps.add(step("policies", "Policy acknowledgement", "Employee", "Day one", "Read leave, work, security, and conduct policies."));
        steps.add(step("checkin", "First-week check-in", "Manager", "Day seven", "Confirm onboarding completion and set the first goals."));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("steps", steps);
        result.put("totalSteps", steps.size());
        return result;
    }

    @GetMapping("/policies/leave")
    public Map<String, Object> leavePolicy() {
        List<Map<String, Object>> sections = new ArrayList<>();
        sections.add(section("Earned leave", "15 days per year", Arrays.asList(
                "Accrues at 1.25 days for every completed month of service.",
                "Can be carried forward up to 30 days into the next leave year.",
                "Approval is required for planned leave.")));
        sections.add(section("Casual leave", "12 days per year", Arrays.asList(
                "For short personal absences and planned work-from-home needs.",
                "Cannot be carried forward to the next year.",
                "Request at least two working days in advance where possible.")));
        sections.add(section("Sick leave", "10 days per year", Arrays.asList(
                "For illness and medical appointments.",
                "A medical certificate may be requested after three continuous days.",
                "Cannot be encashed.")));
        sections.add(section("Joining leave", "Pro-rata from date of joining", Arrays.asList(
                "Leave quota accrues from the first completed month after joining.",
                "Partial months are not counted for accrual.",
                "Joining leave cannot exceed the annual quota for the current year.")));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("title", "Leave policy");
        result.put("summary", "A concise guide to entitlement, accrual, approvals, and carry-forward.");
        result.put("sections", sections);
        return result;
    }

    @GetMapping("/policies/work")
    public Map<String, Object> workPolicy() {
        List<Map<String, Object>> sections = new ArrayList<>();
        sections.add(section("Working hours", "9 hours per day", Arrays.asList(
                "Standard work window is 09:30 to 18:30 with a one-hour break.",
                "Flexible start and end times require manager approval.",
                "Weekly off is Sunday; one additional holiday is available each quarter.")));
        sections.add(section("Attendance", "Record every working day", Arrays.asList(
                "Check in at the start and check out at the end of the workday.",
                "Missed punches must be regularised within seven days.",
                "Repeated missed punches require a manager note.")));
        sections.add(section("Work from home", "Up to 2 days per week", Arrays.asList(
                "Request work-from-home in advance through the leave workflow.",
                "Employees must be reachable during core hours.",
                "Field and client-site roles follow their assigned shift policy.")));
        sections.add(section("Overtime", "Approved work above standard hours", Arrays.asList(
                "Overtime must be approved before the extra work is performed.",
                "Compensatory off is recorded against the overtime request.",
                "Overtime is not automatically assumed from late check-outs.")));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("title", "Work policy");
        result.put("summary", "Working hours, attendance, flexibility, and overtime expectations.");
        result.put("sections", sections);
        return result;
    }

    @GetMapping("/policies/tax")
    public Map<String, Object> taxPolicy() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("title", "Payroll tax policy");
        result.put("summary", "Illustrative income-tax slabs for salary planning. Confirm final liability with a tax adviser.");
        result.put("financialYear", "2026-27");

        List<Map<String, Object>> regimes = new ArrayList<>();
        Map<String, Object> oldRegime = new LinkedHashMap<>();
        oldRegime.put("code", "OLD");
        oldRegime.put("name", "Old regime with deductions");
        oldRegime.put("slabs", slabs(
                new String[][]{
                        {"0 - 2,50,000", "0%"},
                        {"2,50,001 - 5,00,000", "5%"},
                        {"5,00,001 - 10,00,000", "20%"},
                        {"Above 10,00,000", "30%"}
                }));
        Map<String, Object> newRegime = new LinkedHashMap<>();
        newRegime.put("code", "NEW");
        newRegime.put("name", "New regime without major deductions");
        newRegime.put("slabs", slabs(
                new String[][]{
                        {"0 - 3,00,000", "0%"},
                        {"3,00,001 - 7,00,000", "5%"},
                        {"7,00,001 - 10,00,000", "10%"},
                        {"10,00,001 - 12,00,000", "15%"},
                        {"12,00,001 - 15,00,000", "20%"},
                        {"Above 15,00,000", "30%"}
                }));
        regimes.add(oldRegime);
        regimes.add(newRegime);
        result.put("regimes", regimes);
        result.put("notes", Arrays.asList(
                "Health and education cess is applied at 4% of the calculated tax.",
                "Standard deduction of 50,000 is used in the salary calculator.",
                "Provident fund is assumed at 12% of gross salary when enabled.",
                "Professional tax is assumed at 200 per month."));
        return result;
    }

    @PostMapping("/calculators/gratuity")
    public Map<String, Object> gratuity(@RequestBody Map<String, Object> body) {
        BigDecimal lastSalary = decimal(body, "lastSalary", BigDecimal.ZERO);
        LocalDate joiningDate = date(body, "joiningDate", LocalDate.now().minusYears(6));
        LocalDate exitDate = date(body, "exitDate", LocalDate.now());
        if (lastSalary.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Last drawn salary must be greater than zero");
        }
        if (exitDate.isBefore(joiningDate)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Exit date cannot be before the joining date");
        }

        long years = ChronoUnit.YEARS.between(joiningDate, exitDate);
        boolean eligible = years >= 5;
        BigDecimal amount = eligible
                ? lastSalary.divide(GRATUITY_DAYS, 2, RoundingMode.HALF_UP)
                .multiply(GRATUITY_MULTIPLIER)
                .multiply(BigDecimal.valueOf(years))
                .setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("eligible", eligible);
        result.put("completedYears", years);
        result.put("amount", amount);
        result.put("formula", "(last drawn salary / 26) x 15 x completed years");
        result.put("message", eligible
                ? "Gratuity is payable for five or more completed years of service."
                : "Gratuity needs at least five completed years of service.");
        return result;
    }

    @PostMapping("/calculators/joining-leave")
    public Map<String, Object> joiningLeave(@RequestBody Map<String, Object> body) {
        LocalDate joiningDate = date(body, "joiningDate", LocalDate.now().withDayOfMonth(1));
        LocalDate asOfDate = date(body, "asOfDate", LocalDate.now());
        BigDecimal annualQuota = decimal(body, "annualQuota", BigDecimal.valueOf(18));
        if (asOfDate.isBefore(joiningDate)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "As-of date cannot be before the joining date");
        }
        if (annualQuota.compareTo(BigDecimal.ZERO) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Annual quota cannot be negative");
        }

        long completedMonths = ChronoUnit.MONTHS.between(joiningDate, asOfDate);
        BigDecimal monthlyAccrual = annualQuota.divide(MONTHS, 2, RoundingMode.HALF_UP);
        BigDecimal accrued = monthlyAccrual.multiply(BigDecimal.valueOf(completedMonths)).min(annualQuota);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("completedMonths", completedMonths);
        result.put("monthlyAccrual", monthlyAccrual);
        result.put("annualQuota", annualQuota);
        result.put("accruedLeave", accrued.setScale(2, RoundingMode.HALF_UP));
        result.put("message", "Leave accrues from the first completed month after joining.");
        return result;
    }

    @PostMapping("/calculators/salary")
    public Map<String, Object> salary(@RequestBody Map<String, Object> body) {
        BigDecimal annualCtc = decimal(body, "annualCtc", BigDecimal.ZERO);
        if (annualCtc.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Annual CTC must be greater than zero");
        }
        String regime = String.valueOf(body.getOrDefault("regime", "NEW")).trim().toUpperCase(Locale.ROOT);
        if (!"OLD".equals(regime) && !"NEW".equals(regime)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Regime must be OLD or NEW");
        }
        boolean pfEnabled = bool(body, "pfEnabled", true);

        BigDecimal monthlyGross = annualCtc.divide(MONTHS, 2, RoundingMode.HALF_UP);
        BigDecimal monthlyPf = pfEnabled
                ? monthlyGross.multiply(new BigDecimal("0.12")).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal annualPf = monthlyPf.multiply(MONTHS);
        BigDecimal taxable = annualCtc.subtract(annualPf).subtract(STANDARD_DEDUCTION);
        if (taxable.compareTo(BigDecimal.ZERO) < 0) {
            taxable = BigDecimal.ZERO;
        }
        BigDecimal baseTax = calculateTax(regime, taxable);
        BigDecimal cess = baseTax.multiply(new BigDecimal("0.04")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal annualTax = baseTax.add(cess).setScale(2, RoundingMode.HALF_UP);
        BigDecimal monthlyTax = annualTax.divide(MONTHS, 2, RoundingMode.HALF_UP);
        BigDecimal monthlyNet = monthlyGross.subtract(monthlyPf).subtract(monthlyTax).subtract(PROFESSIONAL_TAX);
        if (monthlyNet.compareTo(BigDecimal.ZERO) < 0) {
            monthlyNet = BigDecimal.ZERO;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("regime", regime);
        result.put("annualCtc", annualCtc);
        result.put("monthlyGross", monthlyGross);
        result.put("monthlyPf", monthlyPf);
        result.put("monthlyProfessionalTax", PROFESSIONAL_TAX);
        result.put("annualTaxableIncome", taxable.setScale(2, RoundingMode.HALF_UP));
        result.put("annualTax", annualTax);
        result.put("monthlyTax", monthlyTax);
        result.put("monthlyNet", monthlyNet.setScale(2, RoundingMode.HALF_UP));
        result.put("note", "Illustrative estimate using standard deduction, PF, professional tax, and cess.");
        return result;
    }

    private Map<String, Object> step(String id, String title, String owner, String due, String detail) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("title", title);
        result.put("owner", owner);
        result.put("due", due);
        result.put("detail", detail);
        return result;
    }

    private Map<String, Object> section(String title, String headline, List<String> points) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("title", title);
        result.put("headline", headline);
        result.put("points", points);
        return result;
    }

    private List<Map<String, Object>> slabs(String[][] rows) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (String[] row : rows) {
            Map<String, Object> slab = new LinkedHashMap<>();
            slab.put("range", row[0]);
            slab.put("rate", row[1]);
            result.add(slab);
        }
        return result;
    }

    private BigDecimal calculateTax(String regime, BigDecimal taxable) {
        BigDecimal[] limits;
        BigDecimal[] rates;
        if ("OLD".equals(regime)) {
            limits = new BigDecimal[]{BigDecimal.valueOf(250000), BigDecimal.valueOf(500000), BigDecimal.valueOf(1000000)};
            rates = new BigDecimal[]{BigDecimal.ZERO, new BigDecimal("0.05"), new BigDecimal("0.20"), new BigDecimal("0.30")};
        } else {
            limits = new BigDecimal[]{
                    BigDecimal.valueOf(300000), BigDecimal.valueOf(700000), BigDecimal.valueOf(1000000),
                    BigDecimal.valueOf(1200000), BigDecimal.valueOf(1500000)
            };
            rates = new BigDecimal[]{
                    BigDecimal.ZERO, new BigDecimal("0.05"), new BigDecimal("0.10"),
                    new BigDecimal("0.15"), new BigDecimal("0.20"), new BigDecimal("0.30")
            };
        }

        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal previous = BigDecimal.ZERO;
        for (int index = 0; index < limits.length; index++) {
            if (taxable.compareTo(previous) <= 0) {
                break;
            }
            BigDecimal upper = limits[index];
            BigDecimal span = taxable.min(upper).subtract(previous);
            if (span.compareTo(BigDecimal.ZERO) > 0) {
                tax = tax.add(span.multiply(rates[index]));
            }
            previous = upper;
        }
        return tax.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal decimal(Map<String, Object> body, String key, BigDecimal fallback) {
        Object value = body.get(key);
        if (value == null) {
            return fallback;
        }
        try {
            String text = String.valueOf(value).trim().replace(",", "");
            return text.isEmpty() ? fallback : new BigDecimal(text);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private boolean bool(Map<String, Object> body, String key, boolean fallback) {
        Object value = body.get(key);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value == null) {
            return fallback;
        }
        String text = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
        return "true".equals(text) || "yes".equals(text) || "1".equals(text);
    }

    private LocalDate date(Map<String, Object> body, String key, LocalDate fallback) {
        Object value = body.get(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof LocalDate) {
            return (LocalDate) value;
        }
        try {
            return LocalDate.parse(String.valueOf(value).trim());
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }
}
