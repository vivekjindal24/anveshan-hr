import { startTransition, useCallback, useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, formatDate, JsonRecord } from '../api';
import { Badge, Button, EmptyState, PageHeader, Panel, Stat, Status } from '../components/Ui';

type CasePage = { content: JsonRecord[]; totalElements: number };

function statusLabel(status: unknown): string {
  const value = String(status || '');
  return value
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
}

function employeeLabel(employees: Map<string, JsonRecord>, employeeId: unknown): string {
  const employee = employees.get(String(employeeId || ''));
  const name = `${String(employee?.firstName || '')} ${String(employee?.lastName || '')}`.trim();
  return name || String(employee?.employeeCode || '') || (employeeId ? `Employee ${String(employeeId).slice(0, 8)}` : 'Employee');
}

export default function Onboarding() {
  const [searchParams, setSearchParams] = useSearchParams();
  const selectedId = searchParams.get('id') || '';

  const [cases, setCases] = useState<JsonRecord[]>([]);
  const [total, setTotal] = useState(0);
  const [employees, setEmployees] = useState<JsonRecord[]>([]);
  const [detail, setDetail] = useState<JsonRecord | null>(null);
  const [loading, setLoading] = useState(true);
  const [detailLoading, setDetailLoading] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busyTask, setBusyTask] = useState('');
  const [busyCase, setBusyCase] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [casePage, employeePage] = await Promise.all([
        api<CasePage>('/api/v1/onboarding/cases?size=200'),
        api<CasePage>('/api/v1/employees?size=200').catch(() => ({ content: [], totalElements: 0 }))
      ]);
      setCases(casePage.content || []);
      setTotal(casePage.totalElements || 0);
      setEmployees(employeePage.content || []);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load onboarding cases. Refresh to try again.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const employeesById = useMemo(
    () => new Map(employees.map((employee) => [String(employee.id), employee])),
    [employees]
  );

  useEffect(() => {
    if (!selectedId) {
      setDetail(null);
      return;
    }
    let active = true;
    setDetailLoading(true);
    api<JsonRecord>(`/api/v1/onboarding/cases/${selectedId}`)
      .then((result) => {
        if (active) {
          setDetail(result);
          setError('');
        }
      })
      .catch((cause: unknown) => {
        if (active) setError(cause instanceof Error ? cause.message : 'Unable to load this onboarding case.');
      })
      .finally(() => {
        if (active) setDetailLoading(false);
      });
    return () => {
      active = false;
    };
  }, [selectedId]);

  const activeCases = cases.filter((item) => String(item.status) !== 'COMPLETED').length;
  const completedCases = cases.filter((item) => String(item.status) === 'COMPLETED').length;
  const selected = detail || cases.find((item) => String(item.id) === selectedId) || null;
  const tasks = Array.isArray(selected?.tasks) ? selected.tasks as JsonRecord[] : [];
  const pendingTasks = tasks.filter((task) => String(task.status) === 'PENDING').length;

  function selectCase(id: string) {
    const next = new URLSearchParams(searchParams);
    if (id) next.set('id', id);
    else next.delete('id');
    startTransition(() => setSearchParams(next, { replace: true }));
  }

  async function refreshSelected() {
    await load();
    if (selectedId) {
      const result = await api<JsonRecord>(`/api/v1/onboarding/cases/${selectedId}`);
      setDetail(result);
    }
  }

  async function completeTask(taskId: string) {
    setBusyTask(taskId);
    setError('');
    setNotice('');
    try {
      await api(`/api/v1/onboarding/tasks/${taskId}/complete`, {
        method: 'POST',
        body: JSON.stringify({ remarks: 'Completed in HRMS Workspace' })
      });
      setNotice('Onboarding task completed.');
      await refreshSelected();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to complete the task. Try again.');
    } finally {
      setBusyTask('');
    }
  }

  async function completeCase() {
    if (!selectedId) return;
    setBusyCase(true);
    setError('');
    setNotice('');
    try {
      await api(`/api/v1/onboarding/cases/${selectedId}/complete`, { method: 'POST' });
      setNotice('Onboarding completed. The employee record is now active.');
      await refreshSelected();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to complete onboarding. Finish all tasks first.');
    } finally {
      setBusyCase(false);
    }
  }

  return (
    <>
      <PageHeader
        eyebrow="Joiners"
        title="Onboarding"
        description="Track new joiner cases, complete pre-joining tasks, and activate employees."
        meta={`${total} cases in this tenant`}
        actions={<span className="count-chip">{activeCases} active</span>}
      />

      <Status kind="loading" message={loading ? 'Loading onboarding cases…' : undefined} />
      <Status kind="error" message={error} />
      <Status kind="success" message={notice} />

      <div className="stat-grid">
        <Stat label="Active cases" value={activeCases} detail="In progress" tone="amber" />
        <Stat label="Completed" value={completedCases} detail="Employees activated" tone="sage" />
        <Stat label="Selected progress" value={selected ? `${Number(selected.completedTaskCount || 0)}/${Number(selected.taskCount || 0)}` : '—'} detail={selected ? statusLabel(selected.status) : 'Choose a case'} tone="blue" />
      </div>

      <Panel>
        <Panel.Header
          title="Onboarding cases"
          description="Select a case to view its tasks and completion progress."
          actions={<span className="count-chip">{cases.length} shown</span>}
        />
        <Panel.Body className="panel__body--flush">
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Onboarding cases</caption>
              <thead>
                <tr>
                  <th scope="col">Employee</th>
                  <th scope="col">Start</th>
                  <th scope="col">Target</th>
                  <th scope="col">Progress</th>
                  <th scope="col">Status</th>
                  <th scope="col"><span className="sr-only">Actions</span></th>
                </tr>
              </thead>
              <tbody>
                {cases.map((item) => {
                  const id = String(item.id);
                  const taskCount = Number(item.taskCount || 0);
                  const completed = Number(item.completedTaskCount || 0);
                  const percent = taskCount ? Math.round((completed / taskCount) * 100) : 0;
                  return (
                    <tr key={id}>
                      <td>
                        <strong>{employeeLabel(employeesById, item.employeeId)}</strong>
                        <span className="table-subtext">{item.offerId ? `Offer ${String(item.offerId).slice(0, 8)}` : 'No offer linked'}</span>
                      </td>
                      <td>{formatDate(item.startDate)}</td>
                      <td>{formatDate(item.targetCompletionDate)}</td>
                      <td>
                        <div className="progress-cell">
                          <span className="progress-track"><span style={{ inlineSize: `${percent}%` }} /></span>
                          <span className="numeric">{completed}/{taskCount}</span>
                        </div>
                      </td>
                      <td><Badge>{statusLabel(item.status)}</Badge></td>
                      <td>
                        <div className="row-actions">
                          <Button size="small" onClick={() => selectCase(id)}>View</Button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
                {!cases.length ? (
                  <tr><td colSpan={6}><EmptyState title="No onboarding cases" description="Convert an accepted offer to create a case." /></td></tr>
                ) : null}
              </tbody>
            </table>
          </div>
        </Panel.Body>
      </Panel>

      {selected ? (
        <Panel>
          <Panel.Header
            title={`Case ${String(selected.id).slice(0, 8)}`}
            description={`${employeeLabel(employeesById, selected.employeeId)} · ${statusLabel(selected.status)}`}
            actions={
              <Button
                variant="primary"
                busy={busyCase}
                disabled={!selectedId || pendingTasks > 0 || String(selected.status) === 'COMPLETED'}
                onClick={() => void completeCase()}
              >
                {String(selected.status) === 'COMPLETED' ? 'Completed' : 'Complete onboarding'}
              </Button>
            }
          />
          <Panel.Body className="panel__body--flush">
            {detailLoading ? <Status kind="loading" message="Loading tasks…" /> : null}
            <div className="table-wrap">
              <table>
                <caption className="sr-only">Onboarding tasks</caption>
                <thead>
                  <tr>
                    <th scope="col">Task</th>
                    <th scope="col">Owner</th>
                    <th scope="col">Due</th>
                    <th scope="col">Status</th>
                    <th scope="col"><span className="sr-only">Actions</span></th>
                  </tr>
                </thead>
                <tbody>
                  {tasks.map((task) => {
                    const taskId = String(task.id);
                    const completed = String(task.status) === 'COMPLETED';
                    return (
                      <tr key={taskId}>
                        <td><strong>{task.title}</strong></td>
                        <td>{statusLabel(task.assigneeType)}</td>
                        <td>{formatDate(task.dueDate)}</td>
                        <td><Badge>{statusLabel(task.status)}</Badge></td>
                        <td>
                          <div className="row-actions">
                            {!completed ? (
                              <Button size="small" busy={busyTask === taskId} onClick={() => void completeTask(taskId)}>Complete</Button>
                            ) : (
                              <span className="table-subtext">Done {formatDate(task.completedAt)}</span>
                            )}
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                  {!tasks.length ? (
                    <tr><td colSpan={5}><EmptyState title="No tasks" description="This case has no onboarding tasks yet." /></td></tr>
                  ) : null}
                </tbody>
              </table>
            </div>
          </Panel.Body>
          {pendingTasks > 0 ? (
            <Panel.Footer>
              <span className="table-subtext">{pendingTasks} task{pendingTasks === 1 ? '' : 's'} remaining before the case can be completed.</span>
            </Panel.Footer>
          ) : null}
        </Panel>
      ) : null}
    </>
  );
}
