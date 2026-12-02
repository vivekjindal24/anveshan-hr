package com.example.hrms.common.records;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;
import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@Entity
@Table(name = "generic_records", indexes = {
        @Index(name = "idx_generic_module_type", columnList = "tenant_id, module, record_type")
})
public class GenericRecord extends BaseEntity {

    @Column(nullable = false, length = 80)
    private String module;

    @Column(name = "record_type", nullable = false, length = 80)
    private String recordType;

    @Column(length = 200)
    private String title;

    @Column(length = 40)
    private String status;

    @Convert(converter = AttributeMapConverter.class)
    @Column(columnDefinition = "TEXT")
    private Map<String, Object> attributes = new HashMap<>();
}
