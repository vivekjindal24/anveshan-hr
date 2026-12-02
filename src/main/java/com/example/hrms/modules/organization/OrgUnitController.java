package com.example.hrms.modules.organization;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organization/units")
public class OrgUnitController extends CrudController<OrgUnit> {

    public OrgUnitController(OrgUnitRepository repository, ObjectMapper objectMapper) {
        super(OrgUnit.class, repository, objectMapper);
    }
}
