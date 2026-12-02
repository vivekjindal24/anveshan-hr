package com.example.hrms;

import com.example.hrms.support.PostgresTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = HrmsApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles({"web", "test"})
class ApiSecurityTest extends PostgresTestSupport {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        resetData();
        insertUser("DEFAULT", "sub-admin", "admin", "ROLE_ADMIN");
        insertUser("DEFAULT", "sub-employee", "employee", "ROLE_EMPLOYEE");
    }

    @Test
    void sessionEndpointReturnsProvisionedUser() throws Exception {
        mockMvc.perform(get("/api/auth/session")
                        .with(oidcLogin("sub-admin", "admin", "DEFAULT", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.tenantId").value("DEFAULT"))
                .andExpect(jsonPath("$.roles", hasItem("ROLE_ADMIN")))
                .andExpect(jsonPath("$.permissions", hasItem("admin:manage")));
    }

    @Test
    void employeesAreScopedToTheSessionTenant() throws Exception {
        insertEmployee("DEFAULT", "EMP001", "Aarav");
        insertEmployee("OTHER", "EMP-OTHER", "Nisha");

        MvcResult result = mockMvc.perform(get("/api/employees")
                        .with(oidcLogin("sub-admin", "admin", "DEFAULT", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].employeeCode").value("EMP001"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain("EMP-OTHER");
    }

    @Test
    void unauthenticatedApiRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void employeeRoleCannotListApplicationUsers() throws Exception {
        mockMvc.perform(get("/api/users")
                        .with(oidcLogin("sub-employee", "employee", "DEFAULT", "ROLE_EMPLOYEE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void stateChangingRequestsRequireCsrf() throws Exception {
        mockMvc.perform(post("/api/employees")
                        .with(oidcLogin("sub-admin", "admin", "DEFAULT", "ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeCode\":\"EMP-CSRF\",\"firstName\":\"No\",\"status\":\"ACTIVE\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void createEmployeeForcesTenantFromSession() throws Exception {
        mockMvc.perform(post("/api/employees")
                        .with(oidcLogin("sub-admin", "admin", "DEFAULT", "ROLE_ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenantId\":\"OTHER\",\"employeeCode\":\"EMP-NEW\",\"firstName\":\"Meera\","
                                + "\"status\":\"ACTIVE\",\"basicSalary\":62000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value("DEFAULT"))
                .andExpect(jsonPath("$.employeeCode").value("EMP-NEW"));

        assertThat(countRows("DEFAULT", "employees", "employee_code = 'EMP-NEW'")).isEqualTo(1);
        assertThat(countRows("OTHER", "employees", "employee_code = 'EMP-NEW'")).isZero();
    }

    @Test
    void userFromAnotherTenantCannotUseSession() throws Exception {
        insertUser("OTHER", "sub-outsider", "outsider", "ROLE_ADMIN");

        mockMvc.perform(get("/api/employees")
                        .with(oidcLogin("sub-outsider", "outsider", "DEFAULT", "ROLE_ADMIN")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleSetIsMappedFromProvisionedUser() throws Exception {
        mockMvc.perform(get("/api/auth/session")
                        .with(oidcLogin("sub-employee", "employee", "DEFAULT", "ROLE_EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", containsInAnyOrder("ROLE_EMPLOYEE")))
                .andExpect(jsonPath("$.permissions", hasItem("leave:self")));
    }
}
