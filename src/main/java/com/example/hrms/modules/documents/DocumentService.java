package com.example.hrms.modules.documents;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.employee.Employee;
import com.example.hrms.modules.employee.EmployeeRepository;
import com.example.hrms.modules.lifecycle.Offer;
import com.example.hrms.modules.lifecycle.OfferRepository;
import com.example.hrms.modules.platform.AuditService;
import com.example.hrms.modules.platform.CryptoService;
import com.example.hrms.modules.platform.LocalFileStorage;
import com.example.hrms.modules.platform.PdfService;
import com.example.hrms.modules.platform.TokenService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DocumentService {

    private static final Pattern MERGE_FIELD = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_]+)\\s*}}");

    private final DocumentTemplateRepository templateRepository;
    private final DocumentInstanceRepository documentRepository;
    private final EmployeeRepository employeeRepository;
    private final OfferRepository offerRepository;
    private final PdfService pdfService;
    private final LocalFileStorage fileStorage;
    private final TokenService tokenService;
    private final CryptoService cryptoService;
    private final AuditService auditService;
    private final TransactionTemplate transactionTemplate;

    public DocumentService(DocumentTemplateRepository templateRepository,
                           DocumentInstanceRepository documentRepository,
                           EmployeeRepository employeeRepository,
                           OfferRepository offerRepository,
                           PdfService pdfService,
                           LocalFileStorage fileStorage,
                           TokenService tokenService,
                           CryptoService cryptoService,
                           AuditService auditService,
                           TransactionTemplate transactionTemplate) {
        this.templateRepository = templateRepository;
        this.documentRepository = documentRepository;
        this.employeeRepository = employeeRepository;
        this.offerRepository = offerRepository;
        this.pdfService = pdfService;
        this.fileStorage = fileStorage;
        this.tokenService = tokenService;
        this.cryptoService = cryptoService;
        this.auditService = auditService;
        this.transactionTemplate = transactionTemplate;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listTemplates() {
        return templateRepository.findByTenantId(tenant()).stream().map(this::templateView).toList();
    }

    @Transactional
    public Map<String, Object> createTemplate(TemplateRequest request) {
        if (request.templateKey() == null || request.templateKey().isBlank()
                || request.name() == null || request.name().isBlank()
                || request.bodyHtml() == null || request.bodyHtml().isBlank()) {
            throw new ApiException("Template key, name, and bodyHtml are required");
        }
        int version = templateRepository
                .findFirstByTenantIdAndTemplateKeyOrderByTemplateVersionDesc(tenant(), request.templateKey())
                .map(existing -> existing.getTemplateVersion() + 1)
                .orElse(1);
        DocumentTemplate template = new DocumentTemplate();
        template.setTenantId(tenant());
        template.setTemplateKey(request.templateKey().trim());
        template.setName(request.name().trim());
        template.setTemplateVersion(version);
        template.setBodyHtml(request.bodyHtml());
        template.setCss(request.css());
        template.setStatus("DRAFT");
        return templateView(templateRepository.save(template));
    }

    @Transactional
    public Map<String, Object> publishTemplate(UUID publicId) {
        DocumentTemplate template = templateRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document template not found"));
        template.setStatus("PUBLISHED");
        template.setEffectiveFrom(LocalDate.now());
        return templateView(templateRepository.save(template));
    }

    @Transactional
    public Map<String, Object> generate(GenerateRequest request) {
        DocumentTemplate template = resolveTemplate(request);
        Map<String, Object> mergeData = new LinkedHashMap<>();
        if (request.mergeData() != null) {
            mergeData.putAll(request.mergeData());
        }
        Employee employee = request.employeeId() == null ? null : employeeRepository
                .findByTenantIdAndPublicId(tenant(), request.employeeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
        Offer offer = request.offerId() == null ? null : offerRepository
                .findByTenantIdAndPublicId(tenant(), request.offerId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Offer not found"));
        addDefaults(mergeData, employee, offer);
        String html = merge(template.getBodyHtml(), mergeData);
        String text = stripHtml(html);
        String title = template.getName();
        byte[] pdf = pdfService.render(title, text);
        UUID publicId = UUID.randomUUID();
        String filename = safeFilename(title) + "-" + publicId.toString().substring(0, 8) + ".pdf";
        String storageKey = fileStorage.store(tenant(), publicId, "pdf", pdf);
        DocumentInstance document = new DocumentInstance();
        document.setTenantId(tenant());
        document.setPublicId(publicId);
        document.setTemplateId(template.getId());
        document.setTemplateVersion(template.getTemplateVersion());
        document.setDocumentType(request.documentType() == null || request.documentType().isBlank()
                ? template.getTemplateKey() : request.documentType());
        document.setEmployeeId(employee == null ? null : employee.getId());
        document.setOfferId(offer == null ? null : offer.getId());
        document.setMergeData(mergeData);
        document.setStorageKey(storageKey);
        document.setOriginalName(filename);
        document.setSizeBytes((long) pdf.length);
        document.setSha256(cryptoService.sha256Hex(pdf));
        document.setStatus("GENERATED");
        document.setIssuedOn(LocalDate.now());
        document.setVerificationNonce(UUID.randomUUID());
        document.setVerificationExpiresAt(LocalDateTime.now().plusDays(30));
        document = documentRepository.save(document);
        auditService.record("document.generate", "DOCUMENT", document.getPublicId().toString(), "SUCCESS",
                Map.of("documentType", document.getDocumentType(), "sha256", document.getSha256()));
        return view(document);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(UUID publicId) {
        return view(requireDocument(publicId));
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> list(String documentType, Pageable pageable) {
        Page<DocumentInstance> page = documentType == null || documentType.isBlank()
                ? documentRepository.findByTenantId(tenant(), pageable)
                : documentRepository.findByTenantIdAndDocumentType(tenant(), documentType, pageable);
        return page.map(this::view);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> downloadLink(UUID publicId) {
        DocumentInstance document = requireDocument(publicId);
        String token = tokenService.issue("DOCUMENT_DOWNLOAD", tenant(), document.getPublicId(),
                Duration.ofMinutes(15), null);
        return Map.of("url", "/api/v1/public/documents/download?token=" + token,
                "expiresInSeconds", 900, "filename", document.getOriginalName());
    }

    public Download download(String token) {
        TokenService.TokenPayload payload;
        try {
            payload = tokenService.parse(token);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired download token");
        }
        if (!"DOCUMENT_DOWNLOAD".equals(payload.purpose())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid download token");
        }
        String previous = TenantContext.hasTenant() ? TenantContext.currentTenant() : null;
        TenantContext.set(payload.tenantId());
        try {
            return transactionTemplate.execute(status -> {
                DocumentInstance document = requireDocument(payload.resourceId());
                byte[] content = fileStorage.read(document.getStorageKey());
                auditService.record("document.download", "DOCUMENT", document.getPublicId().toString(),
                        "SUCCESS", Map.of("sha256", document.getSha256()));
                return new Download(content, document.getOriginalName(), document.getContentType());
            });
        } finally {
            if (previous == null) {
                TenantContext.clear();
            } else {
                TenantContext.set(previous);
            }
        }
    }

    public Map<String, Object> verify(String token) {
        TokenService.TokenPayload payload;
        try {
            payload = tokenService.parse(token);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired verification token");
        }
        if (!"DOCUMENT_VERIFY".equals(payload.purpose())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid verification token");
        }
        String previous = TenantContext.hasTenant() ? TenantContext.currentTenant() : null;
        TenantContext.set(payload.tenantId());
        try {
            return transactionTemplate.execute(status -> {
                DocumentInstance document = requireDocument(payload.resourceId());
                if (document.getVerificationNonce() == null
                        || !document.getVerificationNonce().equals(payload.nonce())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Verification token has been superseded");
                }
                Map<String, Object> response = new LinkedHashMap<>();
                response.put("valid", true);
                response.put("documentId", document.getPublicId());
                response.put("documentType", document.getDocumentType());
                response.put("status", document.getStatus());
                response.put("issuedOn", document.getIssuedOn());
                response.put("signedAt", document.getSignedAt());
                response.put("sha256", document.getSha256());
                auditService.record("document.verify", "DOCUMENT", document.getPublicId().toString(),
                        "SUCCESS", Map.of());
                return response;
            });
        } finally {
            if (previous == null) {
                TenantContext.clear();
            } else {
                TenantContext.set(previous);
            }
        }
    }

    public Map<String, Object> view(DocumentInstance document) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", document.getPublicId());
        view.put("documentType", document.getDocumentType());
        view.put("templateVersion", document.getTemplateVersion());
        view.put("employeeId", publicEmployee(document.getEmployeeId()));
        view.put("offerId", publicOffer(document.getOfferId()));
        view.put("status", document.getStatus());
        view.put("originalName", document.getOriginalName());
        view.put("contentType", document.getContentType());
        view.put("sizeBytes", document.getSizeBytes());
        view.put("sha256", document.getSha256());
        view.put("issuedOn", document.getIssuedOn());
        view.put("signedAt", document.getSignedAt());
        view.put("voidedAt", document.getVoidedAt());
        view.put("verificationUrl", verificationUrl(document));
        return view;
    }

    private DocumentInstance requireDocument(UUID publicId) {
        return documentRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found"));
    }

    private DocumentTemplate resolveTemplate(GenerateRequest request) {
        if (request.templateId() != null) {
            return templateRepository.findByTenantIdAndPublicId(tenant(), request.templateId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document template not found"));
        }
        String key = request.templateKey() == null || request.templateKey().isBlank()
                ? "OFFER_LETTER" : request.templateKey();
        return templateRepository.findFirstByTenantIdAndTemplateKeyAndStatusOrderByTemplateVersionDesc(
                        tenant(), key, "PUBLISHED")
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Published document template not found"));
    }

    private void addDefaults(Map<String, Object> data, Employee employee, Offer offer) {
        data.putIfAbsent("companyName", "HRMS Workspace");
        data.putIfAbsent("today", LocalDate.now().toString());
        if (employee != null) {
            data.putIfAbsent("employeeName", (employee.getFirstName() + " "
                    + (employee.getLastName() == null ? "" : employee.getLastName())).trim());
            data.putIfAbsent("employeeCode", employee.getEmployeeCode());
            data.putIfAbsent("jobTitle", employee.getWorkLocation());
        }
        if (offer != null) {
            data.putIfAbsent("candidateName", offer.getCandidateName());
            data.putIfAbsent("candidateEmail", offer.getCandidateEmail());
            data.putIfAbsent("offeredCtc", offer.getOfferedCtc());
            data.putIfAbsent("joiningDate", offer.getJoiningDate());
            data.putIfAbsent("expiresOn", offer.getExpiresOn());
        }
    }

    private String merge(String html, Map<String, Object> data) {
        Matcher matcher = MERGE_FIELD.matcher(html);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            Object value = data.get(matcher.group(1));
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(value == null ? "" : String.valueOf(value)));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private String stripHtml(String html) {
        return html
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</p>", "\n\n")
                .replaceAll("(?i)</h[1-6]>", "\n\n")
                .replaceAll("<[^>]+>", "")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    private String verificationUrl(DocumentInstance document) {
        if (document.getVerificationNonce() == null || document.getVerificationExpiresAt() == null
                || document.getVerificationExpiresAt().isBefore(LocalDateTime.now())) {
            return null;
        }
        Duration ttl = Duration.between(LocalDateTime.now(), document.getVerificationExpiresAt());
        String token = tokenService.issue("DOCUMENT_VERIFY", document.getTenantId(), document.getPublicId(),
                ttl, document.getVerificationNonce());
        return "/api/v1/public/verify/" + token;
    }

    private Map<String, Object> templateView(DocumentTemplate template) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", template.getPublicId());
        view.put("templateKey", template.getTemplateKey());
        view.put("name", template.getName());
        view.put("version", template.getTemplateVersion());
        view.put("status", template.getStatus());
        view.put("effectiveFrom", template.getEffectiveFrom());
        view.put("effectiveTo", template.getEffectiveTo());
        return view;
    }

    private UUID publicEmployee(Long id) {
        if (id == null) {
            return null;
        }
        return employeeRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                .map(Employee::getPublicId).orElse(null);
    }

    private UUID publicOffer(Long id) {
        if (id == null) {
            return null;
        }
        return offerRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                .map(Offer::getPublicId).orElse(null);
    }

    private String safeFilename(String value) {
        return value.replaceAll("[^A-Za-z0-9_-]", "-");
    }

    private String tenant() {
        return TenantContext.currentTenant();
    }

    public record TemplateRequest(String templateKey, String name, String bodyHtml, String css) {
    }

    public record GenerateRequest(String templateKey, UUID templateId, String documentType, UUID employeeId,
                                  UUID offerId, Map<String, Object> mergeData) {
    }

    public record Download(byte[] content, String filename, String contentType) {
    }
}
