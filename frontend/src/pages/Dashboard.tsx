import { useCallback, useEffect, useState } from 'react';
import { api, formatNumber, JsonRecord } from '../api';
import { Button, MetricBars, PageHeader, Panel, Stat, Status } from '../components/Ui';

const metricCards = [
  { key: 'totalEmployees', label: 'Total employees', detail: 'Across the tenant', tone: 'sage' as const },
  { key: 'activeEmployees', label: 'Active employees', detail: 'Currently employed', tone: 'sage' as const },
  { key: 'pendingLeaves', label: 'Pending leave', detail: 'Awaiting review', tone: 'amber' as const },
  { key: 'approvedLeaves', label: 'Approved leave', detail: 'Scheduled time off', tone: 'blue' as const },
  { key: 'todayAttendance', label: 'Today attendance', detail: 'Marked entries', tone: 'ink' as const },
  { key: 'pendingApprovals', label: 'Pending approvals', detail: 'Action required', tone: 'amber' as const }
];

function displayMetric(value: unknown): string {
  const numeric = Number(value);
  return value === null || value === undefined || value === '' ? '-' : Number.isFinite(numeric) ? formatNumber(numeric) : String(value);
}

export default function Dashboard() {
  const [metrics, setMetrics] = useState<JsonRecord>({});
  const [departments, setDepartments] = useState<JsonRecord>({});
  const [leaveStatus, setLeaveStatus] = useState<JsonRecord>({});
  const [modules, setModules] = useState<JsonRecord>({});
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async (initial: boolean) => {
    if (initial) setLoading(true);
    else setRefreshing(true);
    setError('');
    try {
      const [nextMetrics, nextDepartments, nextLeaveStatus, nextModules] = await Promise.all([
        api<JsonRecord>('/api/analytics/dashboard'),
        api<JsonRecord>('/api/analytics/headcount-by-department'),
        api<JsonRecord>('/api/analytics/leave-status'),
        api<JsonRecord>('/api/analytics/modules')
      ]);
      setMetrics(nextMetrics || {});
      setDepartments(nextDepartments || {});
      setLeaveStatus(nextLeaveStatus || {});
      setModules(nextModules || {});
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load analytics. Refresh to try again.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    void load(true);
  }, [load]);

  return (
    <>
      <PageHeader
        eyebrow="People intelligence"
        title="Workforce overview"
        description="A live read on headcount, time off, attendance, and approvals."
        meta="Tenant DEFAULT · Updated just now"
        actions={<Button variant="secondary" busy={refreshing} onClick={() => void load(false)}>Refresh metrics</Button>}
      />

      <Status kind="loading" message={loading ? 'Loading metrics…' : undefined} />
      <Status kind="error" message={error} detail="Refresh to try again." />

      <div className="stat-grid">
        {metricCards.map((card) => (
          <Stat key={card.key} label={card.label} value={displayMetric(metrics[card.key])} detail={card.detail} tone={card.tone} />
        ))}
      </div>

      <div className="content-grid content-grid--two">
        <Panel>
          <Panel.Header title="Headcount by department" description="Where the workforce is concentrated" />
          <Panel.Body><MetricBars data={departments} tone="sage" /></Panel.Body>
        </Panel>
        <Panel>
          <Panel.Header title="Leave request status" description="Current review pipeline" />
          <Panel.Body><MetricBars data={leaveStatus} tone="amber" /></Panel.Body>
        </Panel>
      </div>

      <Panel>
        <Panel.Header title="Records by module" description="Data volume across the REST surface" />
        <Panel.Body><MetricBars data={modules} tone="blue" /></Panel.Body>
      </Panel>
    </>
  );
}
