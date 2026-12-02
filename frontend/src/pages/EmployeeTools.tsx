import { startTransition, useCallback, useEffect, useMemo, useState, ViewTransition } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, formatDate, formatDateTime, formatMoney, JsonRecord } from '../api';
import { Badge, Button, EmptyState, Field, PageHeader, Panel, Stat, Status } from '../components/Ui';

type ToolId = 'overview' | 'onboarding' | 'leave' | 'joining-leave' | 'gratuity'
  | 'tax-policy' | 'leave-policy' | 'work-policy' | 'time-tracker' | 'salary-calculator';

type Tool = { id: ToolId; label: string; title: string; description: string };

type OnboardingStep = { id: string; title: string; owner: string; due: string; detail: string };
type OnboardingData = { steps: OnboardingStep[]; totalSteps: number };
type PolicySection = { title: string; headline: string; points: string[] };
type TaxRegime = { code: string; name: string; slabs: { range: string; rate: string }[] };
type PolicyData = {
  title?: string;
  summary?: string;
  sections?: PolicySection[];
  regimes?: TaxRegime[];
  notes?: string[];
  financialYear?: string;
};
type EssDashboard = {
  employee: JsonRecord;
  leaveBalances: JsonRecord[];
  recentAttendance: JsonRecord[];
  payslips: JsonRecord[];
};

const TOOLS: Tool[] = [
  { id: 'overview', label: 'Overview', title: 'Toolkit overview', description: 'Every employee tool in one workspace.' },
  { id: 'onboarding', label: 'Onboarding', title: 'Onboarding checklist', description: 'Track joining tasks from offer to first-week review.' },
  { id: 'leave', label: 'Leave', title: 'Leave desk', description: 'Review balances and submit a leave request.' },
  { id: 'joining-leave', label: 'Joining leave', title: 'Joining leave calculator', description: 'Calculate pro-rata leave accrual from the date of joining.' },
  { id: 'gratuity', label: 'Gratuity', title: 'Gratuity calculator', description: 'Estimate gratuity from last drawn salary and completed service.' },
  { id: 'tax-policy', label: 'Payroll tax policy', title: 'Payroll tax policy', description: 'Review tax slabs and regime notes for salary planning.' },
  { id: 'leave-policy', label: 'Leave policy', title: 'Leave policy', description: 'Entitlement, accrual, approval, and carry-forward rules.' },
  { id: 'work-policy', label: 'Work policy', title: 'Work policy', description: 'Hours, attendance, flexibility, and overtime expectations.' },
  { id: 'time-tracker', label: 'Time tracker', title: 'Time tracker', description: 'Record check-ins and check-outs with a live timer.' },
  { id: 'salary-calculator', label: 'Salary calculator', title: 'Salary calculator', description: 'Estimate monthly take-home pay from annual CTC.' }
];

const PROGRESS_KEY = 'hrms-employee-tool-progress';

function isoDate(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function number(value: unknown): number {
  const parsed = Number(value || 0);
  return Number.isFinite(parsed) ? parsed : 0;
}

function displayNumber(value: unknown): string {
  const parsed = Number(value || 0);
  return Number.isFinite(parsed) ? String(parsed) : '-';
}

function availableBalance(row: JsonRecord): number {
  return number(row.opening) + number(row.accrued) - number(row.used) - number(row.pending);
}

function employeeLabel(employee: JsonRecord | undefined, id?: unknown): string {
  if (!employee) return `#${id}`;
  return `${employee.employeeCode || ''} ${employee.firstName || ''} ${employee.lastName || ''}`.trim();
}

function duration(milliseconds: number): string {
  const totalSeconds = Math.max(0, Math.floor(milliseconds / 1000));
  const hours = String(Math.floor(totalSeconds / 3600)).padStart(2, '0');
  const minutes = String(Math.floor((totalSeconds % 3600) / 60)).padStart(2, '0');
  const seconds = String(totalSeconds % 60).padStart(2, '0');
  return `${hours}:${minutes}:${seconds}`;
}

function loadProgress(): Record<string, string[]> {
  try {
    const raw = localStorage.getItem(PROGRESS_KEY);
    const parsed = raw ? JSON.parse(raw) : {};
    return parsed && typeof parsed === 'object' ? parsed : {};
  } catch {
    return {};
  }
}

export default function EmployeeTools() {
  const [searchParams, setSearchParams] = useSearchParams();
  const requestedTool = searchParams.get('tool') || 'overview';
  const activeTool: ToolId = TOOLS.some((tool) => tool.id === requestedTool)
    ? requestedTool as ToolId
    : 'overview';
  const activeMeta = TOOLS.find((tool) => tool.id === activeTool) || TOOLS[0];
  const urlEmployeeId = searchParams.get('employee') || '';

  const [employeeId, setEmployeeId] = useState(urlEmployeeId);
  const [employees, setEmployees] = useState<JsonRecord[]>([]);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState('');
  const [onboarding, setOnboarding] = useState<OnboardingData | null>(null);
  const [progress, setProgress] = useState<Record<string, string[]>>(loadProgress);
  const [leaveTypes, setLeaveTypes] = useState<JsonRecord[]>([]);
  const [leaveDashboard, setLeaveDashboard] = useState<EssDashboard | null>(null);
  const [leaveForm, setLeaveForm] = useState({
    leaveTypeId: '',
    fromDate: isoDate(new Date()),
    toDate: isoDate(new Date()),
    reason: ''
  });
  const [joiningForm, setJoiningForm] = useState({
    joiningDate: isoDate(new Date(Date.now() - 180 * 86400000)),
    asOfDate: isoDate(new Date()),
    annualQuota: '18'
  });
  const [joiningResult, setJoiningResult] = useState<JsonRecord | null>(null);
  const [gratuityForm, setGratuityForm] = useState({
    lastSalary: '50000',
    joiningDate: '2018-01-01',
    exitDate: isoDate(new Date())
  });
  const [gratuityResult, setGratuityResult] = useState<JsonRecord | null>(null);
  const [policies, setPolicies] = useState<Record<string, PolicyData>>({});
  const [salaryForm, setSalaryForm] = useState({ annualCtc: '1200000', regime: 'NEW', pfEnabled: true });
  const [salaryResult, setSalaryResult] = useState<JsonRecord | null>(null);
  const [todayRecords, setTodayRecords] = useState<JsonRecord[]>([]);
  const [now, setNow] = useState(Date.now());

  const employeesById = useMemo(
    () => new Map(employees.map((employee) => [Number(employee.id), employee])),
    [employees]
  );

  function setParam(key: string, value: string) {
    const next = new URLSearchParams(searchParams);
    if (value) next.set(key, value);
    else next.delete(key);
    startTransition(() => setSearchParams(next, { replace: true }));
  }

  function selectTool(tool: ToolId) {
    setNotice('');
    setParam('tool', tool);
  }

  function selectEmployee(id: string) {
    setEmployeeId(id);
    setParam('employee', id);
  }

  useEffect(() => {
    setEmployeeId(urlEmployeeId);
  }, [urlEmployeeId]);

  useEffect(() => {
    localStorage.setItem(PROGRESS_KEY, JSON.stringify(progress));
  }, [progress]);

  useEffect(() => {
    let active = true;
    api<{ content: JsonRecord[] }>('/api/employees?size=100')
      .then((page) => {
        if (!active) return;
        const rows = page.content || [];
        setEmployees(rows);
        if (!urlEmployeeId && rows[0]?.id) {
          setEmployeeId(String(rows[0].id));
          const next = new URLSearchParams(searchParams);
          next.set('employee', String(rows[0].id));
          startTransition(() => setSearchParams(next, { replace: true }));
        }
      })
      .catch((cause) => setError(cause instanceof Error ? cause.message : 'Unable to load employees.'));
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (activeTool !== 'onboarding') return;
    let active = true;
    api<OnboardingData>('/api/employee-tools/onboarding')
      .then((data) => { if (active) setOnboarding(data); })
      .catch((cause) => setError(cause instanceof Error ? cause.message : 'Unable to load onboarding checklist.'));
    return () => { active = false; };
  }, [activeTool]);

  useEffect(() => {
    if (!['tax-policy', 'leave-policy', 'work-policy'].includes(activeTool)) return;
    let active = true;
    Promise.all([
      api<PolicyData>('/api/employee-tools/policies/leave'),
      api<PolicyData>('/api/employee-tools/policies/work'),
      api<PolicyData>('/api/employee-tools/policies/tax')
    ])
      .then(([leave, work, tax]) => {
        if (active) setPolicies({ leave, work, tax });
      })
      .catch((cause) => setError(cause instanceof Error ? cause.message : 'Unable to load policies.'));
    return () => { active = false; };
  }, [activeTool]);

  const loadLeave = useCallback(async () => {
    if (!employeeId) return;
    setError('');
    try {
      const [types, dashboard] = await Promise.all([
        api<{ content: JsonRecord[] }>('/api/leave/types?size=100'),
        api<EssDashboard>(`/api/ess/dashboard/${employeeId}`)
      ]);
      setLeaveTypes(types.content || []);
      setLeaveDashboard(dashboard);
      setLeaveForm((current) => current.leaveTypeId
        ? current
        : { ...current, leaveTypeId: String(types.content?.[0]?.id || '') });
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load leave details.');
    }
  }, [employeeId]);

  useEffect(() => {
    if (activeTool !== 'leave') return;
    void loadLeave();
  }, [activeTool, loadLeave]);

  const loadToday = useCallback(async () => {
    if (!employeeId) return;
    setError('');
    try {
      const today = isoDate(new Date());
      const rows = await api<JsonRecord[]>(`/api/attendance/records/range?from=${today}&to=${today}`);
      setTodayRecords((rows || []).filter((row) => Number(row.employeeId) === Number(employeeId)));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load today’s attendance.');
    }
  }, [employeeId]);

  useEffect(() => {
    if (activeTool !== 'time-tracker') return;
    void loadToday();
  }, [activeTool, loadToday]);

  useEffect(() => {
    if (activeTool !== 'time-tracker') return;
    const timer = window.setInterval(() => setNow(Date.now()), 1000);
    return () => window.clearInterval(timer);
  }, [activeTool]);

  const completedSteps = progress[employeeId] || [];
  const openEntry = todayRecords.find((row) => row.checkIn && !row.checkOut);
  const elapsed = openEntry && openEntry.checkIn
    ? now - new Date(String(openEntry.checkIn)).getTime()
    : 0;

  function toggleStep(id: string) {
    setProgress((current) => {
      const selected = current[employeeId] || [];
      const next = selected.includes(id) ? selected.filter((item) => item !== id) : [...selected, id];
      return { ...current, [employeeId]: next };
    });
  }

  async function calculate(kind: 'joining-leave' | 'gratuity' | 'salary', body: JsonRecord) {
    setBusy(kind);
    setError('');
    setNotice('');
    try {
      const result = await api<JsonRecord>(`/api/employee-tools/calculators/${kind}`, {
        method: 'POST',
        body: JSON.stringify(body)
      });
      if (kind === 'joining-leave') setJoiningResult(result);
      if (kind === 'gratuity') setGratuityResult(result);
      if (kind === 'salary') setSalaryResult(result);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to calculate the result.');
    } finally {
      setBusy('');
    }
  }

  async function applyLeave() {
    if (!employeeId || !leaveForm.leaveTypeId) {
      setError('Choose an employee and leave type before applying.');
      return;
    }
    setBusy('apply-leave');
    setError('');
    setNotice('');
    try {
      await api('/api/leave/requests/apply', {
        method: 'POST',
        body: JSON.stringify({
          employeeId: Number(employeeId),
          leaveTypeId: Number(leaveForm.leaveTypeId),
          fromDate: leaveForm.fromDate,
          toDate: leaveForm.toDate,
          reason: leaveForm.reason.trim() || 'Employee tool request'
        })
      });
      setNotice('Leave request submitted for approval.');
      await loadLeave();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to submit the leave request.');
    } finally {
      setBusy('');
    }
  }

  async function markTime(kind: 'check-in' | 'check-out') {
    if (!employeeId) {
      setError('Choose an employee before recording time.');
      return;
    }
    setBusy(kind);
    setError('');
    setNotice('');
    try {
      const query = kind === 'check-in'
        ? `employeeId=${encodeURIComponent(employeeId)}&source=EMPLOYEE_TOOL&location=HRMS Employee Tool`
        : `employeeId=${encodeURIComponent(employeeId)}`;
      await api(`/api/attendance/records/${kind}?${query}`, { method: 'POST' });
      setNotice(kind === 'check-in' ? 'Check-in recorded.' : 'Check-out recorded.');
      await loadToday();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : `Unable to record ${kind}.`);
    } finally {
      setBusy('');
    }
  }

  function employeeControl() {
    return (
      <div className="header-select">
        <Field label="Employee" name="toolEmployee">
          <select id="toolEmployee" name="toolEmployee" autoComplete="off" value={employeeId} onChange={(event) => selectEmployee(event.target.value)}>
            <option value="">Select employee</option>
            {employees.map((employee) => (
              <option key={employee.id} value={employee.id}>{employeeLabel(employee)}</option>
            ))}
          </select>
        </Field>
      </div>
    );
  }

  function renderOverview() {
    return (
      <>
        <div className="stat-grid stat-grid--compact">
          <Stat label="Employee tools" value={TOOLS.length - 1} detail="Ready to use" tone="sage" />
          <Stat label="Employees" value={employees.length} detail="Available in workspace" tone="blue" />
          <Stat label="Policies" value={3} detail="Leave, work, and tax" tone="amber" />
        </div>
        <Panel>
          <Panel.Header title="Choose a tool" description="Each tool opens a focused workspace with live HRMS data where applicable." />
          <Panel.Body>
            <div className="tool-card-grid">
              {TOOLS.filter((tool) => tool.id !== 'overview').map((tool) => (
                <button key={tool.id} className="tool-card" type="button" onClick={() => selectTool(tool.id)}>
                  <span className="tool-card__label">{tool.label}</span>
                  <strong>{tool.title}</strong>
                  <span className="tool-card__description">{tool.description}</span>
                  <span className="tool-card__action">Open tool →</span>
                </button>
              ))}
            </div>
          </Panel.Body>
        </Panel>
      </>
    );
  }

  function renderOnboarding() {
    const steps = onboarding?.steps || [];
    const percent = steps.length ? Math.round((completedSteps.length / steps.length) * 100) : 0;
    return (
      <Panel>
        <Panel.Header
          title="Joining checklist"
          description="Progress is saved in this browser for the selected employee."
          actions={<span className="count-chip">{percent}% complete</span>}
        />
        <Panel.Body>
          {steps.length ? (
            <div className="checklist">
              {steps.map((step) => (
                <label key={step.id} className={`checklist-item${completedSteps.includes(step.id) ? ' is-complete' : ''}`}>
                  <input type="checkbox" checked={completedSteps.includes(step.id)} onChange={() => toggleStep(step.id)} />
                  <span className="checklist-item__copy">
                    <strong>{step.title}</strong>
                    <span>{step.detail}</span>
                  </span>
                  <span className="checklist-item__meta"><Badge>{step.owner}</Badge><small>{step.due}</small></span>
                </label>
              ))}
            </div>
          ) : <EmptyState title="No checklist steps" description="Onboarding steps will appear when the policy service is available." />}
        </Panel.Body>
      </Panel>
    );
  }

  function renderLeave() {
    const typesById = new Map(leaveTypes.map((type) => [Number(type.id), type]));
    const balances = leaveDashboard?.leaveBalances || [];
    return (
      <>
        <div className="content-grid content-grid--two">
          <Panel>
            <Panel.Header title="Leave balances" description="Available days by leave type" />
            <Panel.Body className="panel__body--flush">
              <div className="table-wrap">
                <table>
                  <caption className="sr-only">Leave balances</caption>
                  <thead><tr><th scope="col">Type</th><th scope="col">Accrued</th><th scope="col">Used</th><th scope="col">Pending</th><th scope="col">Available</th></tr></thead>
                  <tbody>
                    {balances.map((row) => (
                      <tr key={row.id}>
                        <td><strong>{typesById.get(Number(row.leaveTypeId))?.name || `Type ${row.leaveTypeId}`}</strong></td>
                        <td className="numeric">{displayNumber(row.accrued)}</td>
                        <td className="numeric">{displayNumber(row.used)}</td>
                        <td className="numeric">{displayNumber(row.pending)}</td>
                        <td className="numeric"><strong>{displayNumber(availableBalance(row))}</strong></td>
                      </tr>
                    ))}
                    {!balances.length ? <tr><td colSpan={5}><EmptyState title="No balances" description="Leave balances appear once configured." /></td></tr> : null}
                  </tbody>
                </table>
              </div>
            </Panel.Body>
          </Panel>

          <Panel>
            <Panel.Header title="Quick leave request" description="Submits into the standard approval workflow." />
            <Panel.Body>
              <div className="form-stack">
                <Field label="Leave type" name="toolLeaveType">
                  <select id="toolLeaveType" name="toolLeaveType" autoComplete="off" value={leaveForm.leaveTypeId} onChange={(event) => setLeaveForm((current) => ({ ...current, leaveTypeId: event.target.value }))}>
                    <option value="">Select leave type</option>
                    {leaveTypes.map((type) => <option key={type.id} value={type.id}>{type.name}</option>)}
                  </select>
                </Field>
                <div className="form-grid form-grid--two">
                  <Field label="From" name="toolLeaveFrom">
                    <input id="toolLeaveFrom" name="toolLeaveFrom" type="date" autoComplete="off" value={leaveForm.fromDate} onChange={(event) => setLeaveForm((current) => ({ ...current, fromDate: event.target.value }))} />
                  </Field>
                  <Field label="To" name="toolLeaveTo">
                    <input id="toolLeaveTo" name="toolLeaveTo" type="date" autoComplete="off" value={leaveForm.toDate} onChange={(event) => setLeaveForm((current) => ({ ...current, toDate: event.target.value }))} />
                  </Field>
                </div>
                <Field label="Reason" name="toolLeaveReason" hint="Optional context for the approver.">
                  <textarea id="toolLeaveReason" name="toolLeaveReason" rows={3} autoComplete="off" value={leaveForm.reason} onChange={(event) => setLeaveForm((current) => ({ ...current, reason: event.target.value }))} />
                </Field>
                <div className="form-actions">
                  <Button variant="primary" busy={busy === 'apply-leave'} disabled={!employeeId} onClick={() => void applyLeave()}>Submit request</Button>
                </div>
              </div>
            </Panel.Body>
          </Panel>
        </div>
      </>
    );
  }

  function renderJoiningLeave() {
    return (
      <div className="content-grid content-grid--two">
        <Panel>
          <Panel.Header title="Joining details" description="Partial months do not count toward accrual." />
          <Panel.Body>
            <div className="form-stack">
              <Field label="Date of joining" name="joiningDate">
                <input id="joiningDate" name="joiningDate" type="date" autoComplete="off" value={joiningForm.joiningDate} onChange={(event) => setJoiningForm((current) => ({ ...current, joiningDate: event.target.value }))} />
              </Field>
              <Field label="As-of date" name="joiningAsOf">
                <input id="joiningAsOf" name="joiningAsOf" type="date" autoComplete="off" value={joiningForm.asOfDate} onChange={(event) => setJoiningForm((current) => ({ ...current, asOfDate: event.target.value }))} />
              </Field>
              <Field label="Annual leave quota" name="joiningQuota">
                <input id="joiningQuota" name="joiningQuota" type="number" min="0" step="0.5" autoComplete="off" value={joiningForm.annualQuota} onChange={(event) => setJoiningForm((current) => ({ ...current, annualQuota: event.target.value }))} />
              </Field>
              <div className="form-actions">
                <Button variant="primary" busy={busy === 'joining-leave'} onClick={() => void calculate('joining-leave', {
                  joiningDate: joiningForm.joiningDate,
                  asOfDate: joiningForm.asOfDate,
                  annualQuota: number(joiningForm.annualQuota)
                })}>Calculate accrual</Button>
              </div>
            </div>
          </Panel.Body>
        </Panel>
        <Panel>
          <Panel.Header title="Accrual result" description="Illustrative leave entitlement based on completed months." />
          <Panel.Body>
            {joiningResult ? (
              <div className="calculator-result">
                <Stat label="Accrued leave" value={displayNumber(joiningResult.accruedLeave)} detail="days" tone="sage" />
                <Stat label="Completed months" value={displayNumber(joiningResult.completedMonths)} detail="from joining" tone="blue" />
                <Stat label="Monthly accrual" value={displayNumber(joiningResult.monthlyAccrual)} detail="days" tone="amber" />
                <p className="calculator-result__note">{String(joiningResult.message || '')}</p>
              </div>
            ) : <EmptyState title="No result yet" description="Add joining details and calculate accrued leave." />}
          </Panel.Body>
        </Panel>
      </div>
    );
  }

  function renderGratuity() {
    return (
      <div className="content-grid content-grid--two">
        <Panel>
          <Panel.Header title="Service details" description="Uses last drawn salary and completed years of service." />
          <Panel.Body>
            <div className="form-stack">
              <Field label="Last drawn monthly salary" name="gratuitySalary">
                <input id="gratuitySalary" name="gratuitySalary" type="number" min="0" step="1000" autoComplete="off" value={gratuityForm.lastSalary} onChange={(event) => setGratuityForm((current) => ({ ...current, lastSalary: event.target.value }))} />
              </Field>
              <div className="form-grid form-grid--two">
                <Field label="Joining date" name="gratuityJoining">
                  <input id="gratuityJoining" name="gratuityJoining" type="date" autoComplete="off" value={gratuityForm.joiningDate} onChange={(event) => setGratuityForm((current) => ({ ...current, joiningDate: event.target.value }))} />
                </Field>
                <Field label="Exit date" name="gratuityExit">
                  <input id="gratuityExit" name="gratuityExit" type="date" autoComplete="off" value={gratuityForm.exitDate} onChange={(event) => setGratuityForm((current) => ({ ...current, exitDate: event.target.value }))} />
                </Field>
              </div>
              <div className="form-actions">
                <Button variant="primary" busy={busy === 'gratuity'} onClick={() => void calculate('gratuity', {
                  lastSalary: number(gratuityForm.lastSalary),
                  joiningDate: gratuityForm.joiningDate,
                  exitDate: gratuityForm.exitDate
                })}>Estimate gratuity</Button>
              </div>
            </div>
          </Panel.Body>
        </Panel>
        <Panel>
          <Panel.Header title="Gratuity estimate" description="Formula: salary / 26 x 15 x completed years." />
          <Panel.Body>
            {gratuityResult ? (
              <div className="calculator-result">
                <Stat label="Estimated gratuity" value={formatMoney(gratuityResult.amount)} detail={gratuityResult.eligible ? 'Eligible' : 'Not eligible'} tone="sage" />
                <Stat label="Completed years" value={displayNumber(gratuityResult.completedYears)} detail="service" tone="blue" />
                <p className="calculator-result__note">{String(gratuityResult.message || '')}</p>
              </div>
            ) : <EmptyState title="No estimate yet" description="Add service details to estimate gratuity." />}
          </Panel.Body>
        </Panel>
      </div>
    );
  }

  function renderPolicy(tool: 'tax-policy' | 'leave-policy' | 'work-policy') {
    const data = policies[tool === 'tax-policy' ? 'tax' : tool === 'leave-policy' ? 'leave' : 'work'];
    if (!data) return <Panel><Panel.Body><EmptyState title="Loading policy" description="Policy content is loading from the HRMS service." /></Panel.Body></Panel>;

    if (tool === 'tax-policy') {
      return (
        <>
          <Panel>
            <Panel.Header title={data.title || 'Payroll tax policy'} description={data.summary || ''} actions={<Badge>{data.financialYear || 'FY'}</Badge>} />
            <Panel.Body>
              <div className="policy-grid">
                {(data.regimes || []).map((regime) => (
                  <section className="policy-section" key={regime.code}>
                    <h3>{regime.name}</h3>
                    <div className="table-wrap">
                      <table>
                        <caption className="sr-only">{regime.name} slabs</caption>
                        <thead><tr><th scope="col">Income range</th><th scope="col">Rate</th></tr></thead>
                        <tbody>
                          {regime.slabs.map((slab) => <tr key={slab.range}><td>{slab.range}</td><td><strong>{slab.rate}</strong></td></tr>)}
                        </tbody>
                      </table>
                    </div>
                  </section>
                ))}
              </div>
            </Panel.Body>
          </Panel>
          <Panel>
            <Panel.Header title="Assumptions" description="Used by the salary calculator." />
            <Panel.Body>
              <ul className="policy-list">{(data.notes || []).map((note) => <li key={note}>{note}</li>)}</ul>
              <div className="form-actions">
                <Button variant="primary" onClick={() => selectTool('salary-calculator')}>Open salary calculator</Button>
              </div>
            </Panel.Body>
          </Panel>
        </>
      );
    }

    return (
      <div className="content-grid content-grid--two">
        {(data.sections || []).map((section) => (
          <Panel key={section.title}>
            <Panel.Header title={section.title} description={section.headline} />
            <Panel.Body>
              <ul className="policy-list">{section.points.map((point) => <li key={point}>{point}</li>)}</ul>
            </Panel.Body>
          </Panel>
        ))}
      </div>
    );
  }

  function renderTimeTracker() {
    return (
      <>
        <Panel>
          <Panel.Header title="Live time" description="Clock in and out against the selected employee." actions={<Badge>{openEntry ? 'Running' : 'Idle'}</Badge>} />
          <Panel.Body>
            <div className="tracker-clock">
              <div>
                <p className="tracker-clock__label">Elapsed today</p>
                <strong className="tracker-clock__value">{duration(elapsed)}</strong>
                <p className="tracker-clock__detail">{openEntry ? `Check-in ${formatDateTime(openEntry.checkIn)}` : 'No active check-in'}</p>
              </div>
              <div className="form-actions">
                <Button variant="primary" busy={busy === 'check-in'} disabled={Boolean(openEntry)} onClick={() => void markTime('check-in')}>Check in</Button>
                <Button busy={busy === 'check-out'} disabled={!openEntry} onClick={() => void markTime('check-out')}>Check out</Button>
              </div>
            </div>
          </Panel.Body>
        </Panel>
        <Panel>
          <Panel.Header title="Today’s records" description={formatDate(new Date())} actions={<span className="count-chip">{todayRecords.length} records</span>} />
          <Panel.Body className="panel__body--flush">
            <div className="table-wrap">
              <table>
                <caption className="sr-only">Today’s attendance records</caption>
                <thead><tr><th scope="col">Check in</th><th scope="col">Check out</th><th scope="col">Hours</th><th scope="col">Status</th></tr></thead>
                <tbody>
                  {todayRecords.map((row) => (
                    <tr key={row.id}>
                      <td>{formatDateTime(row.checkIn)}</td>
                      <td>{formatDateTime(row.checkOut)}</td>
                      <td className="numeric">{displayNumber(row.hours || '-')}</td>
                      <td><Badge>{row.status}</Badge></td>
                    </tr>
                  ))}
                  {!todayRecords.length ? <tr><td colSpan={4}><EmptyState title="No records yet" description="Check in to start tracking time." /></td></tr> : null}
                </tbody>
              </table>
            </div>
          </Panel.Body>
        </Panel>
      </>
    );
  }

  function renderSalaryCalculator() {
    return (
      <div className="content-grid content-grid--two">
        <Panel>
          <Panel.Header title="Salary inputs" description="Illustrative take-home estimate." />
          <Panel.Body>
            <div className="form-stack">
              <Field label="Annual CTC" name="salaryCtc">
                <input id="salaryCtc" name="salaryCtc" type="number" min="0" step="10000" autoComplete="off" value={salaryForm.annualCtc} onChange={(event) => setSalaryForm((current) => ({ ...current, annualCtc: event.target.value }))} />
              </Field>
              <Field label="Tax regime" name="salaryRegime">
                <select id="salaryRegime" name="salaryRegime" autoComplete="off" value={salaryForm.regime} onChange={(event) => setSalaryForm((current) => ({ ...current, regime: event.target.value }))}>
                  <option value="NEW">New regime</option>
                  <option value="OLD">Old regime</option>
                </select>
              </Field>
              <label className="check-label">
                <input type="checkbox" checked={salaryForm.pfEnabled} onChange={(event) => setSalaryForm((current) => ({ ...current, pfEnabled: event.target.checked }))} />
                <span>Include provident fund at 12% of gross</span>
              </label>
              <div className="form-actions">
                <Button variant="primary" busy={busy === 'salary'} onClick={() => void calculate('salary', {
                  annualCtc: number(salaryForm.annualCtc),
                  regime: salaryForm.regime,
                  pfEnabled: salaryForm.pfEnabled
                })}>Calculate take-home</Button>
                <Button onClick={() => selectTool('tax-policy')}>View tax policy</Button>
              </div>
            </div>
          </Panel.Body>
        </Panel>
        <Panel>
          <Panel.Header title="Monthly breakdown" description="Net pay after PF, tax, and professional tax." />
          <Panel.Body>
            {salaryResult ? (
              <div className="calculator-result">
                <Stat label="Take-home" value={formatMoney(salaryResult.monthlyNet)} detail="per month" tone="sage" />
                <Stat label="Gross" value={formatMoney(salaryResult.monthlyGross)} detail="per month" tone="blue" />
                <Stat label="Income tax" value={formatMoney(salaryResult.monthlyTax)} detail="per month" tone="amber" />
                <Stat label="Provident fund" value={formatMoney(salaryResult.monthlyPf)} detail="per month" tone="sage" />
                <p className="calculator-result__note">{String(salaryResult.note || '')}</p>
              </div>
            ) : <EmptyState title="No estimate yet" description="Add salary details to calculate take-home pay." />}
          </Panel.Body>
        </Panel>
      </div>
    );
  }

  function renderTool() {
    switch (activeTool) {
      case 'onboarding': return renderOnboarding();
      case 'leave': return renderLeave();
      case 'joining-leave': return renderJoiningLeave();
      case 'gratuity': return renderGratuity();
      case 'tax-policy': return renderPolicy('tax-policy');
      case 'leave-policy': return renderPolicy('leave-policy');
      case 'work-policy': return renderPolicy('work-policy');
      case 'time-tracker': return renderTimeTracker();
      case 'salary-calculator': return renderSalaryCalculator();
      default: return renderOverview();
    }
  }

  return (
    <>
      <PageHeader
        eyebrow="Employee toolkit"
        title="Employee tools"
        description="Onboarding, leave, policies, time tracking, and compensation calculators in one place."
        meta={activeMeta.title}
        actions={['onboarding', 'leave', 'time-tracker'].includes(activeTool) ? employeeControl() : null}
      />

      <Status kind="error" message={error} />
      <Status kind="success" message={notice} />

      <div className="tool-layout">
        <nav className="tool-rail" aria-label="Employee tools">
          {TOOLS.map((tool) => (
            <button
              key={tool.id}
              type="button"
              className={`tool-option${tool.id === activeTool ? ' is-active' : ''}`}
              aria-current={tool.id === activeTool ? 'page' : undefined}
              onClick={() => selectTool(tool.id)}
            >
              {tool.label}
            </button>
          ))}
        </nav>
        <ViewTransition key={activeTool} enter="content-enter" default="none">
          <div className="tool-content">
            <div className="tool-content__head">
              <div>
                <h2>{activeMeta.title}</h2>
                <p>{activeMeta.description}</p>
              </div>
            </div>
            {renderTool()}
          </div>
        </ViewTransition>
      </div>
    </>
  );
}
