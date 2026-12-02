package com.example.hrms.modules.ai;

import com.example.hrms.auth.User;
import com.example.hrms.auth.UserRepository;
import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.employee.Employee;
import com.example.hrms.modules.employee.EmployeeRepository;
import com.example.hrms.modules.ess.HelpdeskTicketRepository;
import com.example.hrms.modules.leave.LeaveBalance;
import com.example.hrms.modules.leave.LeaveBalanceRepository;
import com.example.hrms.modules.leave.LeaveType;
import com.example.hrms.modules.leave.LeaveTypeRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnExpression("'${app.ai.enabled:false}' == 'true' && '${app.ai.provider:HTTP}' == 'LOCAL'")
public class LocalAiAssistant implements AiAssistant {

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final HelpdeskTicketRepository helpdeskTicketRepository;

    public LocalAiAssistant(UserRepository userRepository,
                            EmployeeRepository employeeRepository,
                            LeaveTypeRepository leaveTypeRepository,
                            LeaveBalanceRepository leaveBalanceRepository,
                            HelpdeskTicketRepository helpdeskTicketRepository) {
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.helpdeskTicketRepository = helpdeskTicketRepository;
    }

    @Override
    public String provider() {
        return "LOCAL";
    }

    @Override
    public AiResponse respond(AiRequest request) {
        String capability = request.getCapability() == null || request.getCapability().trim().isEmpty()
                ? "GENERAL"
                : request.getCapability().trim();

        if ("NAVOS_AGENT_ACTIONS".equalsIgnoreCase(capability)) {
            return navosAgentActions();
        }
        if ("BELLA_EMPLOYEE_HELPDESK".equalsIgnoreCase(capability)
                || "EMPLOYEE_HELPDESK".equalsIgnoreCase(capability)) {
            return bellaHelpdesk(request);
        }
        if ("LEAVE_ASSISTANT".equalsIgnoreCase(capability)) {
            return leaveAssistant(request);
        }
        if ("PAYROLL_EXPLAINER".equalsIgnoreCase(capability)) {
            return payrollExplainer();
        }
        if ("HR_POLICY_QA".equalsIgnoreCase(capability)) {
            return policyAssistant();
        }
        if ("ONBOARDING_CHECKLIST".equalsIgnoreCase(capability)) {
            return onboardingChecklist();
        }
        if ("ANALYTICS_NARRATION".equalsIgnoreCase(capability)) {
            return analyticsNarration();
        }
        return general(capability, request.getPrompt());
    }

    private AiResponse navosAgentActions() {
        List<AiAction> actions = Arrays.asList(
                action("Open employee directory", "/employees", "navigate"),
                action("Review pending leave approvals", "/leave?status=PENDING", "workflow"),
                action("Open payroll workspace", "/payroll", "navigate"),
                action("Review attendance", "/attendance", "navigate"),
                action("Explore AI modules", "/modules?group=ai-chatbot", "catalog"));
        return respondWith(
                "NAVOS is active. I can route employee requests into HR workflows and open the right workspace for each next step.",
                actions);
    }

    private AiResponse bellaHelpdesk(AiRequest request) {
        String tenant = TenantContext.currentTenant();
        Employee employee = currentEmployee(request);
        long openTickets = helpdeskTicketRepository.countByTenantIdAndStatus(tenant, "OPEN");
        String greeting = employee == null
                ? "Bella here. I could not match your login to an employee record, but I can still route your helpdesk request."
                : "Bella here, " + employee.getFirstName() + ". I found your employee profile and can route this request to the right HR owner.";
        String answer = greeting + " There are " + openTickets + " open helpdesk tickets in this workspace.";
        return respondWith(answer, bellaActions(employee));
    }

    private AiResponse leaveAssistant(AiRequest request) {
        String tenant = TenantContext.currentTenant();
        Employee employee = currentEmployee(request);
        if (employee == null) {
            return respondWith(
                    "I could not match your login to an employee record. Open the employee self-service portal or pass employeeId in the assistant context so I can read your leave balance.",
                    Collections.singletonList(action("Open employee self-service", "/ess", "helpdesk")));
        }

        int year = currentYear(request.getContext());
        List<LeaveBalance> balances = leaveBalanceRepository.findByTenantIdAndEmployeeIdAndYear(
                tenant, employee.getId(), year);
        if (balances.isEmpty()) {
            return respondWith(
                    employee.getFirstName() + " has no configured leave balances for " + year + ".",
                    bellaActions(employee));
        }

        Map<Long, String> leaveTypeNames = new HashMap<>();
        for (LeaveType leaveType : leaveTypeRepository.findByTenantId(tenant)) {
            leaveTypeNames.put(leaveType.getId(), leaveType.getName());
        }

        BigDecimal total = BigDecimal.ZERO;
        List<String> parts = new ArrayList<>();
        for (LeaveBalance balance : balances) {
            BigDecimal available = balance.available();
            total = total.add(available);
            String name = leaveTypeNames.get(balance.getLeaveTypeId());
            parts.add((name == null ? "Leave type " + balance.getLeaveTypeId() : name)
                    + " " + display(available));
        }

        String answer = employee.getFirstName() + " " + employee.getLastName()
                + " has " + display(total) + " leave days available in " + year
                + ". Breakdown: " + String.join(", ", parts) + ".";
        return respondWith(answer, bellaActions(employee));
    }

    private AiResponse payrollExplainer() {
        return respondWith(
                "Payroll runs move through configuration, input collection, validation, approval, processing, and payslip distribution. Open the payroll workspace to inspect a run or its salary register.",
                Arrays.asList(
                        action("Open payroll workspace", "/payroll", "navigate"),
                        action("View payslips in ESS", "/ess", "helpdesk")));
    }

    private AiResponse policyAssistant() {
        return respondWith(
                "Leave requests are submitted in ESS, approved by the reporting manager, and recorded against the employee's leave balance. Holiday lists and leave types are maintained in the leave management workspace.",
                Arrays.asList(
                        action("Open leave management", "/modules?group=leave-management", "catalog"),
                        action("Review leave approvals", "/leave?status=PENDING", "workflow")));
    }

    private AiResponse onboardingChecklist() {
        return respondWith(
                "Onboarding starts with the offer and pre-boarding checklist, then collects documents, assigns equipment, and completes joining formalities before day one.",
                Arrays.asList(
                        action("Open onboarding modules", "/modules?group=self-onboarding", "catalog"),
                        action("Open automated checklists", "/modules?group=automated-checklists", "catalog")));
    }

    private AiResponse analyticsNarration() {
        long activeEmployees = employeeRepository.countByTenantIdAndStatus(TenantContext.currentTenant(), "ACTIVE");
        return respondWith(
                "The workspace has " + activeEmployees + " active employees. Use the dashboard for headcount, leave, attendance, and payroll signals.",
                Arrays.asList(
                        action("Open dashboard", "/", "navigate"),
                        action("Open analytics modules", "/modules?group=analytics-reporting", "catalog")));
    }

    private AiResponse general(String capability, String prompt) {
        String answer = "I received '" + capability + "' with prompt: " + (prompt == null ? "" : prompt)
                + ". Choose a supported capability for a data-aware answer.";
        return respondWith(answer, Collections.singletonList(
                action("Browse AI capabilities", "/modules?group=ai-chatbot", "catalog")));
    }

    private AiResponse respondWith(String answer, List<AiAction> actions) {
        List<String> suggestions = new ArrayList<>();
        for (AiAction action : actions) {
            suggestions.add(action.getLabel());
        }
        return new AiResponse(answer, provider(), suggestions, actions);
    }

    private List<AiAction> bellaActions(Employee employee) {
        String employeeQuery = employee == null ? "" : "?employee=" + employee.getId();
        return Arrays.asList(
                action("Open ESS helpdesk", "/ess" + employeeQuery, "helpdesk"),
                action("Check leave balance", "/ai?capability=LEAVE_ASSISTANT", "workflow"),
                action("Browse employee portal", "/modules?group=employee-portal", "catalog"));
    }

    private AiAction action(String label, String route, String kind) {
        return new AiAction(label, route, kind);
    }

    private Employee currentEmployee(AiRequest request) {
        String tenant = TenantContext.currentTenant();
        Map<String, Object> context = request.getContext();
        if (context != null) {
            Long employeeId = asLong(context.get("employeeId"));
            if (employeeId != null) {
                Employee found = employeeRepository.findById(employeeId).orElse(null);
                if (found != null && tenant.equals(found.getTenantId())) {
                    return found;
                }
            }
            String employeeCode = asString(context.get("employeeCode"));
            if (!employeeCode.isEmpty()) {
                Employee found = employeeRepository.findByTenantIdAndEmployeeCode(tenant, employeeCode).orElse(null);
                if (found != null) {
                    return found;
                }
            }
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getName() != null) {
            User user = userRepository.findByTenantIdAndUsername(tenant, authentication.getName()).orElse(null);
            if (user != null) {
                String employeeCode = user.getEmployeeCode() == null ? "" : user.getEmployeeCode().trim();
                if (!employeeCode.isEmpty()) {
                    Employee found = employeeRepository.findByTenantIdAndEmployeeCode(tenant, employeeCode).orElse(null);
                    if (found != null) {
                        return found;
                    }
                }
            }
        }

        List<Employee> employees = employeeRepository.findByTenantId(tenant);
        return employees.isEmpty() ? null : employees.get(0);
    }

    private int currentYear(Map<String, Object> context) {
        if (context != null) {
            Object value = context.get("year");
            if (value instanceof Number) {
                return ((Number) value).intValue();
            }
            if (value != null) {
                try {
                    return Integer.parseInt(String.valueOf(value).trim());
                } catch (NumberFormatException ignored) {
                    return LocalDate.now().getYear();
                }
            }
        }
        return LocalDate.now().getYear();
    }

    private Long asLong(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value == null || String.valueOf(value).trim().isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String asString(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String display(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() < 0) {
            stripped = stripped.setScale(0);
        }
        return stripped.toPlainString();
    }
}
