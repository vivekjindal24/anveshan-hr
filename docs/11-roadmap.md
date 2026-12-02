# Roadmap

Status: Approved v1.0
Date: 2026-11-24

## 1. Delivery Model

- Phase-gated delivery.
- No phase starts before the previous gate evidence is recorded.
- Phase 2 may start only after Phase 1 core HR and onboarding contracts are stable.
- Phases 6-8 are post-v1 and may run in parallel where dependencies allow.
- Security, QA, docs, and observability are continuous workstreams.

## 2. Phase Summary

| Phase | Name | Duration | Outcome |
| --- | --- | --- | --- |
| 0 | Foundation, docs, security | 2 weeks | Secure deployable base; contracts frozen |
| 1 | Core HR, onboarding, documents, email | 4 weeks | Hire-to-onboard vertical slice |
| 2 | Leave and attendance | 4 weeks | Time and leave operations |
| 3 | India payroll and compliance | 8 weeks + 2 cycles | Production payroll |
| 4 | Offboarding and F&F | 4 weeks | Exit-to-relieving flow |
| 5 | ESS/MSS, reporting, service desk, pilot | 4 weeks | Production v1 pilot |
| 6 | Talent suite | 8-12 weeks | Recruitment, performance, learning, benefits |
| 7 | Multi-client SaaS | 8-12 weeks | First external tenant |
| 8 | Continuous hardening | Ongoing | Security, scale, compliance |

Production v1 estimate: approximately 6 months with 3-4 engineers. Solo estimate: 10-12 months. Workday-wide parity is multi-year.

## 3. Dependencies

```text
Phase 0
  -> Phase 1
      -> Phase 2
          -> Phase 3
              -> Phase 4
                  -> Phase 5
                      -> Phase 6
                      -> Phase 7
                          -> Phase 8
```

Parallel opportunities:

- Phase 2 frontend can start while Phase 1 documents/email finishes.
- Phase 3 payroll rule research starts in Phase 0 with CA.
- Phase 4 document and clearance design starts during Phase 3.
- Phase 5 reporting read models can start during Phase 3/4.
- Phase 6 modules can be built independently after Phase 5.
- Phase 7 tenancy hardening can start during Phase 5 with architecture work.

## 4. Workstreams

| Workstream | Phase 0 | Phase 1-5 | Phase 6-8 |
| --- | --- | --- | --- |
| Platform/security | Upgrade, Keycloak, RLS, audit, Compose | Harden, scan, scale | HA, SaaS isolation |
| Domain/API | Contracts, typed base | HR, leave, payroll, exit | Talent, billing |
| Frontend | BFF auth, app shell | Domain features, accessibility | SaaS admin, talent |
| Payroll/compliance | Spec, CA kickoff | Rules, tests, parallel run | Annual updates |
| QA/security | CI, test harness | E2E, DAST, load | Pen test, audits |
| Docs/training | All v1 docs | User/admin runbooks | SaaS docs |

## 5. Team

Minimum:

- Tech lead/backend
- Backend/payroll engineer
- Frontend engineer
- Platform/QA engineer
- Part-time product/HR operations
- Part-time CA
- Part-time labour lawyer

If fewer engineers, serialize phases and extend timeline. Do not skip security, payroll validation, or accessibility.

## 6. Release Strategy

- Development: local Docker Compose.
- Staging: production-like Compose project.
- Pilot: 50-100 employees, two payroll cycles.
- Production: phased rollout by legal entity/department.
- Feature flags for risky features.
- Hypercare for two payroll cycles.
- No big-bang payroll cutover without parallel run.

## 7. Post-v1 Roadmap

### Phase 6: Talent

- Recruitment and candidate pipeline.
- Performance and goals.
- Learning.
- Compensation planning.
- Benefits.
- Workforce planning.
- Engagement.
- Advanced analytics.

### Phase 7: SaaS

- Tenant provisioning and branding.
- Plans, billing, invoices, payments.
- SSO/SAML/SCIM.
- Public API/webhooks.
- Support access and audit.
- DPDP processor and SOC 2/ISO readiness.
- HA and scale.

### Phase 8: Continuous

- Monthly scans.
- Quarterly restore/access reviews.
- Annual pen test.
- Statutory updates.
- Capacity and cost optimization.

## 8. Milestones and Evidence

| Gate | Evidence |
| --- | --- |
| G0 | Docs approved, Compose stack, Keycloak login, RLS tests, P0/P1 closed, backup restore |
| G1 | Offer-to-onboarding E2E, documents, email, RBAC |
| G2 | Leave/attendance E2E, payroll input reconciliation |
| G3 | CA golden tests, two parallel payroll cycles, bank/statutory outputs |
| G4 | Exit E2E, F&F, letters, access revocation |
| G5 | UAT, DAST/pen test, restore drill, pilot go-live |
| G6 | Talent modules tested and launched |
| G7 | First external tenant, billing, isolation tests |
| G8 | Ongoing compliance/security evidence |
