package com.example.hrms.modules.lifecycle;

import com.example.hrms.auth.CurrentUserService;
import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.documents.DocumentInstance;
import com.example.hrms.modules.documents.DocumentInstanceRepository;
import com.example.hrms.modules.documents.DocumentService;
import com.example.hrms.modules.documents.EsignService;
import com.example.hrms.modules.employee.Employee;
import com.example.hrms.modules.employee.EmployeeRepository;
import com.example.hrms.modules.employee.EmployeeV1Service;
import com.example.hrms.modules.organization.JobProfile;
import com.example.hrms.modules.organization.JobProfileRepository;
import com.example.hrms.modules.organization.Location;
import com.example.hrms.modules.organization.LocationRepository;
import com.example.hrms.modules.organization.Position;
import com.example.hrms.modules.organization.PositionRepository;
import com.example.hrms.modules.platform.AuditService;
import com.example.hrms.modules.workflow.WorkflowService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OfferService {

    private final OfferRepository offerRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeV1Service employeeService;
    private final OnboardingCaseRepository onboardingCaseRepository;
    private final OnboardingTaskRepository onboardingTaskRepository;
    private final DocumentService documentService;
    private final DocumentInstanceRepository documentRepository;
    private final EsignService esignService;
    private final WorkflowService workflowService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final PositionRepository positionRepository;
    private final JobProfileRepository jobProfileRepository;
    private final LocationRepository locationRepository;

    public OfferService(OfferRepository offerRepository,
                        EmployeeRepository employeeRepository,
                        EmployeeV1Service employeeService,
                        OnboardingCaseRepository onboardingCaseRepository,
                        OnboardingTaskRepository onboardingTaskRepository,
                        DocumentService documentService,
                        DocumentInstanceRepository documentRepository,
                        EsignService esignService,
                        WorkflowService workflowService,
                        CurrentUserService currentUserService,
                        AuditService auditService,
                        PositionRepository positionRepository,
                        JobProfileRepository jobProfileRepository,
                        LocationRepository locationRepository) {
        this.offerRepository = offerRepository;
        this.employeeRepository = employeeRepository;
        this.employeeService = employeeService;
        this.onboardingCaseRepository = onboardingCaseRepository;
        this.onboardingTaskRepository = onboardingTaskRepository;
        this.documentService = documentService;
        this.documentRepository = documentRepository;
        this.esignService = esignService;
        this.workflowService = workflowService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.positionRepository = positionRepository;
        this.jobProfileRepository = jobProfileRepository;
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> list(String status, Pageable pageable) {
        Page<Offer> page = status == null || status.isBlank()
                ? offerRepository.findByTenantId(tenant(), pageable)
                : offerRepository.findByTenantIdAndStatus(tenant(), status.toUpperCase(), pageable);
        return page.map(this::view);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(UUID publicId) {
        return view(require(publicId));
    }

    @Transactional
    public Map<String, Object> create(OfferRequest request) {
        if (request.candidateName() == null || request.candidateName().isBlank()
                || request.offeredCtc() == null || request.joiningDate() == null) {
            throw new ApiException("Candidate name, offered CTC, and joining date are required");
        }
        Offer offer = new Offer();
        offer.setTenantId(tenant());
        apply(offer, request);
        offer.setStatus("DRAFT");
        offer = offerRepository.save(offer);
        auditService.record("offer.create", "OFFER", offer.getPublicId().toString(), "SUCCESS",
                Map.of("candidateName", offer.getCandidateName()));
        return view(offer);
    }

    @Transactional
    public Map<String, Object> submit(UUID publicId) {
        Offer offer = require(publicId);
        if (!"DRAFT".equals(offer.getStatus())) {
            throw new ApiException("Only draft offers can be submitted");
        }
        offer.setStatus("PENDING_APPROVAL");
        offer = offerRepository.save(offer);
        workflowService.startOfferApproval(offer.getId(), "Offer approval: " + offer.getCandidateName(),
                currentUserService.username(), null);
        auditService.record("offer.submit", "OFFER", offer.getPublicId().toString(), "SUCCESS", Map.of());
        return view(offer);
    }

    @Transactional
    public Map<String, Object> approve(UUID publicId, String remarks) {
        Offer offer = require(publicId);
        if (!"PENDING_APPROVAL".equals(offer.getStatus())) {
            throw new ApiException("Only offers pending approval can be approved");
        }
        String username = currentUserService.username();
        String subject = currentUserService.subject();
        boolean creator = username.equals(offer.getCreatedBy()) || subject.equals(offer.getCreatedBy());
        if (creator && !currentUserService.hasRole("ROLE_ADMIN")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "The offer creator cannot approve their own offer");
        }
        workflowService.decideForBusiness("OFFER", offer.getId(), "APPROVE", username,
                currentUserService.roles(), remarks);
        offer.setStatus("APPROVED");
        offer.setApprovedBy(username);
        offer.setApprovedAt(LocalDateTime.now());
        offer = offerRepository.save(offer);
        auditService.record("offer.approve", "OFFER", offer.getPublicId().toString(), "SUCCESS", Map.of());
        return view(offer);
    }

    @Transactional
    public Map<String, Object> send(UUID publicId) {
        Offer offer = require(publicId);
        if (!"APPROVED".equals(offer.getStatus())) {
            throw new ApiException("Only approved offers can be sent");
        }
        if (offer.getCandidateEmail() == null || offer.getCandidateEmail().isBlank()) {
            throw new ApiException("Candidate email is required to send an offer");
        }
        Map<String, Object> mergeData = new LinkedHashMap<>();
        mergeData.put("candidateName", offer.getCandidateName());
        mergeData.put("candidateEmail", offer.getCandidateEmail());
        mergeData.put("offeredCtc", offer.getOfferedCtc());
        mergeData.put("joiningDate", offer.getJoiningDate());
        mergeData.put("expiresOn", offer.getExpiresOn());
        mergeData.put("jobTitle", positionTitle(offer.getPositionId()));
        Map<String, Object> generated = documentService.generate(new DocumentService.GenerateRequest(
                "OFFER_LETTER", null, "OFFER_LETTER", null, offer.getPublicId(), mergeData));
        UUID documentPublicId = (UUID) generated.get("id");
        DocumentInstance document = documentRepository.findByTenantIdAndPublicId(tenant(), documentPublicId)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Generated document not found"));
        offer.setDocumentInstanceId(document.getId());
        Map<String, Object> envelope = esignService.createEnvelope(new EsignService.CreateRequest(
                document.getPublicId(), offer.getCandidateName(), offer.getCandidateEmail(), null));
        UUID envelopePublicId = (UUID) envelope.get("id");
        esignService.send(envelopePublicId);
        offer.setStatus("SENT");
        offer.setSentAt(LocalDateTime.now());
        offer = offerRepository.save(offer);
        auditService.record("offer.send", "OFFER", offer.getPublicId().toString(), "SUCCESS",
                Map.of("documentId", document.getPublicId().toString()));
        Map<String, Object> view = view(offer);
        view.put("envelopeId", envelopePublicId);
        return view;
    }

    @Transactional
    public Map<String, Object> accept(UUID publicId) {
        Offer offer = require(publicId);
        if (!"SENT".equals(offer.getStatus()) && !"APPROVED".equals(offer.getStatus())) {
            throw new ApiException("Only sent offers can be accepted");
        }
        offer.setStatus("ACCEPTED");
        offer.setAcceptedAt(LocalDateTime.now());
        offer = offerRepository.save(offer);
        auditService.record("offer.accept", "OFFER", offer.getPublicId().toString(), "SUCCESS", Map.of());
        return view(offer);
    }

    @Transactional
    public Map<String, Object> decline(UUID publicId, String reason) {
        Offer offer = require(publicId);
        if (!"SENT".equals(offer.getStatus())) {
            throw new ApiException("Only sent offers can be declined");
        }
        offer.setStatus("DECLINED");
        offer.setDeclinedAt(LocalDateTime.now());
        offer = offerRepository.save(offer);
        auditService.record("offer.decline", "OFFER", offer.getPublicId().toString(), "SUCCESS",
                Map.of("reason", reason == null ? "" : reason));
        return view(offer);
    }

    @Transactional
    public Map<String, Object> convert(UUID publicId) {
        Offer offer = require(publicId);
        if ("CONVERTED".equals(offer.getStatus()) && offer.getOnboardingCaseId() != null) {
            return view(offer);
        }
        if (!"ACCEPTED".equals(offer.getStatus())) {
            throw new ApiException("Only accepted offers can be converted");
        }
        String[] names = splitName(offer.getCandidateName());
        String employeeCode = "EMP-" + offer.getPublicId().toString().substring(0, 8).toUpperCase();
        EmployeeV1Service.EmployeeRequest employeeRequest = new EmployeeV1Service.EmployeeRequest(
                employeeCode, names[0], names[1], offer.getCandidateEmail(), offer.getCandidatePhone(),
                null, null, offer.getJoiningDate(), null, offer.getJoiningDate().plusMonths(6),
                "FULL_TIME", "ACTIVE", null, publicPosition(offer.getPositionId()),
                publicJobProfile(offer.getJobProfileId()), null, null,
                locationName(offer.getLocationId()), offer.getOfferedCtc(), BigDecimal.ZERO,
                BigDecimal.ZERO, null, null, null);
        Map<String, Object> employeeView = employeeService.create(employeeRequest);
        UUID employeePublicId = (UUID) employeeView.get("id");
        Employee employee = employeeRepository.findByTenantIdAndPublicId(tenant(), employeePublicId)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Employee conversion failed"));
        OnboardingCase onboardingCase = new OnboardingCase();
        onboardingCase.setTenantId(tenant());
        onboardingCase.setOfferId(offer.getId());
        onboardingCase.setEmployeeId(employee.getId());
        onboardingCase.setStatus("IN_PROGRESS");
        onboardingCase.setStartDate(offer.getJoiningDate());
        onboardingCase.setTargetCompletionDate(offer.getJoiningDate().plusDays(30));
        onboardingCase = onboardingCaseRepository.save(onboardingCase);
        createTasks(onboardingCase, offer.getJoiningDate());
        offer.setStatus("CONVERTED");
        offer.setOnboardingCaseId(onboardingCase.getId());
        offer = offerRepository.save(offer);
        auditService.record("offer.convert", "OFFER", offer.getPublicId().toString(), "SUCCESS",
                Map.of("employeeId", employee.getPublicId().toString(),
                        "onboardingCaseId", onboardingCase.getPublicId().toString()));
        return view(offer);
    }

    public Map<String, Object> view(Offer offer) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", offer.getPublicId());
        view.put("candidateName", offer.getCandidateName());
        view.put("candidateEmail", offer.getCandidateEmail());
        view.put("candidatePhone", offer.getCandidatePhone());
        view.put("status", offer.getStatus());
        view.put("offeredCtc", offer.getOfferedCtc());
        view.put("currency", offer.getCurrency());
        view.put("joiningDate", offer.getJoiningDate());
        view.put("expiresOn", offer.getExpiresOn());
        view.put("positionId", publicPosition(offer.getPositionId()));
        view.put("jobProfileId", publicJobProfile(offer.getJobProfileId()));
        view.put("locationId", publicLocation(offer.getLocationId()));
        view.put("approvedBy", offer.getApprovedBy());
        view.put("approvedAt", offer.getApprovedAt());
        view.put("sentAt", offer.getSentAt());
        view.put("acceptedAt", offer.getAcceptedAt());
        view.put("declinedAt", offer.getDeclinedAt());
        view.put("documentId", publicDocument(offer.getDocumentInstanceId()));
        view.put("onboardingCaseId", publicOnboardingCase(offer.getOnboardingCaseId()));
        return view;
    }

    private void apply(Offer offer, OfferRequest request) {
        offer.setCandidateName(request.candidateName().trim());
        offer.setCandidateEmail(request.candidateEmail());
        offer.setCandidatePhone(request.candidatePhone());
        offer.setOfferedCtc(request.offeredCtc());
        offer.setCurrency(request.currency() == null ? "INR" : request.currency());
        offer.setJoiningDate(request.joiningDate());
        offer.setExpiresOn(request.expiresOn());
        offer.setLegalEntityId(request.legalEntityId());
        offer.setPositionId(publicPositionInternal(request.positionId()));
        offer.setJobProfileId(publicJobProfileInternal(request.jobProfileId()));
        offer.setLocationId(publicLocationInternal(request.locationId()));
    }

    private void createTasks(OnboardingCase onboardingCase, LocalDate joiningDate) {
        createTask(onboardingCase, "HR", "Collect signed offer and identity documents", joiningDate.minusDays(3));
        createTask(onboardingCase, "IT", "Create email and system accounts", joiningDate.minusDays(2));
        createTask(onboardingCase, "MANAGER", "Assign buddy and schedule manager check-in", joiningDate.minusDays(1));
        createTask(onboardingCase, "EMPLOYEE", "Complete employee profile and bank details", joiningDate);
        createTask(onboardingCase, "HR", "Verify documents and confirm probation", joiningDate.plusDays(30));
    }

    private void createTask(OnboardingCase onboardingCase, String assigneeType, String title, LocalDate dueDate) {
        OnboardingTask task = new OnboardingTask();
        task.setTenantId(tenant());
        task.setOnboardingCaseId(onboardingCase.getId());
        task.setTitle(title);
        task.setAssigneeType(assigneeType);
        task.setStatus("PENDING");
        task.setDueDate(dueDate);
        onboardingTaskRepository.save(task);
    }

    private Offer require(UUID publicId) {
        return offerRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Offer not found"));
    }

    private Long publicPositionInternal(UUID publicId) {
        if (publicId == null) {
            return null;
        }
        return positionRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Position not found")).getId();
    }

    private Long publicJobProfileInternal(UUID publicId) {
        if (publicId == null) {
            return null;
        }
        return jobProfileRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job profile not found")).getId();
    }

    private Long publicLocationInternal(UUID publicId) {
        if (publicId == null) {
            return null;
        }
        return locationRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Location not found")).getId();
    }

    private UUID publicPosition(Long id) {
        if (id == null) {
            return null;
        }
        return positionRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                .map(Position::getPublicId).orElse(null);
    }

    private UUID publicJobProfile(Long id) {
        if (id == null) {
            return null;
        }
        return jobProfileRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                .map(JobProfile::getPublicId).orElse(null);
    }

    private UUID publicLocation(Long id) {
        if (id == null) {
            return null;
        }
        return locationRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                .map(Location::getPublicId).orElse(null);
    }

    private UUID publicDocument(Long id) {
        if (id == null) {
            return null;
        }
        return documentRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                .map(DocumentInstance::getPublicId).orElse(null);
    }

    private UUID publicOnboardingCase(Long id) {
        if (id == null) {
            return null;
        }
        return onboardingCaseRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                .map(OnboardingCase::getPublicId).orElse(null);
    }

    private String positionTitle(Long id) {
        if (id == null) {
            return null;
        }
        return positionRepository.findById(id).map(Position::getTitle).orElse(null);
    }

    private String locationName(Long id) {
        if (id == null) {
            return null;
        }
        return locationRepository.findById(id).map(Location::getName).orElse(null);
    }

    private String[] splitName(String name) {
        String trimmed = name == null ? "Candidate" : name.trim();
        int space = trimmed.indexOf(' ');
        if (space < 0) {
            return new String[]{trimmed, null};
        }
        return new String[]{trimmed.substring(0, space), trimmed.substring(space + 1)};
    }

    private String tenant() {
        return TenantContext.currentTenant();
    }

    public record OfferRequest(String candidateName, String candidateEmail, String candidatePhone,
                               BigDecimal offeredCtc, String currency, LocalDate joiningDate,
                               LocalDate expiresOn, Long legalEntityId, UUID positionId,
                               UUID jobProfileId, UUID locationId) {
    }
}
