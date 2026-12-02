package com.example.hrms;

import com.example.hrms.modules.platform.TokenService;
import com.example.hrms.support.PostgresTestSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = HrmsApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles({"web", "test"})
class Phase1WorkflowTest extends PostgresTestSupport {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        resetData();
        insertUser("DEFAULT", "sub-hr", "hr", "ROLE_HR");
        insertUser("DEFAULT", "sub-admin", "admin", "ROLE_ADMIN");
        insertUser("DEFAULT", "sub-employee", "employee", "ROLE_EMPLOYEE");
    }

    @Test
    void offerToOnboardingLifecycleWorksEndToEnd() throws Exception {
        String jobFamilyId = create("/api/v1/job-families",
                "{\"code\":\"ENG\",\"name\":\"Engineering\"}", "hr", "sub-hr").get("id").asText();
        String gradeId = create("/api/v1/grades",
                "{\"code\":\"G5\",\"name\":\"G5\",\"level\":5}", "hr", "sub-hr").get("id").asText();
        String jobProfileId = create("/api/v1/job-profiles",
                "{\"code\":\"JP-SE\",\"title\":\"Software Engineer\",\"jobFamilyId\":\"" + jobFamilyId
                        + "\",\"gradeId\":\"" + gradeId + "\"}", "hr", "sub-hr").get("id").asText();
        String orgUnitId = create("/api/v1/org-units",
                "{\"type\":\"DEPARTMENT\",\"name\":\"Engineering\",\"code\":\"ENG-DEPT\"}",
                "hr", "sub-hr").get("id").asText();
        String positionId = create("/api/v1/positions",
                "{\"code\":\"POS-SE\",\"title\":\"Software Engineer\",\"headcount\":1,\"jobProfileId\":\""
                        + jobProfileId + "\",\"orgUnitId\":\"" + orgUnitId + "\"}", "hr", "sub-hr")
                .get("id").asText();

        JsonNode offer = create("/api/v1/offers",
                "{\"candidateName\":\"Aarav Sharma\",\"candidateEmail\":\"aarav@example.com\","
                        + "\"candidatePhone\":\"9999999999\",\"offeredCtc\":1200000,"
                        + "\"joiningDate\":\"2026-12-15\",\"expiresOn\":\"2026-12-01\","
                        + "\"positionId\":\"" + positionId + "\",\"jobProfileId\":\"" + jobProfileId + "\"}",
                "hr", "sub-hr");
        String offerId = offer.get("id").asText();
        assertThat(offer.get("status").asText()).isEqualTo("DRAFT");

        mockMvc.perform(post("/api/v1/offers/" + offerId + "/submit")
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));

        mockMvc.perform(post("/api/v1/offers/" + offerId + "/approve")
                        .with(oidcLogin("sub-admin", "admin", "DEFAULT", "ROLE_ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"Approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        MvcResult sendResult = mockMvc.perform(post("/api/v1/offers/" + offerId + "/send")
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"))
                .andExpect(jsonPath("$.documentId").isNotEmpty())
                .andExpect(jsonPath("$.envelopeId").isNotEmpty())
                .andReturn();
        JsonNode sent = json(sendResult);
        String documentId = sent.get("documentId").asText();
        String envelopeId = sent.get("envelopeId").asText();

        String signToken = tokenService.issue("ESIGN_SIGN", "DEFAULT", UUID.fromString(envelopeId),
                Duration.ofDays(1), null);
        mockMvc.perform(get("/api/v1/public/esign/" + signToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requiresOtp").value(true));
        mockMvc.perform(post("/api/v1/public/esign/" + signToken + "/sign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"otp\":\"123456\",\"consent\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SIGNED"));

        mockMvc.perform(get("/api/v1/offers/" + offerId)
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        MvcResult convertResult = mockMvc.perform(post("/api/v1/offers/" + offerId + "/convert")
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONVERTED"))
                .andExpect(jsonPath("$.onboardingCaseId").isNotEmpty())
                .andReturn();
        String caseId = json(convertResult).get("onboardingCaseId").asText();

        MvcResult caseResult = mockMvc.perform(get("/api/v1/onboarding/cases/" + caseId)
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskCount").value(5))
                .andReturn();
        JsonNode onboardingCase = json(caseResult);
        String employeeId = onboardingCase.get("employeeId").asText();
        for (JsonNode task : onboardingCase.get("tasks")) {
            mockMvc.perform(post("/api/v1/onboarding/tasks/" + task.get("id").asText() + "/complete")
                            .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR"))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"remarks\":\"Done\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("COMPLETED"));
        }
        mockMvc.perform(post("/api/v1/onboarding/cases/" + caseId + "/complete")
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get("/api/v1/employees/" + employeeId)
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.positionId").value(positionId));
        mockMvc.perform(get("/api/v1/employees/" + employeeId + "/job-history")
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].positionId").value(positionId));
        mockMvc.perform(get("/api/v1/employees/" + employeeId + "/compensation")
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].annualCtc").value(1200000));

        MvcResult documentResult = mockMvc.perform(get("/api/v1/documents/" + documentId)
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SIGNED"))
                .andExpect(jsonPath("$.verificationUrl").isNotEmpty())
                .andReturn();
        String verificationUrl = json(documentResult).get("verificationUrl").asText();
        String verificationToken = verificationUrl.substring(verificationUrl.lastIndexOf('/') + 1);
        mockMvc.perform(get("/api/v1/public/verify/" + verificationToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.status").value("SIGNED"));

        MvcResult downloadResult = mockMvc.perform(get("/api/v1/documents/" + documentId + "/download")
                        .with(oidcLogin("sub-hr", "hr", "DEFAULT", "ROLE_HR")))
                .andExpect(status().isOk())
                .andReturn();
        String downloadUrl = json(downloadResult).get("url").asText();
        MvcResult fileResult = mockMvc.perform(get(downloadUrl))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(fileResult.getResponse().getContentAsByteArray()).startsWith("%PDF".getBytes());

        assertThat(countRows("DEFAULT", "audit_events", "action = 'offer.convert'"))
                .isGreaterThanOrEqualTo(1);
        assertThat(countRows("DEFAULT", "outbox_events", "status = 'PENDING'"))
                .isGreaterThanOrEqualTo(1);
        assertThat(countRows("DEFAULT", "outbox_events",
                "aggregate_type = 'ESIGN_ENVELOPE' and payload->>'body' like '%/sign/%'"))
                .isGreaterThanOrEqualTo(1);
    }

    @Test
    void employeeRoleCannotCreateOffers() throws Exception {
        mockMvc.perform(post("/api/v1/offers")
                        .with(oidcLogin("sub-employee", "employee", "DEFAULT", "ROLE_EMPLOYEE"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"candidateName\":\"No\",\"offeredCtc\":1,\"joiningDate\":\"2026-12-15\"}"))
                .andExpect(status().isForbidden());
    }

    private JsonNode create(String path, String body, String username, String subject) throws Exception {
        MvcResult result = mockMvc.perform(post(path)
                        .with(oidcLogin(subject, username, "DEFAULT",
                                "ROLE_ADMIN".equals(username) ? "ROLE_ADMIN" : "ROLE_HR"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is2xxSuccessful())
                .andReturn();
        return json(result);
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
