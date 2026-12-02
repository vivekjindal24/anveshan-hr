import { startTransition, useCallback, useDeferredValue, useEffect, useMemo, useRef, useState, ViewTransition } from 'react';
import type { FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, formatDate, formatMoney, JsonRecord } from '../api';
import { Avatar, Badge, Button, ConfirmDialog, EmptyState, Field, focusFirstInvalid, PageHeader, Panel, Status } from '../components/Ui';

type EmployeePage = { content: JsonRecord[]; totalElements: number };
type EmployeeForm = {
  employeeCode: string;
  firstName: string;
  lastName: string;
  email: string;
  status: string;
  basicSalary: string;
  dateOfJoining: string;
};
type EmployeeErrors = Partial<Record<keyof EmployeeForm, string>>;

const emptyForm: EmployeeForm = {
  employeeCode: '',
  firstName: '',
  lastName: '',
  email: '',
  status: 'ACTIVE',
  basicSalary: '0',
  dateOfJoining: ''
};

function shortId(value: unknown): string {
  const text = String(value || '');
  return text ? text.slice(0, 8) : '-';
}

export default function Employees() {
  const [searchParams, setSearchParams] = useSearchParams();
  const query = searchParams.get('q') || '';
  const deferredQuery = useDeferredValue(query);
  const formRef = useRef<HTMLFormElement>(null);
  const [rows, setRows] = useState<JsonRecord[]>([]);
  const [total, setTotal] = useState(0);
  const [form, setForm] = useState<EmployeeForm>({ ...emptyForm });
  const [errors, setErrors] = useState<EmployeeErrors>({});
  const [showForm, setShowForm] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<JsonRecord | null>(null);
  const [profile, setProfile] = useState<JsonRecord | null>(null);
  const [jobHistory, setJobHistory] = useState<JsonRecord[]>([]);
  const [compensation, setCompensation] = useState<JsonRecord[]>([]);
  const [profileLoading, setProfileLoading] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const page = await api<EmployeePage>('/api/employees?size=100');
      setRows(page.content || []);
      setTotal(page.totalElements || 0);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load employees. Refresh to try again.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const filtered = useMemo(() => {
    const term = deferredQuery.trim().toLowerCase();
    if (!term) return rows;
    return rows.filter((row) =>
      [row.employeeCode, row.firstName, row.lastName, row.email]
        .some((value) => String(value || '').toLowerCase().includes(term))
    );
  }, [rows, deferredQuery]);

  function update(field: keyof EmployeeForm, value: string) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  function setQuery(value: string) {
    const next = new URLSearchParams(searchParams);
    if (value) next.set('q', value);
    else next.delete('q');
    startTransition(() => setSearchParams(next, { replace: true }));
  }

  async function create(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const nextErrors: EmployeeErrors = {};
    if (!form.employeeCode.trim()) nextErrors.employeeCode = 'Enter an employee code.';
    if (!form.firstName.trim()) nextErrors.firstName = 'Enter a first name.';
    if (form.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) nextErrors.email = 'Enter a valid email address.';
    if (Number(form.basicSalary) < 0) nextErrors.basicSalary = 'Use a salary of zero or more.';
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      requestAnimationFrame(() => focusFirstInvalid(formRef.current));
      return;
    }

    setBusy(true);
    setError('');
    setNotice('');
    try {
      await api('/api/employees', {
        method: 'POST',
        body: JSON.stringify({
          ...form,
          employeeCode: form.employeeCode.trim(),
          firstName: form.firstName.trim(),
          lastName: form.lastName.trim(),
          email: form.email.trim(),
          basicSalary: Number(form.basicSalary || 0),
          dateOfJoining: form.dateOfJoining || null
        })
      });
      setForm({ ...emptyForm });
      setErrors({});
      setShowForm(false);
      setNotice('Employee added to the directory.');
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to add the employee. Check the details and try again.');
    } finally {
      setBusy(false);
    }
  }

  async function openProfile(row: JsonRecord) {
    const publicId = String(row.publicId || '');
    if (!publicId) {
      setError('This employee has no public profile identifier yet. Refresh and try again.');
      return;
    }
    setProfileLoading(true);
    setError('');
    setNotice('');
    try {
      const [detail, history, compensationRows] = await Promise.all([
        api<JsonRecord>(`/api/v1/employees/${publicId}`),
        api<JsonRecord[]>(`/api/v1/employees/${publicId}/job-history`).catch(() => []),
        api<JsonRecord[]>(`/api/v1/employees/${publicId}/compensation`).catch(() => [])
      ]);
      setProfile(detail);
      setJobHistory(history || []);
      setCompensation(compensationRows || []);
    } catch (cause) {
      setProfile(null);
      setJobHistory([]);
      setCompensation([]);
      setError(cause instanceof Error ? cause.message : 'Unable to load the employee profile.');
    } finally {
      setProfileLoading(false);
    }
  }

  async function remove() {
    if (!pendingDelete) return;
    const employee = pendingDelete;
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await api(`/api/employees/${Number(employee.id)}`, { method: 'DELETE' });
      setPendingDelete(null);
      setNotice(`${employee.firstName || 'Employee'} removed from the directory.`);
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to remove the employee. Try again.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <PageHeader
        eyebrow="Employee master"
        title="Employees"
        description="Maintain the employee directory and core employment details."
        meta={`${total} records in this tenant`}
        actions={
          <Button
            variant="primary"
            onClick={() => startTransition(() => setShowForm((open) => !open))}
          >
            {showForm ? 'Close form' : 'Add employee'}
          </Button>
        }
      />

      <Status kind="loading" message={loading ? 'Loading employees…' : undefined} />
      <Status kind="error" message={error} />
      <Status kind="success" message={notice} />

      {showForm ? (
        <ViewTransition enter="form-enter" exit="form-exit" default="none">
          <Panel>
            <Panel.Header title="New employee" description="Required fields are marked in the form." />
            <Panel.Body>
              <form ref={formRef} className="form-grid" onSubmit={create} noValidate>
                <Field label="Employee code" name="employeeCode" error={errors.employeeCode} hint="Use the official identifier.">
                  <input id="employeeCode" name="employeeCode" required autoComplete="off" spellCheck={false} inputMode="text" value={form.employeeCode} onChange={(event) => update('employeeCode', event.target.value)} />
                </Field>
                <Field label="First name" name="firstName" error={errors.firstName}>
                  <input id="firstName" name="firstName" required autoComplete="off" value={form.firstName} onChange={(event) => update('firstName', event.target.value)} />
                </Field>
                <Field label="Last name" name="lastName" error={errors.lastName}>
                  <input id="lastName" name="lastName" autoComplete="off" value={form.lastName} onChange={(event) => update('lastName', event.target.value)} />
                </Field>
                <Field label="Email" name="email" error={errors.email} hint="name@company.com…">
                  <input id="email" name="email" type="email" inputMode="email" autoComplete="off" spellCheck={false} value={form.email} onChange={(event) => update('email', event.target.value)} />
                </Field>
                <Field label="Status" name="status">
                  <select id="status" name="status" value={form.status} onChange={(event) => update('status', event.target.value)}>
                    <option value="ACTIVE">Active</option>
                    <option value="INACTIVE">Inactive</option>
                    <option value="ON_LEAVE">On leave</option>
                  </select>
                </Field>
                <Field label="Basic salary" name="basicSalary" error={errors.basicSalary} hint="Annual base amount.">
                  <input id="basicSalary" name="basicSalary" type="number" min="0" step="1" inputMode="numeric" autoComplete="off" value={form.basicSalary} onChange={(event) => update('basicSalary', event.target.value)} />
                </Field>
                <Field label="Date of joining" name="dateOfJoining">
                  <input id="dateOfJoining" name="dateOfJoining" type="date" autoComplete="off" value={form.dateOfJoining} onChange={(event) => update('dateOfJoining', event.target.value)} />
                </Field>
                <div className="form-actions">
                  <Button variant="primary" type="submit" busy={busy}>{busy ? 'Saving…' : 'Save employee'}</Button>
                </div>
              </form>
            </Panel.Body>
          </Panel>
        </ViewTransition>
      ) : null}

      {profileLoading ? <Status kind="loading" message="Loading employee profile…" /> : null}
      {profile ? (
        <ViewTransition key={String(profile.id)} enter="content-enter" exit="content-exit" default="none">
          <>
            <section className="profile-card">
              <Avatar value={`${profile.firstName || ''} ${profile.lastName || ''}`} size="large" />
              <div>
                <p className="profile-card__eyebrow">{profile.employeeCode}</p>
                <h2>{[profile.firstName, profile.lastName].filter(Boolean).join(' ')}</h2>
                <p>{profile.email || 'No email'} · {profile.employmentType || 'Employment type not set'}</p>
              </div>
              <Badge>{profile.status}</Badge>
            </section>

            <Panel>
              <Panel.Header title="Employment details" description="Core profile, role links, and statutory fields." />
              <Panel.Body>
                <dl className="detail-list">
                  <div><dt>Department</dt><dd>{shortId(profile.departmentId)}</dd></div>
                  <div><dt>Position</dt><dd>{shortId(profile.positionId)}</dd></div>
                  <div><dt>Job profile</dt><dd>{shortId(profile.jobProfileId)}</dd></div>
                  <div><dt>Manager</dt><dd>{shortId(profile.managerId)}</dd></div>
                  <div><dt>Work location</dt><dd>{profile.workLocation || '-'}</dd></div>
                  <div><dt>Date of joining</dt><dd>{formatDate(profile.dateOfJoining)}</dd></div>
                  <div><dt>Confirmation</dt><dd>{formatDate(profile.dateOfConfirmation)}</dd></div>
                  <div><dt>Probation ends</dt><dd>{formatDate(profile.probationEndDate)}</dd></div>
                  <div><dt>Basic salary</dt><dd>{formatMoney(profile.basicSalary)}</dd></div>
                  <div><dt>Bank account</dt><dd>{profile.bankAccount || '-'}</dd></div>
                  <div><dt>PAN</dt><dd>{profile.panNumber || '-'}</dd></div>
                  <div><dt>Address</dt><dd>{profile.address || '-'}</dd></div>
                </dl>
              </Panel.Body>
            </Panel>

            <div className="content-grid content-grid--two">
              <Panel>
                <Panel.Header title="Job history" description="Effective-dated role and organisation changes." />
                <Panel.Body className="panel__body--flush">
                  <div className="table-wrap">
                    <table>
                      <caption className="sr-only">Employee job history</caption>
                      <thead><tr><th scope="col">From</th><th scope="col">To</th><th scope="col">Position</th><th scope="col">Org unit</th><th scope="col">Status</th></tr></thead>
                      <tbody>
                        {jobHistory.map((item) => (
                          <tr key={item.id}>
                            <td>{formatDate(item.effectiveFrom)}</td>
                            <td>{formatDate(item.effectiveTo)}</td>
                            <td>{shortId(item.positionId)}</td>
                            <td>{shortId(item.orgUnitId)}</td>
                            <td><Badge>{item.status}</Badge></td>
                          </tr>
                        ))}
                        {!jobHistory.length ? <tr><td colSpan={5}><EmptyState title="No job history" description="History appears after employment changes." /></td></tr> : null}
                      </tbody>
                    </table>
                  </div>
                </Panel.Body>
              </Panel>

              <Panel>
                <Panel.Header title="Compensation history" description="Effective-dated annual compensation." />
                <Panel.Body className="panel__body--flush">
                  <div className="table-wrap">
                    <table>
                      <caption className="sr-only">Employee compensation history</caption>
                      <thead><tr><th scope="col">From</th><th scope="col">To</th><th scope="col">Annual CTC</th><th scope="col">Status</th></tr></thead>
                      <tbody>
                        {compensation.map((item) => (
                          <tr key={item.id}>
                            <td>{formatDate(item.effectiveFrom)}</td>
                            <td>{formatDate(item.effectiveTo)}</td>
                            <td className="numeric">{formatMoney(item.annualCtc)}</td>
                            <td><Badge>{item.status}</Badge></td>
                          </tr>
                        ))}
                        {!compensation.length ? <tr><td colSpan={4}><EmptyState title="No compensation rows" description="Compensation is restricted or not yet recorded." /></td></tr> : null}
                      </tbody>
                    </table>
                  </div>
                </Panel.Body>
              </Panel>
            </div>
          </>
        </ViewTransition>
      ) : null}

      <Panel>
        <Panel.Header
          title="Employee directory"
          description="Search by code, name, or email."
          actions={<span className="count-chip">{filtered.length} shown</span>}
        />
        <Panel.Body className="panel__body--flush">
          <div className="table-toolbar">
            <Field label="Search employees" name="employeeSearch" className="table-search">
              <input id="employeeSearch" name="employeeSearch" type="search" inputMode="search" autoComplete="off" spellCheck={false} placeholder="Search code, name, or email…" value={query} onChange={(event) => setQuery(event.target.value)} />
            </Field>
            <span className="table-toolbar__hint">{deferredQuery !== query ? 'Updating results…' : 'Select a row action to manage a record.'}</span>
          </div>
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Employee directory</caption>
              <thead>
                <tr>
                  <th scope="col">Code</th>
                  <th scope="col">Name</th>
                  <th scope="col">Email</th>
                  <th scope="col">Status</th>
                  <th scope="col">Department</th>
                  <th scope="col">Basic</th>
                  <th scope="col">Joined</th>
                  <th scope="col"><span className="sr-only">Actions</span></th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((row) => (
                  <tr key={row.id}>
                    <td className="mono">{row.employeeCode}</td>
                    <td><strong>{[row.firstName, row.lastName].filter(Boolean).join(' ')}</strong></td>
                    <td className="truncate-cell">{row.email || '-'}</td>
                    <td><Badge>{row.status}</Badge></td>
                    <td>{row.departmentId ?? '-'}</td>
                    <td className="numeric">{formatMoney(row.basicSalary)}</td>
                    <td>{formatDate(row.dateOfJoining)}</td>
                    <td>
                      <div className="row-actions">
                        <Button variant="quiet" size="small" onClick={() => void openProfile(row)}>View</Button>
                        <Button variant="quiet" size="small" onClick={() => setPendingDelete(row)}>Remove</Button>
                      </div>
                    </td>
                  </tr>
                ))}
                {!filtered.length ? (
                  <tr><td colSpan={8}><EmptyState title="No employees found" description={query ? 'Try a different search term.' : 'Add an employee to populate the directory.'} /></td></tr>
                ) : null}
              </tbody>
            </table>
          </div>
        </Panel.Body>
      </Panel>

      <ConfirmDialog
        open={Boolean(pendingDelete)}
        title="Remove employee"
        description={`This removes ${pendingDelete?.firstName || 'this employee'} from the directory. This action cannot be undone.`}
        confirmLabel="Remove employee"
        onConfirm={() => void remove()}
        onCancel={() => setPendingDelete(null)}
      />
    </>
  );
}
