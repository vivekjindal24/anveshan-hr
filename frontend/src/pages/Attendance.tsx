import { startTransition, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, formatDateTime, JsonRecord } from '../api';
import { Badge, Button, EmptyState, Field, focusFirstInvalid, PageHeader, Panel, Status } from '../components/Ui';

function isoDate(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export default function Attendance() {
  const [searchParams, setSearchParams] = useSearchParams();
  const employeeId = searchParams.get('employee') || '';
  const from = searchParams.get('from') || isoDate(new Date(Date.now() - 7 * 86400000));
  const to = searchParams.get('to') || isoDate(new Date());
  const formRef = useRef<HTMLFormElement>(null);
  const [employees, setEmployees] = useState<JsonRecord[]>([]);
  const [records, setRecords] = useState<JsonRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState<'check-in' | 'check-out' | null>(null);

  const loadEmployees = useCallback(async () => {
    try {
      const page = await api<{ content: JsonRecord[] }>('/api/employees?size=100');
      setEmployees(page.content || []);
      const current = searchParams.get('employee');
      if (!current && page.content?.[0]?.id) {
        const next = new URLSearchParams(searchParams);
        next.set('employee', String(page.content[0].id));
        startTransition(() => setSearchParams(next, { replace: true }));
      }
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load employees. Refresh to try again.');
    }
  }, [searchParams, setSearchParams]);

  const loadRange = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const rows = await api<JsonRecord[]>(`/api/attendance/records/range?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`);
      setRecords(rows || []);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load attendance records. Adjust the range and try again.');
    } finally {
      setLoading(false);
    }
  }, [from, to]);

  useEffect(() => {
    void loadEmployees();
  }, []);

  useEffect(() => {
    void loadRange();
  }, [loadRange]);

  const employeesById = useMemo(() => new Map(employees.map((employee) => [Number(employee.id), employee])), [employees]);

  function setParam(key: 'employee' | 'from' | 'to', value: string) {
    const next = new URLSearchParams(searchParams);
    if (value) next.set(key, value);
    else next.delete(key);
    startTransition(() => setSearchParams(next, { replace: true }));
  }

  async function mark(kind: 'check-in' | 'check-out') {
    if (!employeeId) return;
    setBusy(kind);
    setError('');
    setNotice('');
    try {
      const query = kind === 'check-in'
        ? `employeeId=${encodeURIComponent(employeeId)}&source=WEB&location=${encodeURIComponent('HRMS Workspace')}`
        : `employeeId=${encodeURIComponent(employeeId)}`;
      await api(`/api/attendance/records/${kind}?${query}`, { method: 'POST' });
      setNotice(kind === 'check-in' ? 'Check-in recorded.' : 'Check-out recorded.');
      await loadRange();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : `Unable to record ${kind}. Try again.`);
    } finally {
      setBusy(null);
    }
  }

  function employeeName(id: unknown) {
    const employee = employeesById.get(Number(id));
    return employee ? `${employee.employeeCode} ${employee.firstName}` : `#${id}`;
  }

  return (
    <>
      <PageHeader eyebrow="Time tracking" title="Attendance" description="Record check-ins and review attendance windows." meta={`${records.length} records in range`} />

      <Status kind="loading" message={loading ? 'Loading attendance…' : undefined} />
      <Status kind="error" message={error} />
      <Status kind="success" message={notice} />

      <Panel>
        <Panel.Header title="Attendance window" description="The range and employee are stored in the URL for sharing." />
        <Panel.Body>
          <form ref={formRef} className="form-grid form-grid--align-end" onSubmit={(event) => { event.preventDefault(); focusFirstInvalid(formRef.current); }} noValidate>
            <Field label="Employee" name="employee">
              <select id="employee" name="employee" autoComplete="off" value={employeeId} onChange={(event) => setParam('employee', event.target.value)}>
                <option value="">Select employee</option>
                {employees.map((employee) => <option key={employee.id} value={employee.id}>{employee.employeeCode} - {employee.firstName} {employee.lastName}</option>)}
              </select>
            </Field>
            <Field label="From" name="from">
              <input id="from" name="from" type="date" autoComplete="off" value={from} onChange={(event) => setParam('from', event.target.value)} />
            </Field>
            <Field label="To" name="to">
              <input id="to" name="to" type="date" autoComplete="off" value={to} onChange={(event) => setParam('to', event.target.value)} />
            </Field>
            <div className="form-actions">
              <Button variant="primary" busy={busy === 'check-in'} disabled={!employeeId} onClick={() => void mark('check-in')}>{busy === 'check-in' ? 'Checking in…' : 'Check in'}</Button>
              <Button busy={busy === 'check-out'} disabled={!employeeId} onClick={() => void mark('check-out')}>{busy === 'check-out' ? 'Checking out…' : 'Check out'}</Button>
            </div>
          </form>
        </Panel.Body>
      </Panel>

      <Panel>
        <Panel.Header title="Attendance records" description={`${from} to ${to}`} actions={<span className="count-chip">{records.length} records</span>} />
        <Panel.Body className="panel__body--flush">
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Attendance records</caption>
              <thead>
                <tr>
                  <th scope="col">Employee</th>
                  <th scope="col">Date</th>
                  <th scope="col">Check in</th>
                  <th scope="col">Check out</th>
                  <th scope="col">Hours</th>
                  <th scope="col">Status</th>
                  <th scope="col">Source</th>
                </tr>
              </thead>
              <tbody>
                {records.map((row) => (
                  <tr key={row.id}>
                    <td><strong>{employeeName(row.employeeId)}</strong></td>
                    <td>{row.attendanceDate || '-'}</td>
                    <td>{formatDateTime(row.checkIn)}</td>
                    <td>{formatDateTime(row.checkOut)}</td>
                    <td className="numeric">{row.hours ?? '-'}</td>
                    <td><Badge>{row.status}</Badge></td>
                    <td>{row.source || '-'}</td>
                  </tr>
                ))}
                {!records.length ? <tr><td colSpan={7}><EmptyState title="No attendance records" description="Choose another range or record a check-in." /></td></tr> : null}
              </tbody>
            </table>
          </div>
        </Panel.Body>
      </Panel>
    </>
  );
}
