import { startTransition, useCallback, useEffect, useMemo, useState, ViewTransition } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, formatDateTime, formatMoney, JsonRecord } from '../api';
import { Avatar, Badge, EmptyState, Field, PageHeader, Panel, Stat, Status } from '../components/Ui';

type EssDashboard = {
  employee: JsonRecord;
  leaveBalances: JsonRecord[];
  recentAttendance: JsonRecord[];
  payslips: JsonRecord[];
};

export default function Ess() {
  const [searchParams, setSearchParams] = useSearchParams();
  const employeeId = searchParams.get('employee') || '';
  const [employees, setEmployees] = useState<JsonRecord[]>([]);
  const [leaveTypes, setLeaveTypes] = useState<JsonRecord[]>([]);
  const [detail, setDetail] = useState<EssDashboard | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadEmployees = useCallback(async () => {
    try {
      const [employeePage, typePage] = await Promise.all([
        api<{ content: JsonRecord[] }>('/api/employees?size=100'),
        api<{ content: JsonRecord[] }>('/api/leave/types?size=100')
      ]);
      setEmployees(employeePage.content || []);
      setLeaveTypes(typePage.content || []);
      if (!searchParams.get('employee') && employeePage.content?.[0]?.id) {
        const next = new URLSearchParams(searchParams);
        next.set('employee', String(employeePage.content[0].id));
        startTransition(() => setSearchParams(next, { replace: true }));
      }
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load employees. Refresh to try again.');
    }
  }, [searchParams, setSearchParams]);

  const loadDetail = useCallback(async () => {
    if (!employeeId) return;
    setLoading(true);
    setError('');
    try {
      const data = await api<EssDashboard>(`/api/ess/dashboard/${employeeId}`);
      setDetail(data || null);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load the self-service dashboard. Try another employee.');
      setDetail(null);
    } finally {
      setLoading(false);
    }
  }, [employeeId]);

  useEffect(() => {
    void loadEmployees();
  }, []);

  useEffect(() => {
    void loadDetail();
  }, [loadDetail]);

  const typesById = useMemo(() => new Map(leaveTypes.map((type) => [Number(type.id), type])), [leaveTypes]);
  const employee = detail?.employee || {};
  const balances = detail?.leaveBalances || [];
  const attendance = detail?.recentAttendance || [];
  const payslips = detail?.payslips || [];

  function availableBalance(row: JsonRecord): number {
    return Number(row.opening || 0) + Number(row.accrued || 0) - Number(row.used || 0) - Number(row.pending || 0);
  }

  return (
    <>
      <PageHeader
        eyebrow="Employee self service"
        title="My workspace"
        description="A personal view of leave, attendance, and payslips."
        meta="Select an employee to preview the experience"
        actions={
          <div className="header-select">
            <Field label="Employee" name="essEmployee">
              <select id="essEmployee" name="essEmployee" autoComplete="off" value={employeeId} onChange={(event) => {
                const next = new URLSearchParams(searchParams);
                next.set('employee', event.target.value);
                startTransition(() => setSearchParams(next, { replace: true }));
              }}>
                <option value="">Select employee</option>
                {employees.map((row) => <option key={row.id} value={row.id}>{row.employeeCode} - {row.firstName} {row.lastName}</option>)}
              </select>
            </Field>
          </div>
        }
      />

      <Status kind="loading" message={loading ? 'Loading self-service details…' : undefined} />
      <Status kind="error" message={error} />

      {detail ? (
        <ViewTransition key={employeeId} enter="content-enter" exit="content-exit" default="none">
          <>
            <section className="profile-card">
              <Avatar value={`${employee.firstName || ''} ${employee.lastName || ''}`} size="large" />
              <div>
                <p className="profile-card__eyebrow">{employee.employeeCode}</p>
                <h2>{[employee.firstName, employee.lastName].filter(Boolean).join(' ')}</h2>
                <p>{employee.email || 'No email'} · {employee.employmentType || 'Employment type not set'}</p>
              </div>
              <Badge>{employee.status}</Badge>
            </section>

            <div className="stat-grid stat-grid--compact">
              <Stat label="Leave balance rows" value={balances.length} detail="Types tracked" tone="sage" />
              <Stat label="Recent attendance" value={attendance.length} detail="Marked entries" tone="blue" />
              <Stat label="Payslips" value={payslips.length} detail="Available statements" tone="amber" />
            </div>

            <div className="content-grid content-grid--two">
              <Panel>
                <Panel.Header title="Leave balances" description="Available days by leave type" />
                <Panel.Body className="panel__body--flush">
                  <div className="table-wrap">
                    <table>
                      <caption className="sr-only">Leave balances</caption>
                      <thead><tr><th scope="col">Type</th><th scope="col">Opening</th><th scope="col">Accrued</th><th scope="col">Used</th><th scope="col">Available</th></tr></thead>
                      <tbody>
                        {balances.map((row) => {
                          const type = typesById.get(Number(row.leaveTypeId));
                          return (
                            <tr key={row.id}>
                              <td><strong>{type?.name || type?.code || `Type ${row.leaveTypeId}`}</strong></td>
                              <td className="numeric">{String(row.opening ?? 0)}</td>
                              <td className="numeric">{String(row.accrued ?? 0)}</td>
                              <td className="numeric">{String(row.used ?? 0)}</td>
                              <td className="numeric"><strong>{availableBalance(row)}</strong></td>
                            </tr>
                          );
                        })}
                        {!balances.length ? <tr><td colSpan={5}><EmptyState title="No balances" description="Leave balances appear once configured." /></td></tr> : null}
                      </tbody>
                    </table>
                  </div>
                </Panel.Body>
              </Panel>

              <Panel>
                <Panel.Header title="Payslips" description="Compensation statements" />
                <Panel.Body className="panel__body--flush">
                  <div className="table-wrap">
                    <table>
                      <caption className="sr-only">Payslips</caption>
                      <thead><tr><th scope="col">Month</th><th scope="col">Gross</th><th scope="col">Net</th><th scope="col">Status</th></tr></thead>
                      <tbody>
                        {payslips.map((row) => (
                          <tr key={row.id}>
                            <td><strong>{String(row.month || '-')}/{String(row.year || '-')}</strong></td>
                            <td className="numeric">{formatMoney(row.gross)}</td>
                            <td className="numeric">{formatMoney(row.net)}</td>
                            <td><Badge>{row.status}</Badge></td>
                          </tr>
                        ))}
                        {!payslips.length ? <tr><td colSpan={4}><EmptyState title="No payslips" description="Payslips appear after processing." /></td></tr> : null}
                      </tbody>
                    </table>
                  </div>
                </Panel.Body>
              </Panel>
            </div>

            <Panel>
              <Panel.Header title="Recent attendance" description="The latest tracked entries" />
              <Panel.Body className="panel__body--flush">
                <div className="table-wrap">
                  <table>
                    <caption className="sr-only">Recent attendance</caption>
                    <thead><tr><th scope="col">Date</th><th scope="col">Check in</th><th scope="col">Check out</th><th scope="col">Hours</th><th scope="col">Status</th></tr></thead>
                    <tbody>
                      {attendance.map((row) => (
                        <tr key={row.id}>
                          <td>{row.attendanceDate || '-'}</td>
                          <td>{formatDateTime(row.checkIn)}</td>
                          <td>{formatDateTime(row.checkOut)}</td>
                          <td className="numeric">{row.hours ?? 0}</td>
                          <td><Badge>{row.status}</Badge></td>
                        </tr>
                      ))}
                      {!attendance.length ? <tr><td colSpan={5}><EmptyState title="No attendance records" description="Check in to start tracking attendance." /></td></tr> : null}
                    </tbody>
                  </table>
                </div>
              </Panel.Body>
            </Panel>
          </>
        </ViewTransition>
      ) : !loading && !error ? (
        <Panel><Panel.Body><EmptyState title="No employee selected" description="Choose an employee to view their self-service dashboard." /></Panel.Body></Panel>
      ) : null}
    </>
  );
}
