import { startTransition, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, formatDate, JsonRecord } from '../api';
import { Badge, Button, EmptyState, Field, focusFirstInvalid, PageHeader, Panel, Status } from '../components/Ui';

type LeaveForm = { employeeId: string; leaveTypeId: string; fromDate: string; toDate: string; reason: string };
type LeaveErrors = Partial<Record<keyof LeaveForm, string>>;
const emptyForm: LeaveForm = { employeeId: '', leaveTypeId: '', fromDate: '', toDate: '', reason: '' };
const filters = [
  { value: '', label: 'All requests' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'REJECTED', label: 'Rejected' }
];

function lookup(map: Map<number, JsonRecord>, id: unknown, fallback: string): string {
  const record = map.get(Number(id));
  return String(record?.name || record?.leaveTypeName || record?.employeeCode || record?.title || fallback);
}

export default function Leave() {
  const [searchParams, setSearchParams] = useSearchParams();
  const statusFilter = searchParams.get('status') || '';
  const formRef = useRef<HTMLFormElement>(null);
  const [requests, setRequests] = useState<JsonRecord[]>([]);
  const [employees, setEmployees] = useState<JsonRecord[]>([]);
  const [leaveTypes, setLeaveTypes] = useState<JsonRecord[]>([]);
  const [form, setForm] = useState<LeaveForm>({ ...emptyForm });
  const [errors, setErrors] = useState<LeaveErrors>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);
  const [busyId, setBusyId] = useState<number | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [requestPage, employeePage, typePage] = await Promise.all([
        api<{ content: JsonRecord[] }>('/api/leave/requests?size=100'),
        api<{ content: JsonRecord[] }>('/api/employees?size=100'),
        api<{ content: JsonRecord[] }>('/api/leave/types?size=100')
      ]);
      setRequests(requestPage.content || []);
      setEmployees(employeePage.content || []);
      setLeaveTypes(typePage.content || []);
      setForm((current) => ({
        ...current,
        employeeId: current.employeeId || String(employeePage.content?.[0]?.id || ''),
        leaveTypeId: current.leaveTypeId || String(typePage.content?.[0]?.id || '')
      }));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load leave data. Refresh to try again.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const employeesById = useMemo(() => new Map(employees.map((employee) => [Number(employee.id), employee])), [employees]);
  const typesById = useMemo(() => new Map(leaveTypes.map((type) => [Number(type.id), type])), [leaveTypes]);
  const visibleRequests = useMemo(
    () => statusFilter ? requests.filter((request) => String(request.status) === statusFilter) : requests,
    [requests, statusFilter]
  );

  function update(field: keyof LeaveForm, value: string) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  function setStatusFilter(value: string) {
    const next = new URLSearchParams(searchParams);
    if (value) next.set('status', value);
    else next.delete('status');
    startTransition(() => setSearchParams(next, { replace: true }));
  }

  async function apply(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const nextErrors: LeaveErrors = {};
    if (!form.employeeId) nextErrors.employeeId = 'Select an employee.';
    if (!form.leaveTypeId) nextErrors.leaveTypeId = 'Select a leave type.';
    if (!form.fromDate) nextErrors.fromDate = 'Choose a start date.';
    if (!form.toDate) nextErrors.toDate = 'Choose an end date.';
    if (form.fromDate && form.toDate && form.toDate < form.fromDate) nextErrors.toDate = 'The end date must be on or after the start date.';
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      requestAnimationFrame(() => focusFirstInvalid(formRef.current));
      return;
    }

    setBusy(true);
    setError('');
    setNotice('');
    try {
      await api('/api/leave/requests/apply', {
        method: 'POST',
        body: JSON.stringify({
          employeeId: Number(form.employeeId),
          leaveTypeId: Number(form.leaveTypeId),
          fromDate: form.fromDate,
          toDate: form.toDate,
          reason: form.reason.trim()
        })
      });
      setForm({ ...emptyForm });
      setErrors({});
      setNotice('Leave request submitted for review.');
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to submit the request. Check the dates and try again.');
    } finally {
      setBusy(false);
    }
  }

  async function action(id: number, kind: 'approve' | 'reject') {
    setBusyId(id);
    setError('');
    setNotice('');
    try {
      await api(`/api/leave/requests/${id}/${kind}?remarks=${encodeURIComponent('Reviewed in HRMS Workspace')}`, { method: 'POST' });
      setNotice(kind === 'approve' ? 'Leave request approved.' : 'Leave request rejected.');
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : `Unable to ${kind} the request. Try again.`);
    } finally {
      setBusyId(null);
    }
  }

  return (
    <>
      <PageHeader eyebrow="Time off" title="Leave" description="Submit requests and review the approval queue." meta={`${requests.length} total requests`} />

      <Status kind="loading" message={loading ? 'Loading leave data…' : undefined} />
      <Status kind="error" message={error} />
      <Status kind="success" message={notice} />

      <Panel>
        <Panel.Header title="Apply for leave" description="Choose an employee, leave type, and date range." />
        <Panel.Body>
          <form ref={formRef} className="form-grid" onSubmit={apply} noValidate>
            <Field label="Employee" name="employeeId" error={errors.employeeId}>
              <select id="employeeId" name="employeeId" required autoComplete="off" value={form.employeeId} onChange={(event) => update('employeeId', event.target.value)}>
                <option value="">Select employee</option>
                {employees.map((employee) => (
                  <option key={employee.id} value={employee.id}>{employee.employeeCode} - {employee.firstName} {employee.lastName}</option>
                ))}
              </select>
            </Field>
            <Field label="Leave type" name="leaveTypeId" error={errors.leaveTypeId}>
              <select id="leaveTypeId" name="leaveTypeId" required autoComplete="off" value={form.leaveTypeId} onChange={(event) => update('leaveTypeId', event.target.value)}>
                <option value="">Select type</option>
                {leaveTypes.map((type) => <option key={type.id} value={type.id}>{type.name || type.code || type.id}</option>)}
              </select>
            </Field>
            <Field label="From" name="fromDate" error={errors.fromDate}>
              <input id="fromDate" name="fromDate" type="date" required autoComplete="off" value={form.fromDate} onChange={(event) => update('fromDate', event.target.value)} />
            </Field>
            <Field label="To" name="toDate" error={errors.toDate}>
              <input id="toDate" name="toDate" type="date" required autoComplete="off" value={form.toDate} onChange={(event) => update('toDate', event.target.value)} />
            </Field>
            <Field label="Reason" name="reason" className="span-2" hint="Optional context for the approver.">
              <input id="reason" name="reason" autoComplete="off" placeholder="Add a short reason…" value={form.reason} onChange={(event) => update('reason', event.target.value)} />
            </Field>
            <div className="form-actions">
              <Button variant="primary" type="submit" busy={busy}>{busy ? 'Submitting…' : 'Submit request'}</Button>
            </div>
          </form>
        </Panel.Body>
      </Panel>

      <Panel>
        <Panel.Header title="Leave requests" description="Filter the queue without leaving the page." actions={<span className="count-chip">{visibleRequests.length} shown</span>} />
        <Panel.Body className="panel__body--flush">
          <div className="filter-row" role="group" aria-label="Filter leave requests by status">
            {filters.map((filter) => (
              <button
                key={filter.value}
                type="button"
                className={`filter-chip${statusFilter === filter.value ? ' is-active' : ''}`}
                aria-pressed={statusFilter === filter.value}
                onClick={() => setStatusFilter(filter.value)}
              >
                {filter.label}
              </button>
            ))}
          </div>
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Leave requests</caption>
              <thead>
                <tr>
                  <th scope="col">Employee</th>
                  <th scope="col">Type</th>
                  <th scope="col">From</th>
                  <th scope="col">To</th>
                  <th scope="col">Days</th>
                  <th scope="col">Status</th>
                  <th scope="col">Reason</th>
                  <th scope="col"><span className="sr-only">Actions</span></th>
                </tr>
              </thead>
              <tbody>
                {visibleRequests.map((row) => (
                  <tr key={row.id}>
                    <td><strong>{lookup(employeesById, row.employeeId, `#${row.employeeId}`)}</strong></td>
                    <td>{lookup(typesById, row.leaveTypeId, `#${row.leaveTypeId}`)}</td>
                    <td>{formatDate(row.fromDate)}</td>
                    <td>{formatDate(row.toDate)}</td>
                    <td className="numeric">{row.days ?? '-'}</td>
                    <td><Badge>{row.status}</Badge></td>
                    <td className="truncate-cell">{row.reason || '-'}</td>
                    <td>
                      {row.status === 'PENDING' ? (
                        <div className="row-actions">
                          <Button size="small" busy={busyId === Number(row.id)} onClick={() => void action(Number(row.id), 'approve')}>Approve</Button>
                          <Button size="small" variant="danger" disabled={busyId === Number(row.id)} onClick={() => void action(Number(row.id), 'reject')}>Reject</Button>
                        </div>
                      ) : null}
                    </td>
                  </tr>
                ))}
                {!visibleRequests.length ? (
                  <tr><td colSpan={8}><EmptyState title="No leave requests" description={statusFilter ? 'Try another status filter.' : 'Submit a request to start the queue.'} /></td></tr>
                ) : null}
              </tbody>
            </table>
          </div>
        </Panel.Body>
      </Panel>
    </>
  );
}
