package com.example.hrms.modules.documents;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.lifecycle.Offer;
import com.example.hrms.modules.lifecycle.OfferRepository;
import com.example.hrms.modules.platform.AuditService;
import com.example.hrms.modules.platform.CryptoService;
import com.example.hrms.modules.platform.LocalFileStorage;
import com.example.hrms.modules.platform.OutboxService;
import com.example.hrms.modules.platform.PdfService;
import com.example.hrms.modules.platform.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class EsignService {

    private final EsignEnvelopeRepository envelopeRepository;
    private final DocumentInstanceRepository documentRepository;
    private final OfferRepository offerRepository;
    private final PdfService pdfService;
    private final LocalFileStorage fileStorage;
    private final TokenService tokenService;
    private final CryptoService cryptoService;
    private final OutboxService outboxService;
    private final AuditService auditService;
    private final TransactionTemplate transactionTemplate;
    private final String fixedOtp;
    private final String publicUrl;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();

    public EsignService(EsignEnvelopeRepository envelopeRepository,
                        DocumentInstanceRepository documentRepository,
                        OfferRepository offerRepository,
                        PdfService pdfService,
                        LocalFileStorage fileStorage,
                        TokenService tokenService,
                        CryptoService cryptoService,
                        OutboxService outboxService,
                        AuditService auditService,
                        TransactionTemplate transactionTemplate,
                        @Value("${app.esign.fixed-otp:}") String fixedOtp,
                        @Value("${app.public-url:http://localhost}") String publicUrl) {
        this.envelopeRepository = envelopeRepository;
        this.documentRepository = documentRepository;
        this.offerRepository = offerRepository;
        this.pdfService = pdfService;
        this.fileStorage = fileStorage;
        this.tokenService = tokenService;
        this.cryptoService = cryptoService;
        this.outboxService = outboxService;
        this.auditService = auditService;
        this.transactionTemplate = transactionTemplate;
        this.fixedOtp = fixedOtp;
        this.publicUrl = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
    }

    @Transactional
    public Map<String, Object> createEnvelope(CreateRequest request) {
        if (request.documentId() == null || request.recipientName() == null || request.recipientName().isBlank()
                || request.recipientEmail() == null || request.recipientEmail().isBlank()) {
            throw new ApiException("Document, recipient name, and recipient email are required");
        }
        DocumentInstance document = documentRepository.findByTenantIdAndPublicId(tenant(), request.documentId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found"));
        if ("VOID".equals(document.getStatus())) {
            throw new ApiException("Void documents cannot be sent for signature");
        }
        EsignEnvelope envelope = new EsignEnvelope();
        envelope.setTenantId(tenant());
        envelope.setDocumentInstanceId(document.getId());
        envelope.setRecipientName(request.recipientName().trim());
        envelope.setRecipientEmail(request.recipientEmail().trim());
        envelope.setConsentText(request.consentText() == null
                ? "I agree that this electronic signature is legally binding." : request.consentText());
        envelope.setStatus("PENDING");
        return view(envelopeRepository.save(envelope));
    }

    @Transactional
    public Map<String, Object> send(UUID envelopeId) {
        EsignEnvelope envelope = requireEnvelope(envelopeId);
        DocumentInstance document = documentRepository.findById(envelope.getDocumentInstanceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found"));
        String otp = generateOtp();
        envelope.setOtpHash(encoder.encode(otp));
        envelope.setOtpExpiresAt(LocalDateTime.now().plusMinutes(10));
        envelope.setStatus("SENT");
        envelope.setSentAt(LocalDateTime.now());
        envelope = envelopeRepository.save(envelope);
        String token = tokenService.issue("ESIGN_SIGN", tenant(), envelope.getPublicId(),
                Duration.ofDays(7), null);
        String link = publicUrl + "/sign/" + token;
        outboxService.enqueue("ESIGN_ENVELOPE", envelope.getPublicId().toString(), "EMAIL",
                Map.of("to", envelope.getRecipientEmail(),
                        "subject", "Signature requested: " + document.getDocumentType(),
                        "body", "Hello " + envelope.getRecipientName() + ",\n\n"
                                + "Please review and sign the document using this link:\n" + link
                                + "\n\nYour one-time password is: " + otp
                                + "\nIt expires in 10 minutes."));
        auditService.record("esign.send", "ESIGN_ENVELOPE", envelope.getPublicId().toString(), "SUCCESS",
                Map.of("documentId", document.getPublicId().toString()));
        return view(envelope);
    }

    public Map<String, Object> signInfo(String token) {
        String previous = TenantContext.hasTenant() ? TenantContext.currentTenant() : null;
        try {
            EsignEnvelope envelope = requireEnvelope(token);
            DocumentInstance document = documentRepository.findById(envelope.getDocumentInstanceId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found"));
            if (envelope.getViewedAt() == null) {
                envelope.setViewedAt(LocalDateTime.now());
                envelopeRepository.save(envelope);
            }
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("envelopeId", envelope.getPublicId());
            view.put("status", envelope.getStatus());
            view.put("recipientName", envelope.getRecipientName());
            view.put("documentType", document.getDocumentType());
            view.put("documentName", document.getOriginalName());
            view.put("consentText", envelope.getConsentText());
            view.put("requiresOtp", "SENT".equals(envelope.getStatus()));
            view.put("otpExpiresAt", envelope.getOtpExpiresAt());
            return view;
        } finally {
            restoreTenant(previous);
        }
    }

    public Map<String, Object> sign(String token, SignRequest request, HttpServletRequest httpRequest) {
        if (request == null || request.otp() == null || request.otp().isBlank()) {
            throw new ApiException("One-time password is required");
        }
        if (request.consent() == null || !request.consent()) {
            throw new ApiException("Consent is required to sign electronically");
        }
        String previous = TenantContext.hasTenant() ? TenantContext.currentTenant() : null;
        try {
            EsignEnvelope envelope = requireEnvelope(token);
            return transactionTemplate.execute(status -> signEnvelope(envelope, request, httpRequest));
        } finally {
            restoreTenant(previous);
        }
    }

    private Map<String, Object> signEnvelope(EsignEnvelope envelope, SignRequest request,
                                             HttpServletRequest httpRequest) {
        if (!"SENT".equals(envelope.getStatus())) {
            throw new ApiException("Envelope is " + envelope.getStatus());
        }
        if (envelope.getOtpExpiresAt() == null || envelope.getOtpExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ApiException("One-time password has expired");
        }
        if (!encoder.matches(request.otp(), envelope.getOtpHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid one-time password");
        }
        DocumentInstance document = documentRepository.findById(envelope.getDocumentInstanceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found"));
        byte[] original = fileStorage.read(document.getStorageKey());
        String ip = clientIp(httpRequest);
        byte[] signed = pdfService.appendSignature(original, envelope.getRecipientName(),
                envelope.getRecipientEmail(), LocalDateTime.now(), ip);
        String storageKey = fileStorage.store(document.getTenantId(), document.getPublicId(), "pdf", signed);
        document.setStorageKey(storageKey);
        document.setSizeBytes((long) signed.length);
        document.setSha256(cryptoService.sha256Hex(signed));
        document.setStatus("SIGNED");
        document.setSignedAt(LocalDateTime.now());
        documentRepository.save(document);
        envelope.setStatus("SIGNED");
        envelope.setSignedAt(LocalDateTime.now());
        envelope.setIpAddress(ip);
        envelope.setUserAgent(httpRequest == null ? null : truncate(httpRequest.getHeader("User-Agent"), 500));
        Map<String, Object> audit = new LinkedHashMap<>(envelope.getAudit());
        audit.put("signedAt", envelope.getSignedAt().toString());
        audit.put("ip", ip == null ? "" : ip);
        audit.put("documentSha256", document.getSha256());
        envelope.setAudit(audit);
        envelopeRepository.save(envelope);
        if (document.getOfferId() != null) {
            Offer offer = offerRepository.findById(document.getOfferId())
                    .filter(item -> tenant().equals(item.getTenantId())).orElse(null);
            if (offer != null && !"ACCEPTED".equals(offer.getStatus())) {
                offer.setStatus("ACCEPTED");
                offer.setAcceptedAt(LocalDateTime.now());
                offerRepository.save(offer);
            }
        }
        auditService.record("esign.sign", "ESIGN_ENVELOPE", envelope.getPublicId().toString(), "SUCCESS",
                Map.of("documentId", document.getPublicId().toString(), "sha256", document.getSha256()));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("envelopeId", envelope.getPublicId());
        result.put("status", envelope.getStatus());
        result.put("signedAt", envelope.getSignedAt());
        result.put("documentId", document.getPublicId());
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> view(EsignEnvelope envelope) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", envelope.getPublicId());
        view.put("documentId", documentRepository.findById(envelope.getDocumentInstanceId())
                .map(DocumentInstance::getPublicId).orElse(null));
        view.put("status", envelope.getStatus());
        view.put("recipientName", envelope.getRecipientName());
        view.put("recipientEmail", envelope.getRecipientEmail());
        view.put("sentAt", envelope.getSentAt());
        view.put("viewedAt", envelope.getViewedAt());
        view.put("signedAt", envelope.getSignedAt());
        return view;
    }

    private EsignEnvelope requireEnvelope(UUID publicId) {
        return envelopeRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "E-sign envelope not found"));
    }

    private EsignEnvelope requireEnvelope(String token) {
        TokenService.TokenPayload payload;
        try {
            payload = tokenService.parse(token);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired signing token");
        }
        if (!"ESIGN_SIGN".equals(payload.purpose())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid signing token");
        }
        TenantContext.set(payload.tenantId());
        return requireEnvelope(payload.resourceId());
    }

    private void restoreTenant(String previous) {
        if (previous == null) {
            TenantContext.clear();
        } else {
            TenantContext.set(previous);
        }
    }

    private String generateOtp() {
        if (fixedOtp != null && !fixedOtp.isBlank()) {
            return fixedOtp;
        }
        return String.format("%06d", random.nextInt(1_000_000));
    }

    private String clientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }

    private String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }

    private String tenant() {
        return TenantContext.currentTenant();
    }

    public record CreateRequest(UUID documentId, String recipientName, String recipientEmail, String consentText) {
    }

    public record SignRequest(String otp, Boolean consent) {
    }
}
