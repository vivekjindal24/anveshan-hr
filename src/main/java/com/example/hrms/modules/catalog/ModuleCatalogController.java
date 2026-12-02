package com.example.hrms.modules.catalog;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ModuleCatalogController {

    @GetMapping("/modules")
    public Map<String, Object> modules() {
        Map<String, Object> modules = new LinkedHashMap<>();
        modules.put("auth", new String[]{"/api/auth/login", "/api/auth/change-password", "/api/users"});
        modules.put("organization", new String[]{"/api/organization/units", "/api/organization/holidays"});
        modules.put("employee", new String[]{"/api/employees", "/api/employees/by-status"});
        modules.put("lifecycle", new String[]{"/api/lifecycle/onboarding", "/api/lifecycle/offers", "/api/lifecycle/exits"});
        modules.put("leave", new String[]{"/api/leave/types", "/api/leave/balances", "/api/leave/requests", "/api/leave/requests/apply"});
        modules.put("attendance", new String[]{"/api/attendance/shifts", "/api/attendance/records", "/api/attendance/records/check-in", "/api/attendance/records/check-out"});
        modules.put("payroll", new String[]{"/api/payroll/runs", "/api/payroll/runs/process", "/api/payroll/payslips", "/api/payroll/salary-revisions"});
        modules.put("ess", new String[]{"/api/ess/dashboard/{employeeId}", "/api/ess/tickets"});
        modules.put("employeeTools", new String[]{
                "/api/employee-tools/onboarding", "/api/employee-tools/policies/leave",
                "/api/employee-tools/policies/work", "/api/employee-tools/policies/tax",
                "/api/employee-tools/calculators/gratuity", "/api/employee-tools/calculators/joining-leave",
                "/api/employee-tools/calculators/salary"});
        modules.put("offboarding", new String[]{
                "/api/offboarding/resignations", "/api/offboarding/resignations/apply",
                "/api/offboarding/resignations/summary", "/api/offboarding/resignations/{id}/clearance",
                "/api/offboarding/resignations/{id}/settlement/preview"});
        modules.put("workflow", new String[]{"/api/workflow/tasks", "/api/workflow/definitions", "/api/workflow/checklists"});
        modules.put("documents", new String[]{"/api/documents", "/api/documents/categories"});
        modules.put("assets", new String[]{"/api/assets", "/api/assets/assignments"});
        modules.put("benefits", new String[]{"/api/benefits/plans", "/api/benefits/enrollments", "/api/benefits/claims"});
        modules.put("kye", new String[]{"/api/kye/records", "/api/kye/vault"});
        modules.put("communication", new String[]{"/api/communication/feed", "/api/communication/notifications", "/api/communication/bulletins", "/api/communication/events", "/api/communication/greetings"});
        modules.put("analytics", new String[]{"/api/analytics/dashboard", "/api/analytics/headcount-by-department", "/api/analytics/reports"});
        modules.put("integrations", new String[]{"/api/integrations", "/api/integrations/{id}/sync", "/api/integrations/logs"});
        modules.put("ai", new String[]{"/api/ai/capabilities", "/api/ai/assist", "/api/ai/interactions"});
        modules.put("settings", new String[]{"/api/settings/policies", "/api/settings/config"});
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("modules", modules);
        result.put("totalModules", modules.size());
        return result;
    }
}
