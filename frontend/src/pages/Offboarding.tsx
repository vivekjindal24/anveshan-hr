import { startTransition, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, formatDate, formatMoney, JsonRecord } from '../api';
import {
  Badge, Button, ConfirmDialog, EmptyState, Field, focusFirstInvalid, PageHeader, Panel, Stat, Status
} from '../components/Ui';

type ResignationForm = {
  employeeId: string;
  resignationDate: string;
  lastWorkingDate: string;
  noticePeriodDays: string;
  reason: string;
};

type ResignationErrors = Partial<Record<keyof ResignationForm, string>>;

type SettlementForm = {
  gratuity: string;
  leaveEncashment: string;
  noticePayRecovery: string;
  otherDeductions: string;
  remarks: string;
};

const filters = [
  { value: '', label: 'All cases' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'CLEARANCE_IN_PROGRESS', label: 'In clearance' },
  { value: 'CLEARANCE_COMPLETE', label: 'Ready to settle' },
  { value: 'SETTLED', label: 'Settled' },
  { value: 'COMPLETED', label: 'Completed' },
  { value: 'REJECTED', label: 'Rejected' },
  { value: 'WITHDRAWN', label: 'Withdrawn' }
];

const statusCopy: Record<string, string> = {
  PENDING: 'Pending approval',
  APPROVED: 'Approved',
  CLEARANCE_IN_PROGRESS: 'Clearance in progress',
  CLEARANCE_COMPLETE: 'Clearance complete',
  SETTLED: 'Settled',
  COMPLETED: 'Completed',
  REJECTED: 'Rejected',
  WITHDRAWN: 'Withdrawn'
};

const badgeCopy: Record<string, string> = {
  PENDING: 'Pending',
  APPROVED: 'Approved',
  CLEARANCE_IN_PROGRESS: 'Pending',
  CLEARANCE_COMPLETE: 'Completed',
  SETTLED: 'Processed',
  COMPLETED: 'Completed',
  REJECTED: 'Rejected',
  WITHDRAWN: 'Cancelled'
};

function today(): string {
  return new Date().toISOString().slice(0, 10);
}

function employeeLabel(employee: JsonRecord | undefined, fallback = 'Employee'): string {
  const name = `${String(employee?.firstName || '')} ${String(employee?.lastName || '')}`.trim();
  return name || String(employee?.employeeCode || '') || fallback;
}

function badgeText(status: unknown): string {
  const value = String(status || '');
  return badgeCopy[value] || 'Pending';
}

function statusText(status: unknown): string {
  const value = String(status || '');
  return statusCopy[value] || value;
}

function emptyForm(employeeId = ''): ResignationForm {
  return {
    employeeId,
    resignationDate: today(),
    lastWorkingDate: today(),
    noticePeriodDays: '30',
    reason: ''
  };
}

export default function Offboarding() {
  const [searchParams, setSearchParams] = useSearchParams();
  const statusFilter = searchParams.get('status') || '';
  const rawId = searchParams.get('id');
  const selectedId = rawId ? Number(rawId) : null;
  const formRef = useRef<HTMLFormElement>(null);

  const [requests, setRequests] = useState<JsonRecord[]>([]);
  const [employees, setEmployees] = useState<JsonRecord[]>([]);
  const [summary, setSummary] = useState<JsonRecord>({});
  const [detail, setDetail] = useState<JsonRecord | null>(null);
  const [clearance, setClearance] = useState<JsonRecord[]>([]);
  const [preview, setPreview] = useState<JsonRecord | null>(null);
  const [form, setForm] = useState<ResignationForm>(emptyForm());
  const [errors, setErrors] = useState<ResignationErrors>({});
  const [settlement, setSettlement] = useState<SettlementForm>({
    gratuity: '0', leaveEncashment: '0', noticePayRecovery: '0', otherDeductions: '0', remarks: ''
  });
  const [loading, setLoading] = useState(true);
  const [detailLoading, setDetailLoading] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState('');
  const [busyId, setBusyId] = useState<number | null>(null);
  const [confirmComplete, setConfirmComplete] = useState(false);
  const [detailToken, setDetailToken] = useState(0);

  function setParam(key: string, value: string | number | null) {
    const next = new URLSearchParams(searchParams);
    if (value === null || value === '') next.delete(key);
    else next.set(key, String(value));
    startTransition(() => setSearchParams(next, { replace: true }));
  }

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [requestPage, employeePage, summaryResult] = await Promise.all([
        api<{ content: JsonRecord[] }>('/api/offboarding/resignations?size=200'),
        api<{ content: JsonRecord[] }>('/api/employees?size=100'),
        api<JsonRecord>('/api/offboarding/resignations/summary')
      ]);
      setRequests(requestPage.content || []);
      setEmployees(employeePage.content || []);
      setSummary(summaryResult || {});
      setForm((current) => current.employeeId ? current : emptyForm(String(employeePage.content?.[0]?.id || '')));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load offboarding data. Refresh to try again.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    if (!selectedId && requests.length) {
      setParam('id', requests[0].id);
    }
  }, [selectedId, requests]);

  useEffect(() => {
    if (!selectedId) {
      setDetail(null);
      setClearance([]);
      setPreview(null);
      return;
    }
    let active = true;
    setDetailLoading(true);
    Promise.all([
      api<JsonRecord>(`/api/offboarding/resignations/${selectedId}`),
      api<JsonRecord[]>(`/api/offboarding/resignations/${selectedId}/clearance`),
      api<JsonRecord>(`/api/offboarding/resignations/${selectedId}/settlement/preview`)
    ]).then(([detailResult, clearanceResult, previewResult]) => {
      if (!active) return;
      setDetail(detailResult);
      setClearance(clearanceResult || []);
      setPreview(previewResult || null);
      setSettlement({
        gratuity: String(previewResult?.gratuity ?? 0),
        leaveEncashment: String(previewResult?.leaveEncashment ?? 0),
        noticePayRecovery: String(previewResult?.noticePayRecovery ?? 0),
        otherDeductions: '0',
        remarks: ''
      });
      setError('');
    }).catch((cause: unknown) => {
      if (active) setError(cause instanceof Error ? cause.message : 'Unable to load this resignation.');
    }).finally(() => {
      if (active) setDetailLoading(false);
    });
    return () => {
      active = false;
    };
  }, [selectedId, detailToken]);

  const employeesById = useMemo(() => new Map(employees.map((employee) => [Number(employee.id), employee])), [employees]);
  const visibleRequests = useMemo(
    () => statusFilter ? requests.filter((request) => String(request.status) === statusFilter) : requests,
    [requests, statusFilter]
  );
  const activeRequest = detail || requests.find((request) => Number(request.id) === selectedId) || null;
  const completedClearance = clearance.filter((item) => String(item.status) === 'DONE').length;
  const activeOffboardings = Number(summary.active || 0);
  const pendingApprovals = Number(summary.pendingApprovals || 0);

  function update(field: keyof ResignationForm, value: string) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  function updateSettlement(field: keyof SettlementForm, value: string) {
    setSettlement((current) => ({ ...current, [field]: value }));
  }

  async function refresh() {
    await load();
    setDetailToken((value) => value + 1);
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const nextErrors: ResignationErrors = {};
    if (!form.employeeId) nextErrors.employeeId = 'Select an employee.';
    if (!form.resignationDate) nextErrors.resignationDate = 'Choose a resignation date.';
    if (!form.lastWorkingDate) nextErrors.lastWorkingDate = 'Choose a last working date.';
    if (form.resignationDate && form.lastWorkingDate && form.lastWorkingDate < form.resignationDate) {
      nextErrors.lastWorkingDate = 'The last working date must be on or after the resignation date.';
    }
    if (form.noticePeriodDays && Number(form.noticePeriodDays) < 1) nextErrors.noticePeriodDays = 'Use at least one day.';
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      requestAnimationFrame(() => focusFirstInvalid(formRef.current));
      return;
    }
    setBusy('submit');
    setError('');
    setNotice('');
    try {
      const created = await api<JsonRecord>('/api/offboarding/resignations/apply', {
        method: 'POST',
        body: JSON.stringify({
          employeeId: Number(form.employeeId),
          resignationDate: form.resignationDate,
          lastWorkingDate: form.lastWorkingDate,
          noticePeriodDays: Number(form.noticePeriodDays || 30),
          reason: form.reason.trim()
        })
      });
      setForm(emptyForm(form.employeeId));
      setNotice('Resignation submitted for approval.');
      setParam('id', created.id);
      await refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to submit the resignation.');
    } finally {
      setBusy('');
    }
  }

  async function action(id: number, kind: 'approve' | 'reject' | 'withdraw') {
    setBusyId(id);
    setError('');
    setNotice('');
    try {
      await api(`/api/offboarding/resignations/${id}/${kind}?remarks=${encodeURIComponent('Reviewed in HRMS Workspace')}`, {
        method: 'POST'
      });
      setNotice(kind === 'approve' ? 'Resignation approved. Clearance is now open.' : `Resignation ${kind === 'reject' ? 'rejected' : 'withdrawn'}.`);
      await refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : `Unable to ${kind} the resignation.`);
    } finally {
      setBusyId(null);
    }
  }

  async function toggleClearance(item: JsonRecord) {
    const done = String(item.status) === 'DONE';
    setBusy(`clearance-${item.id}`);
    setError('');
    setNotice('');
    try {
      await api(`/api/offboarding/resignations/${selectedId}/clearance/${item.id}/${done ? 'reopen' : 'complete'}?remarks=${encodeURIComponent(done ? 'Reopened for follow-up' : 'Completed in HRMS Workspace')}`, {
        method: 'POST'
      });
      setNotice(done ? 'Clearance item reopened.' : 'Clearance item completed.');
      await refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to update the clearance item.');
    } finally {
      setBusy('');
    }
  }

  async function releaseSettlement() {
    if (!selectedId) return;
    setBusy('settle');
    setError('');
    setNotice('');
    try {
      await api(`/api/offboarding/resignations/${selectedId}/settle`, {
        method: 'POST',
        body: JSON.stringify({
          gratuity: Number(settlement.gratuity || 0),
          leaveEncashment: Number(settlement.leaveEncashment || 0),
          noticePayRecovery: Number(settlement.noticePayRecovery || 0),
          otherDeductions: Number(settlement.otherDeductions || 0),
          remarks: settlement.remarks.trim()
        })
      });
      setNotice('Final settlement released.');
      await refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to release the final settlement.');
    } finally {
      setBusy('');
    }
  }

  async function completeOffboarding() {
    if (!selectedId) return;
    setBusy('complete');
    setError('');
    setNotice('');
    try {
      await api(`/api/offboarding/resignations/${selectedId}/complete`, { method: 'POST' });
      setNotice('Offboarding completed. Employee record is now inactive.');
      await refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to complete offboarding.');
    } finally {
      setBusy('');
      setConfirmComplete(false);
    }
  }

  return (
    <>
      <PageHeader
        eyebrow="Employee lifecycle"
        title="Offboarding"
        description="Submit resignations, review approvals, close clearance tasks, and release final settlement."
        meta={`${requests.length} resignation cases · ${activeOffboardings} active`}
        actions={<Button variant="primary" onClick={() => document.getElementById('resignation-form')?.scrollIntoView({ behavior: 'smooth' })}>New resignation</Button>}
      />

      <Status kind="loading" message={loading ? 'Loading offboarding data…' : undefined} />
      <Status kind="error" message={error} />
      <Status kind="success" message={notice} />

      <div className="stat-grid stat-grid--compact">
        <Stat label="Pending approvals" value={pendingApprovals} tone="amber" />
        <Stat label="Active offboardings" value={activeOffboardings} tone="blue" />
        <Stat label="Settled" value={Number(summary.settled || 0)} tone="sage" />
        <Stat label="Completed" value={Number(summary.completed || 0)} tone="ink" />
      </div>

      <div id="resignation-form">
        <Panel>
          <Panel.Header title="Submit a resignation" description="Capture the notice period and the proposed last working day." />
          <Panel.Body>
            <form ref={formRef} className="form-grid" onSubmit={submit} noValidate>
              <Field label="Employee" name="employeeId" error={errors.employeeId}>
                <select id="employeeId" name="employeeId" value={form.employeeId} onChange={(event) => update('employeeId', event.target.value)}>
                  {employees.map((employee) => (
                    <option key={employee.id} value={employee.id}>{employeeLabel(employee)} · {String(employee.employeeCode || '')}</option>
                  ))}
                </select>
              </Field>
              <Field label="Notice period (days)" name="noticePeriodDays" error={errors.noticePeriodDays}>
                <input id="noticePeriodDays" name="noticePeriodDays" type="number" min="1" value={form.noticePeriodDays} onChange={(event) => update('noticePeriodDays', event.target.value)} />
              </Field>
              <Field label="Resignation date" name="resignationDate" error={errors.resignationDate}>
                <input id="resignationDate" name="resignationDate" type="date" value={form.resignationDate} onChange={(event) => update('resignationDate', event.target.value)} />
              </Field>
              <Field label="Last working date" name="lastWorkingDate" error={errors.lastWorkingDate}>
                <input id="lastWorkingDate" name="lastWorkingDate" type="date" value={form.lastWorkingDate} onChange={(event) => update('lastWorkingDate', event.target.value)} />
              </Field>
              <Field className="span-2" label="Reason" name="reason" hint="Optional context for HR and the reporting manager.">
                <textarea id="reason" name="reason" rows={2} value={form.reason} onChange={(event) => update('reason', event.target.value)} />
              </Field>
              <div className="form-actions span-2">
                <Button variant="primary" type="submit" busy={busy === 'submit'}>Submit resignation</Button>
              </div>
            </form>
          </Panel.Body>
        </Panel>
      </div>

      <Panel>
        <Panel.Header
          title="Resignation queue"
          description="Approve requests, then work through clearance and settlement."
          actions={<span className="count-chip">{visibleRequests.length} shown</span>}
        />
        <Panel.Body>
          <div className="filter-row" aria-label="Filter resignations by status">
            {filters.map((filter) => (
              <button
                key={filter.value || 'all'}
                type="button"
                className={`filter-chip ${statusFilter === filter.value ? 'is-active' : ''}`}
                onClick={() => setParam('status', filter.value)}
              >
                {filter.label}
              </button>
            ))}
          </div>
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Resignation requests</caption>
              <thead>
                <tr>
                  <th scope="col">Employee</th>
                  <th scope="col">Resignation</th>
                  <th scope="col">Last working day</th>
                  <th scope="col" className="numeric">Notice</th>
                  <th scope="col">Status</th>
                  <th scope="col"><span className="sr-only">Actions</span></th>
                </tr>
              </thead>
              <tbody>
                {visibleRequests.length ? visibleRequests.map((request) => (
                  <tr key={request.id} className={Number(request.id) === selectedId ? 'is-selected' : ''}>
                    <td>{employeeLabel(employeesById.get(Number(request.employeeId)), `Employee ${request.employeeId}`)}</td>
                    <td>{formatDate(request.resignationDate)}</td>
                    <td>{formatDate(request.lastWorkingDate)}</td>
                    <td className="numeric">{String(request.noticePeriodDays || '-')}d</td>
                    <td><Badge>{badgeText(request.status)}</Badge></td>
                    <td>
                      <div className="row-actions">
                        {String(request.status) === 'PENDING' ? (
                          <>
                            <Button size="small" variant="primary" busy={busyId === Number(request.id)} onClick={() => void action(Number(request.id), 'approve')}>Approve</Button>
                            <Button size="small" variant="danger" busy={busyId === Number(request.id)} onClick={() => void action(Number(request.id), 'reject')}>Reject</Button>
                            <Button size="small" variant="quiet" busy={busyId === Number(request.id)} onClick={() => void action(Number(request.id), 'withdraw')}>Withdraw</Button>
                          </>
                        ) : null}
                        <Button size="small" variant="quiet" onClick={() => setParam('id', request.id)}>Review</Button>
                      </div>
                    </td>
                  </tr>
                )) : (
                  <tr>
                    <td colSpan={6}>
                      <EmptyState title="No resignation cases" description="Submit a resignation or clear the status filter to see the full queue." />
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </Panel.Body>
      </Panel>

      <Status kind="loading" message={detailLoading ? 'Loading case details…' : undefined} />

      {activeRequest ? (
        <div className="content-grid content-grid--two">
          <div className="form-stack">
            <Panel>
              <Panel.Header
                title={`${employeeLabel(employeesById.get(Number(activeRequest.employeeId)), 'Employee')} · case ${activeRequest.id}`}
                description={statusText(activeRequest.status)}
                actions={<Badge>{badgeText(activeRequest.status)}</Badge>}
              />
              <Panel.Body>
                <dl className="detail-list">
                  <div><dt>Resignation date</dt><dd>{formatDate(activeRequest.resignationDate)}</dd></div>
                  <div><dt>Last working date</dt><dd>{formatDate(activeRequest.lastWorkingDate)}</dd></div>
                  <div><dt>Notice period</dt><dd>{String(activeRequest.noticePeriodDays || '-')} days</dd></div>
                  <div><dt>Reason</dt><dd>{String(activeRequest.reason || '-')}</dd></div>
                  <div><dt>Decision</dt><dd>{String(activeRequest.remarks || '-')}</dd></div>
                  <div><dt>Decision at</dt><dd>{formatDate(activeRequest.actionedAt)}</dd></div>
                </dl>
              </Panel.Body>
            </Panel>

            <Panel>
              <Panel.Header
                title="Clearance checklist"
                description="Every task must be complete before final settlement."
                actions={<span className="count-chip">{completedClearance}/{clearance.length} done</span>}
              />
              <Panel.Body className="checklist">
                {clearance.length ? clearance.map((item) => {
                  const done = String(item.status) === 'DONE';
                  const locked = !['APPROVED', 'CLEARANCE_IN_PROGRESS', 'CLEARANCE_COMPLETE'].includes(String(activeRequest.status));
                  return (
                    <label key={item.id} className={`checklist-item ${done ? 'is-complete' : ''}`}>
                      <input
                        type="checkbox"
                        checked={done}
                        disabled={locked || busy === `clearance-${item.id}`}
                        onChange={() => void toggleClearance(item)}
                      />
                      <span className="check-label">
                        <strong>{String(item.title || '')}</strong>
                        <small>{String(item.ownerName || 'Owner')} · due {formatDate(item.dueDate)}</small>
                      </span>
                      <Badge>{done ? 'Completed' : 'Pending'}</Badge>
                    </label>
                  );
                }) : <EmptyState title="No clearance tasks" description="Tasks are created when the resignation is submitted." />}
              </Panel.Body>
            </Panel>
          </div>

          <div className="form-stack">
            <Panel>
              <Panel.Header title="Final settlement preview" description="Calculated from employee record, leave balance, and notice period." />
              <Panel.Body>
                {preview ? (
                  <div className="calculator-result">
                    <div className="stat-grid stat-grid--compact">
                      <Stat label="Last salary" value={formatMoney(preview.lastSalary)} tone="blue" />
                      <Stat label="Completed service" value={`${Number(preview.completedYears || 0)}y`} tone="ink" />
                      <Stat label="Gratuity" value={formatMoney(preview.gratuity)} tone="sage" />
                      <Stat label="Leave encashment" value={formatMoney(preview.leaveEncashment)} tone="amber" />
                      <Stat label="Notice recovery" value={formatMoney(preview.noticePayRecovery)} tone="coral" />
                      <Stat label="Estimated net" value={formatMoney(preview.estimatedNetPayable)} tone="sage" />
                    </div>
                    <p className="calculator-result__note">{String(preview.gratuityEligible ? 'Gratuity is payable after five completed years.' : 'Gratuity eligibility begins after five completed years.')} Values are illustrative and can be adjusted before release.</p>
                  </div>
                ) : <EmptyState title="No settlement preview" description="Select a resignation to preview dues." />}
              </Panel.Body>
            </Panel>

            <Panel>
              <Panel.Header
                title="Release and close"
                description="Settlement is gated by clearance. Completion deactivates the employee and user account."
              />
              <Panel.Body>
                {String(activeRequest.status) === 'CLEARANCE_COMPLETE' || String(activeRequest.status) === 'SETTLED' || String(activeRequest.status) === 'COMPLETED' ? (
                  <div className="form-stack">
                    <div className="form-grid form-grid--two">
                      <Field label="Gratuity" name="settlementGratuity">
                        <input id="settlementGratuity" name="settlementGratuity" type="number" value={settlement.gratuity} onChange={(event) => updateSettlement('gratuity', event.target.value)} />
                      </Field>
                      <Field label="Leave encashment" name="settlementLeaveEncashment">
                        <input id="settlementLeaveEncashment" name="settlementLeaveEncashment" type="number" value={settlement.leaveEncashment} onChange={(event) => updateSettlement('leaveEncashment', event.target.value)} />
                      </Field>
                      <Field label="Notice pay recovery" name="settlementNoticePayRecovery">
                        <input id="settlementNoticePayRecovery" name="settlementNoticePayRecovery" type="number" value={settlement.noticePayRecovery} onChange={(event) => updateSettlement('noticePayRecovery', event.target.value)} />
                      </Field>
                      <Field label="Other deductions" name="settlementOtherDeductions">
                        <input id="settlementOtherDeductions" name="settlementOtherDeductions" type="number" value={settlement.otherDeductions} onChange={(event) => updateSettlement('otherDeductions', event.target.value)} />
                      </Field>
                      <Field className="span-2" label="Settlement remarks" name="settlementRemarks">
                        <textarea id="settlementRemarks" name="settlementRemarks" rows={2} value={settlement.remarks} onChange={(event) => updateSettlement('remarks', event.target.value)} />
                      </Field>
                    </div>
                    <div className="form-actions">
                      {String(activeRequest.status) === 'CLEARANCE_COMPLETE' ? (
                        <Button variant="primary" busy={busy === 'settle'} onClick={() => void releaseSettlement()}>Release final settlement</Button>
                      ) : null}
                      {String(activeRequest.status) === 'SETTLED' ? (
                        <Button variant="danger" busy={busy === 'complete'} onClick={() => setConfirmComplete(true)}>Complete offboarding</Button>
                      ) : null}
                      {String(activeRequest.status) === 'COMPLETED' ? <Status kind="success" message="Offboarding completed." /> : null}
                    </div>
                  </div>
                ) : (
                  <EmptyState title="Settlement locked" description="Approve the resignation and finish all clearance tasks to unlock settlement." />
                )}
              </Panel.Body>
            </Panel>
          </div>
        </div>
      ) : (
        <Panel>
          <Panel.Body><EmptyState title="No case selected" description="Choose a resignation from the queue to review clearance and settlement." /></Panel.Body>
        </Panel>
      )}

      <ConfirmDialog
        open={confirmComplete}
        title="Complete offboarding?"
        description="The employee record will be marked exited and the linked user account will be deactivated."
        confirmLabel="Complete offboarding"
        onCancel={() => setConfirmComplete(false)}
        onConfirm={() => void completeOffboarding()}
      />
    </>
  );
}
