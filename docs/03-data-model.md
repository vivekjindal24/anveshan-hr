# Data Model

Status: Approved v1.0
Date: 2026-11-24

## 1. Conventions

- PostgreSQL 17; Flyway forward-only migrations.
- Internal primary keys: `bigint generated always as identity`.
- Public identifiers: `uuid` on externally exposed aggregates.
- Tenant column: `tenant_id bigint not null` on all business tables.
- Legal-entity column where statutory scope applies.
- Timestamps: `timestamptz`, stored UTC.
- Money: `numeric(14,2)` or `numeric(16,2)` for aggregates.
- Dates: `date`.
- Optimistic locking: `version bigint not null default 0`.
- Audit columns: `created_at`, `created_by`, `updated_at`, `updated_by`.
- Effective dating: `effective_from date`, `effective_to date null`, `recorded_at timestamptz`.
- No hard delete for statutory records. Use status and effective end dates.
- JSON only for optional metadata or rule parameters; never core payroll/HR fields.

## 2. Platform

### tenant
`id`, `public_id`, `name`, `slug`, `status`, `timezone`, `currency`, `locale`, `created_at`, `updated_at`.

### legal_entity
`id`, `public_id`, `tenant_id`, `name`, `code`, `cin`, `gstin`, `pan`, `registered_address`, `state_code`, `status`, timestamps.

### location
`id`, `public_id`, `tenant_id`, `legal_entity_id`, `name`, `code`, `address`, `state_code`, `country`, `timezone`, `status`.

### user_account
`id`, `public_id`, `tenant_id`, `auth_subject` (Keycloak subject), `username`, `email`, `display_name`, `status`, `last_login_at`, `mfa_required`, timestamps.

### role
`id`, `tenant_id`, `code`, `name`, `description`, `built_in`.

### permission
`id`, `code`, `resource`, `action`, `description`.

### role_assignment
`id`, `tenant_id`, `user_id`, `role_id`, `scope_type`, `scope_id`, `effective_from`, `effective_to`.

### role_permission
`role_id`, `permission_id`.

### audit_log
`id`, `tenant_id`, `actor_id`, `actor_type`, `action`, `resource_type`, `resource_id`, `before_json`, `after_json` (redacted), `ip`, `user_agent`, `request_id`, `occurred_at`, `prev_hash`, `entry_hash`.

Append-only. Revoke update/delete from the application role. Index by tenant/time, resource, actor.

### outbox_event
`id`, `tenant_id`, `event_type`, `aggregate_type`, `aggregate_id`, `payload_json`, `status`, `attempts`, `available_at`, `locked_at`, `last_error`, `created_at`, `processed_at`.

### idempotency_key
`id`, `tenant_id`, `key`, `request_hash`, `response_status`, `response_body`, `expires_at`, `created_at`.

### file_object
`id`, `public_id`, `tenant_id`, `storage_key`, `original_name`, `content_type`, `size_bytes`, `sha256`, `scan_status`, `status`, `created_at`.

### job_execution
`id`, `tenant_id`, `job_type`, `job_key`, `status`, `started_at`, `finished_at`, `attempts`, `error`, `metadata_json`.

### notification
`id`, `tenant_id`, `recipient_user_id`, `channel`, `template_key`, `subject`, `body`, `status`, `read_at`, `sent_at`, `error`, timestamps.

### notification_preference
`id`, `tenant_id`, `user_id`, `channel`, `category`, `enabled`.

## 3. Organization

### org_unit
`id`, `public_id`, `tenant_id`, `legal_entity_id`, `parent_id`, `type`, `name`, `code`, `manager_employee_id`, `effective_from`, `effective_to`, `status`.

### job_family
`id`, `tenant_id`, `name`, `code`, `description`, `status`.

### job_profile
`id`, `public_id`, `tenant_id`, `job_family_id`, `title`, `code`, `grade_id`, `description`, `status`.

### position
`id`, `public_id`, `tenant_id`, `legal_entity_id`, `org_unit_id`, `job_profile_id`, `location_id`, `code`, `title`, `headcount`, `status`.

### grade
`id`, `tenant_id`, `code`, `name`, `level`, `status`.

### cost_center
`id`, `tenant_id`, `legal_entity_id`, `code`, `name`, `status`.

## 4. People

### person
`id`, `public_id`, `tenant_id`, `first_name`, `middle_name`, `last_name`, `preferred_name`, `date_of_birth`, `gender`, `personal_email`, `work_email`, `phone`, `address_json`, `status`, timestamps.

### employment
`id`, `public_id`, `tenant_id`, `legal_entity_id`, `person_id`, `employee_code`, `status`, `employment_type`, `date_of_joining`, `date_of_confirmation`, `probation_end_date`, `date_of_exit`, `exit_reason`, `work_email`, `work_phone`, timestamps.

### job_assignment
`id`, `tenant_id`, `employment_id`, `org_unit_id`, `position_id`, `job_profile_id`, `manager_employment_id`, `dotted_manager_employment_id`, `location_id`, `cost_center_id`, `effective_from`, `effective_to`, `recorded_at`, `supersedes_id`.

### compensation
`id`, `tenant_id`, `employment_id`, `currency`, `annual_ctc`, `effective_from`, `effective_to`, `recorded_at`, `supersedes_id`, `status`.

### compensation_line
`id`, `tenant_id`, `compensation_id`, `component_id`, `amount`, `currency`, `frequency`, `taxable`, `pf_wage`, `esi_wage`, `pt_wage`, `lwf_wage`.

### statutory_profile
`id`, `tenant_id`, `employment_id`, `pan_masked`, `pan_encrypted`, `aadhaar_last4`, `aadhaar_hash`, `uan`, `esic_ip`, `pf_applicable`, `esi_applicable`, `pt_state_code`, `lwf_state_code`, `tax_regime`, `effective_from`, `effective_to`.

### bank_account
`id`, `tenant_id`, `employment_id`, `bank_name`, `account_number_masked`, `account_number_encrypted`, `ifsc`, `branch`, `account_type`, `primary_account`, `effective_from`, `effective_to`.

### emergency_contact
`id`, `tenant_id`, `person_id`, `name`, `relationship`, `phone`, `email`, `is_primary`.

### education
`id`, `tenant_id`, `person_id`, `institution`, `degree`, `specialization`, `start_date`, `end_date`, `grade`.

### experience
`id`, `tenant_id`, `person_id`, `employer`, `title`, `start_date`, `end_date`, `reason_for_leaving`.

### employee_document
`id`, `public_id`, `tenant_id`, `employment_id`, `document_type`, `file_object_id`, `status`, `issued_on`, `expires_on`, `verified_by`, `verified_at`, `remarks`.

## 5. Onboarding

### offer
`id`, `public_id`, `tenant_id`, `candidate_person_id`, `legal_entity_id`, `job_profile_id`, `position_id`, `location_id`, `status`, `offered_ctc`, `currency`, `joining_date`, `expires_on`, `approved_by`, `approved_at`, `sent_at`, `accepted_at`, `declined_at`, `document_id`, `created_by`, timestamps.

### onboarding_case
`id`, `public_id`, `tenant_id`, `offer_id`, `employment_id`, `status`, `start_date`, `target_completion_date`, `completed_at`, timestamps.

### onboarding_task
`id`, `tenant_id`, `onboarding_case_id`, `template_key`, `title`, `assignee_type`, `assignee_id`, `status`, `due_date`, `completed_at`, `evidence_file_id`, `remarks`.

## 6. Documents and Workflow

### document_template
`id`, `public_id`, `tenant_id`, `template_key`, `name`, `version`, `body_html`, `css`, `status`, `effective_from`, `effective_to`, `created_by`, timestamps.

### document_instance
`id`, `public_id`, `tenant_id`, `template_id`, `template_version`, `document_type`, `employment_id`, `offer_id`, `offboarding_case_id`, `merge_data_json`, `file_object_id`, `sha256`, `status`, `issued_on`, `signed_at`, `voided_at`, timestamps.

### esign_envelope
`id`, `public_id`, `tenant_id`, `document_instance_id`, `status`, `recipient_name`, `recipient_email`, `otp_hash`, `otp_expires_at`, `consent_text`, `sent_at`, `viewed_at`, `signed_at`, `ip`, `user_agent`, `audit_json`.

### workflow_definition
`id`, `tenant_id`, `key`, `version`, `name`, `definition_json`, `status`, `effective_from`, `effective_to`.

### workflow_instance
`id`, `public_id`, `tenant_id`, `workflow_key`, `workflow_version`, `business_type`, `business_id`, `status`, `current_step`, `started_by`, `started_at`, `completed_at`.

### approval_task
`id`, `public_id`, `tenant_id`, `workflow_instance_id`, `step_key`, `assignee_type`, `assignee_id`, `status`, `due_at`, `delegated_to`, `decided_by`, `decided_at`, `decision`, `remarks`.

## 7. Leave and Attendance

### leave_type
`id`, `tenant_id`, `code`, `name`, `paid`, `encashable`, `carry_forward`, `requires_document`, `status`.

### leave_policy
`id`, `tenant_id`, `leave_type_id`, `legal_entity_id`, `accrual_frequency`, `accrual_amount`, `proration_enabled`, `probation_eligible`, `max_balance`, `carry_forward_limit`, `expiry_months`, `effective_from`, `effective_to`, `status`.

### leave_ledger
`id`, `tenant_id`, `employment_id`, `leave_type_id`, `leave_year`, `transaction_type`, `days`, `balance_after`, `reference_type`, `reference_id`, `effective_date`, `created_at`.

### leave_request
`id`, `public_id`, `tenant_id`, `employment_id`, `leave_type_id`, `from_date`, `to_date`, `total_days`, `reason`, `status`, `applied_at`, `decided_by`, `decided_at`, `decision_remarks`.

### leave_request_day
`id`, `tenant_id`, `leave_request_id`, `leave_date`, `day_fraction`, `status`.

### holiday_calendar
`id`, `tenant_id`, `legal_entity_id`, `name`, `year`, `status`.

### holiday
`id`, `tenant_id`, `holiday_calendar_id`, `holiday_date`, `name`, `type`, `optional`.

### shift
`id`, `tenant_id`, `name`, `code`, `start_time`, `end_time`, `grace_minutes`, `half_day_minutes`, `full_day_minutes`, `overtime_enabled`, `status`.

### roster
`id`, `tenant_id`, `employment_id`, `shift_id`, `roster_date`, `status`.

### attendance_record
`id`, `tenant_id`, `employment_id`, `attendance_date`, `shift_id`, `first_in`, `last_out`, `worked_minutes`, `status`, `source`, `locked`, `created_at`, `updated_at`.

### attendance_event
`id`, `tenant_id`, `employment_id`, `event_time`, `event_type`, `source`, `device_id`, `raw_json`, `created_at`.

### attendance_regularization
`id`, `public_id`, `tenant_id`, `employment_id`, `attendance_date`, `requested_in`, `requested_out`, `reason`, `status`, `decided_by`, `decided_at`, `remarks`.

### overtime_record
`id`, `tenant_id`, `employment_id`, `overtime_date`, `minutes`, `rate_multiplier`, `status`, `approved_by`, `approved_at`.

## 8. Payroll

### salary_component
`id`, `tenant_id`, `code`, `name`, `type` (`EARNING`, `DEDUCTION`, `EMPLOYER_CONTRIBUTION`, `REIMBURSEMENT`), `taxable`, `pf_wage`, `esi_wage`, `pt_wage`, `lwf_wage`, `prorate`, `sequence`, `status`.

### salary_structure
`id`, `public_id`, `tenant_id`, `name`, `code`, `effective_from`, `effective_to`, `status`.

### salary_structure_line
`id`, `tenant_id`, `salary_structure_id`, `component_id`, `calculation_type`, `amount`, `percentage`, `sequence`.

### employee_compensation
`id`, `tenant_id`, `employment_id`, `salary_structure_id`, `annual_ctc`, `monthly_gross`, `currency`, `effective_from`, `effective_to`, `status`.

### employee_compensation_line
`id`, `tenant_id`, `employee_compensation_id`, `component_id`, `amount`, `currency`, `sequence`.

### payroll_input
`id`, `tenant_id`, `payroll_run_id`, `employment_id`, `input_type`, `reference_id`, `amount`, `days`, `metadata_json`.

### payroll_run
`id`, `public_id`, `tenant_id`, `legal_entity_id`, `month`, `year`, `status`, `run_type`, `version_no`, `employee_count`, `total_gross`, `total_deductions`, `total_net`, `total_employer_cost`, `prepared_by`, `approved_by`, `locked_at`, `processed_at`, `paid_at`, timestamps.

### payroll_run_employee
`id`, `tenant_id`, `payroll_run_id`, `employment_id`, `status`, `paid_days`, `lop_days`, `gross`, `deductions`, `net`, `employer_cost`, `error`, timestamps.

### payslip
`id`, `public_id`, `tenant_id`, `payroll_run_id`, `employment_id`, `month`, `year`, `gross`, `deductions`, `net`, `status`, `document_instance_id`, `published_at`.

### payslip_line
`id`, `tenant_id`, `payslip_id`, `component_id`, `component_code`, `component_name`, `type`, `amount`, `taxable`, `sequence`.

### statutory_contribution
`id`, `tenant_id`, `payslip_id`, `scheme`, `employee_amount`, `employer_amount`, `wage_base`, `rule_code`, `rule_version`.

### statutory_rule_set
`id`, `tenant_id`, `country`, `state_code`, `financial_year`, `version`, `status`, `effective_from`, `effective_to`, `checksum`.

### statutory_rule
`id`, `tenant_id`, `rule_set_id`, `rule_code`, `category`, `parameters_json`, `effective_from`, `effective_to`.

### tax_profile
`id`, `tenant_id`, `employment_id`, `financial_year`, `regime`, `status`, `declared_at`, `locked_at`.

### tax_declaration
`id`, `tenant_id`, `tax_profile_id`, `section`, `description`, `declared_amount`, `approved_amount`, `status`.

### tax_proof
`id`, `tenant_id`, `tax_declaration_id`, `file_object_id`, `amount`, `status`, `verified_by`, `verified_at`.

### tax_computation
`id`, `tenant_id`, `employment_id`, `financial_year`, `month`, `taxable_income`, `tax_before_rebate`, `rebate`, `surcharge`, `cess`, `total_tax`, `tds_deducted`, `rule_version`.

### bank_file
`id`, `public_id`, `tenant_id`, `payroll_run_id`, `bank_code`, `format`, `status`, `file_object_id`, `checksum`, `created_by`, `approved_by`, `created_at`.

### bank_file_line
`id`, `tenant_id`, `bank_file_id`, `employment_id`, `amount`, `account_number_masked`, `ifsc`, `status`.

### statutory_return
`id`, `public_id`, `tenant_id`, `return_type`, `period_month`, `period_year`, `status`, `file_object_id`, `acknowledgement_no`, `filed_at`, `remarks`.

### compliance_calendar
`id`, `tenant_id`, `legal_entity_id`, `compliance_type`, `period`, `due_date`, `status`, `owner_user_id`, `evidence_file_id`, `completed_at`.

## 9. Offboarding

### offboarding_case
`id`, `public_id`, `tenant_id`, `employment_id`, `type`, `status`, `requested_by`, `requested_at`, `resignation_date`, `last_working_date`, `notice_period_days`, `reason`, `approved_by`, `approved_at`, `settled_at`, `completed_at`.

### clearance_item
`id`, `tenant_id`, `offboarding_case_id`, `department`, `title`, `assignee_type`, `assignee_id`, `status`, `completed_at`, `remarks`, `evidence_file_id`.

### settlement
`id`, `public_id`, `tenant_id`, `offboarding_case_id`, `status`, `gratuity`, `leave_encashment`, `notice_recovery`, `other_deductions`, `net_payable`, `approved_by`, `approved_at`, `paid_at`, `remarks`.

### settlement_line
`id`, `tenant_id`, `settlement_id`, `component_code`, `description`, `amount`, `type`.

### exit_interview
`id`, `tenant_id`, `offboarding_case_id`, `conducted_by`, `conducted_at`, `feedback_json`, `status`.

### asset
`id`, `public_id`, `tenant_id`, `asset_tag`, `type`, `make`, `model`, `serial_no`, `status`, `assigned_to_employment_id`, `assigned_at`, `returned_at`.

### asset_assignment
`id`, `tenant_id`, `asset_id`, `employment_id`, `assigned_at`, `returned_at`, `condition`, `remarks`.

## 10. Reporting Read Models

Initial read models/materialized views:

- `mv_headcount_daily`
- `mv_attrition_monthly`
- `mv_leave_liability`
- `mv_payroll_cost_monthly`
- `mv_compliance_status`
- `mv_document_expiry`

Refresh job runs after relevant domain changes or on schedule. Reports enforce row-level scope.

## 11. Indexing and Partitioning

Required indexes:

- All tenant tables: `(tenant_id, id)`.
- Employee lookups: `(tenant_id, employee_code)`, `(tenant_id, work_email)`, `(tenant_id, status)`.
- Effective-dated: `(tenant_id, employment_id, effective_from, effective_to)`.
- Payroll: `(tenant_id, year, month)`, `(tenant_id, payroll_run_id, employment_id)`.
- Attendance: `(tenant_id, employment_id, attendance_date)`, `(tenant_id, attendance_date)`.
- Audit: `(tenant_id, occurred_at)`, `(tenant_id, resource_type, resource_id)`.
- Outbox: `(status, available_at)`.

Partition candidates when volume requires:

- `audit_log` by month.
- `attendance_event` by month.
- `notification` by month.
- `payslip` by payroll year.
- `outbox_event` by status/age.

## 12. Retention

| Data | Retention |
| --- | --- |
| Payroll, tax, statutory records | 8+ years or applicable law |
| Employee master and exit records | Employment duration plus statutory retention |
| Audit log | 8+ years; legal hold extends |
| Documents | Per document type and legal requirement |
| Candidate data | Defined recruitment retention; consent-based |
| Application logs | 90 days unless incident hold |
| Backups | 35 days daily, 12 months monthly, encrypted offsite |

Retention jobs mark records eligible, require approval, and produce deletion evidence. Legal hold overrides deletion.
