package com.example.hrms.modules.offboarding;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/offboarding/resignations")
public class OffboardingController extends CrudController<ResignationRequest> {

    private final OffboardingService offboardingService;

    public OffboardingController(ResignationRequestRepository repository, ObjectMapper objectMapper,
                                 OffboardingService offboardingService) {
        super(ResignationRequest.class, repository, objectMapper);
        this.offboardingService = offboardingService;
    }

    @PostMapping("/apply")
    public ResignationRequest apply(@RequestBody ResignationRequest request) {
        return offboardingService.submit(request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_HR')")
    public ResignationRequest approve(@PathVariable Long id,
                                      @RequestParam(required = false) Long approverId,
                                      @RequestParam(required = false) String remarks) {
        return offboardingService.approve(id, approverId, remarks);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_HR')")
    public ResignationRequest reject(@PathVariable Long id,
                                     @RequestParam(required = false) Long approverId,
                                     @RequestParam(required = false) String remarks) {
        return offboardingService.reject(id, approverId, remarks);
    }

    @PostMapping("/{id}/withdraw")
    public ResignationRequest withdraw(@PathVariable Long id,
                                       @RequestParam(required = false) String remarks) {
        return offboardingService.withdraw(id, remarks);
    }

    @GetMapping("/employee/{employeeId}")
    public List<ResignationRequest> byEmployee(@PathVariable Long employeeId) {
        return offboardingService.byEmployee(employeeId);
    }

    @GetMapping("/by-status")
    public List<ResignationRequest> byStatus(@RequestParam(required = false) String status) {
        return offboardingService.byStatus(status);
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        return offboardingService.summary();
    }

    @GetMapping("/{id}/clearance")
    public List<ClearanceItem> clearanceItems(@PathVariable Long id) {
        return offboardingService.clearanceItems(id);
    }

    @PostMapping("/{id}/clearance/{itemId}/complete")
    public ClearanceItem completeClearanceItem(@PathVariable Long id,
                                               @PathVariable Long itemId,
                                               @RequestParam(required = false) String remarks) {
        return offboardingService.completeClearanceItem(id, itemId, remarks);
    }

    @PostMapping("/{id}/clearance/{itemId}/reopen")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_HR')")
    public ClearanceItem reopenClearanceItem(@PathVariable Long id,
                                             @PathVariable Long itemId,
                                             @RequestParam(required = false) String remarks) {
        return offboardingService.reopenClearanceItem(id, itemId, remarks);
    }

    @GetMapping("/{id}/settlement/preview")
    public Map<String, Object> settlementPreview(@PathVariable Long id) {
        return offboardingService.settlementPreview(id);
    }

    @PostMapping("/{id}/settle")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_HR')")
    public ResignationRequest settle(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return offboardingService.settle(id, body);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_HR')")
    public ResignationRequest complete(@PathVariable Long id) {
        return offboardingService.complete(id);
    }
}
