import { startTransition, useCallback, useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, formatDateTime, formatMoney, JsonRecord } from '../api';
import { Badge, Button, EmptyState, Field, focusFirstInvalid, PageHeader, Panel, Status } from '../components/Ui';

type PayrollErrors = { month?: string; year?: string };

export default function Payroll() {
  const [searchParams, setSearchParams] = useSearchParams();
  const month = searchParams.get('month') || String(new Date().getMonth() + 1);
  const year = searchParams.get('year') || String(new Date().getFullYear());
  const formRef = useRef<HTMLFormElement>(null);
  const [runs, setRuns] = useState<JsonRecord[]>([]);
  const [name, setName] = useState('');
  const [errors, setErrors] = useState<PayrollErrors>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const page = await api<{ content: JsonRecord[] }>('/api/payroll/runs?size=100');
      setRuns(page.content || []);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load payroll runs. Refresh to try again.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  function setPeriod(key: 'month' | 'year', value: string) {
    const next = new URLSearchParams(searchParams);
    next.set(key, value);
    startTransition(() => setSearchParams(next, { replace: true }));
  }

  async function process(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const monthValue = Number(month);
    const yearValue = Number(year);
    const nextErrors: PayrollErrors = {};
    if (!Number.isInteger(monthValue) || monthValue < 1 || monthValue > 12) nextErrors.month = 'Choose a month from 1 to 12.';
    if (!Number.isInteger(yearValue) || yearValue < 2000) nextErrors.year = 'Choose a year from 2000 onward.';
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      requestAnimationFrame(() => focusFirstInvalid(formRef.current));
      return;
    }

    setBusy(true);
    setError('');
    setNotice('');
    try {
      const query = new URLSearchParams({ month, year, name: name.trim() || `Payroll ${month}/${year}` });
      await api(`/api/payroll/runs/process?${query.toString()}`, { method: 'POST' });
      setName('');
      setNotice('Payroll run processed.');
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to process payroll. Check the period and try again.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <PageHeader eyebrow="Compensation" title="Payroll" description="Run monthly payroll and review completed cycles." meta={`${runs.length} processed runs`} />

      <Status kind="loading" message={loading ? 'Loading payroll runs…' : undefined} />
      <Status kind="error" message={error} />
      <Status kind="success" message={notice} />

      <Panel>
        <Panel.Header title="Process a payroll run" description="The period is stored in the URL for repeatable runs." />
        <Panel.Body>
          <form ref={formRef} className="form-grid form-grid--align-end" onSubmit={process} noValidate>
            <Field label="Month" name="month" error={errors.month}>
              <input id="month" name="month" type="number" min="1" max="12" step="1" inputMode="numeric" autoComplete="off" required value={month} onChange={(event) => setPeriod('month', event.target.value)} />
            </Field>
            <Field label="Year" name="year" error={errors.year}>
              <input id="year" name="year" type="number" min="2000" step="1" inputMode="numeric" autoComplete="off" required value={year} onChange={(event) => setPeriod('year', event.target.value)} />
            </Field>
            <Field label="Run name" name="runName" hint="Optional. Defaults to the selected period.">
              <input id="runName" name="runName" autoComplete="off" placeholder="December payroll…" value={name} onChange={(event) => setName(event.target.value)} />
            </Field>
            <div className="form-actions">
              <Button variant="primary" type="submit" busy={busy}>{busy ? 'Processing…' : 'Process run'}</Button>
            </div>
          </form>
        </Panel.Body>
      </Panel>

      <Panel>
        <Panel.Header title="Payroll runs" description="Net and gross totals for each processed cycle." />
        <Panel.Body className="panel__body--flush">
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Payroll runs</caption>
              <thead>
                <tr>
                  <th scope="col">Run</th>
                  <th scope="col">Period</th>
                  <th scope="col">Status</th>
                  <th scope="col">Employees</th>
                  <th scope="col">Gross</th>
                  <th scope="col">Net</th>
                  <th scope="col">Processed</th>
                </tr>
              </thead>
              <tbody>
                {runs.map((row) => (
                  <tr key={row.id}>
                    <td><strong>{row.name}</strong></td>
                    <td>{String(row.month || '-')}/{String(row.year || '-')}</td>
                    <td><Badge>{row.status}</Badge></td>
                    <td className="numeric">{row.employeeCount ?? 0}</td>
                    <td className="numeric">{formatMoney(row.totalGross)}</td>
                    <td className="numeric">{formatMoney(row.totalNet)}</td>
                    <td>{formatDateTime(row.processedAt)}</td>
                  </tr>
                ))}
                {!runs.length ? <tr><td colSpan={7}><EmptyState title="No payroll runs" description="Process a run to see payroll history." /></td></tr> : null}
              </tbody>
            </table>
          </div>
        </Panel.Body>
      </Panel>
    </>
  );
}
