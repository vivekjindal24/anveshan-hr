package com.example.hrms.modules.ai;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Getter
@Setter
@Entity
@Table(name = "ai_interactions")
public class AiInteraction extends BaseEntity {

    @Column(length = 60)
    private String capability;

    @Column(length = 4000)
    private String prompt;

    @Column(length = 4000)
    private String answer;

    @Column(length = 60)
    private String provider;

    @Column(name = "employee_id")
    private Long employeeId;
}
