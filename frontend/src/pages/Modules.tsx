import { startTransition, useDeferredValue, useEffect, useMemo, useState, ViewTransition } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { api, formatNumber } from '../api';
import { allModules, moduleCounts, moduleGroups } from '../moduleCatalog';
import type { ModuleGroup, ModuleTag, Plan } from '../moduleCatalog';
import { Button, EmptyState, Field, PageHeader, Panel, Stat, Status } from '../components/Ui';

type ModuleCatalog = { modules: Record<string, string[]>; totalModules: number };
type VisibleGroup = ModuleGroup & { visibleModules: typeof allModules };
type ViewMode = 'catalog' | 'plans' | 'api';

const counts = moduleCounts();
const views: Array<{ value: ViewMode; label: string }> = [
  { value: 'catalog', label: 'Catalog' },
  { value: 'plans', label: 'Plan matrix' },
  { value: 'api', label: 'API endpoints' }
];
const tags: Array<{ value: ModuleTag; label: string }> = [
  { value: 'NEW', label: 'New' },
  { value: 'ADD-ON', label: 'Add-on' },
  { value: 'AI', label: 'AI' }
];
const plans: Plan[] = ['Essential', 'Growth', 'Premium'];

function tagLabel(tag: ModuleTag): string {
  return tag === 'ADD-ON' ? 'Add-on' : tag === 'AI' ? 'AI' : 'New';
}

function availability(group: ModuleGroup, plan: Plan): string {
  if (!group.plans.includes(plan)) return '-';
  return group.addOn ? 'Add-on' : 'Included';
}

export default function Modules() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const view = (searchParams.get('view') || 'catalog') as ViewMode;
  const groupSlug = searchParams.get('group') || '';
  const tag = searchParams.get('tag') as ModuleTag | null;
  const query = searchParams.get('q') || '';
  const deferredQuery = useDeferredValue(query);
  const endpoint = searchParams.get('endpoint') || '';
  const [filter, setFilter] = useState('');
  const deferredFilter = useDeferredValue(filter);
  const [catalog, setCatalog] = useState<ModuleCatalog | null>(null);
  const [preview, setPreview] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [previewError, setPreviewError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let active = true;
    api<ModuleCatalog>('/api/modules')
      .then((data) => {
        if (!active) return;
        setCatalog(data);
        const first = Object.keys(data.modules || {})[0];
        if (!searchParams.get('endpoint') && data.modules?.[first]?.[0]) {
          const next = new URLSearchParams(searchParams);
          next.set('endpoint', data.modules[first][0]);
          startTransition(() => setSearchParams(next, { replace: true }));
        }
      })
      .catch((cause) => {
        if (active) setError(cause instanceof Error ? cause.message : 'Unable to load the API catalog. Refresh to try again.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [searchParams, setSearchParams]);

  const visibleGroups = useMemo<VisibleGroup[]>(() => {
    const term = deferredQuery.trim().toLowerCase();
    return moduleGroups
      .filter((group) => !groupSlug || group.slug === groupSlug)
      .map((group) => ({
        ...group,
        visibleModules: group.modules.filter((module) => {
          if (tag && !module.tags.includes(tag)) return false;
          if (!term) return true;
          return `${group.name} ${module.name} ${module.description}`.toLowerCase().includes(term);
        })
      }))
      .filter((group) => group.visibleModules.length > 0);
  }, [deferredQuery, groupSlug, tag]);

  const endpoints = useMemo(
    () => Object.entries(catalog?.modules || {}).flatMap(([module, values]) => values.map((value) => ({ module, value }))),
    [catalog]
  );

  const visibleEndpoints = useMemo(() => {
    const term = deferredFilter.trim().toLowerCase();
    if (!term) return endpoints;
    return endpoints.filter((item) => `${item.module} ${item.value}`.toLowerCase().includes(term));
  }, [endpoints, deferredFilter]);

  function setParam(key: 'view' | 'group' | 'tag' | 'q' | 'endpoint', value: string) {
    const next = new URLSearchParams(searchParams);
    if (value) next.set(key, value);
    else next.delete(key);
    startTransition(() => setSearchParams(next, { replace: true }));
  }

  async function previewEndpoint() {
    if (!endpoint) return;
    setBusy(true);
    setPreviewError('');
    const path = endpoint.split('{employeeId}').join('1').split('{id}').join('1');
    try {
      const data = await api(path);
      setPreview(JSON.stringify(data, null, 2));
    } catch (cause) {
      setPreviewError(cause instanceof Error ? cause.message : 'Unable to preview the endpoint. Try another one.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <PageHeader
        eyebrow="Product surface"
        title="Module Catalog"
        description="Browse the full people-operations catalog, plan availability, and live REST surface."
        meta={`${counts.groups} feature groups · ${counts.modules} modules · ${counts.new} new features`}
        actions={
          <>
            <Button onClick={() => setParam('view', 'plans')}>Plan matrix</Button>
            <Button variant="primary" onClick={() => navigate('/ai')}>Open AI assistant</Button>
          </>
        }
      />

      <Status kind="loading" message={loading ? 'Loading module catalog…' : undefined} />
      <Status kind="error" message={error} />

      <div className="catalog-metrics">
        <Stat label="Feature groups" value={formatNumber(counts.groups)} detail="Catalog taxonomy" tone="ink" />
        <Stat label="Modules" value={formatNumber(counts.modules)} detail="Navigable capabilities" tone="sage" />
        <Stat label="New features" value={formatNumber(counts.new)} detail="Recently highlighted" tone="coral" />
        <Stat label="Add-on groups" value={formatNumber(counts.addOns)} detail="Extend the core suite" tone="amber" />
      </div>

      <div className="module-view-tabs" role="group" aria-label="Module catalog views">
        {views.map((item) => (
          <button
            key={item.value}
            type="button"
            className={`filter-chip${view === item.value ? ' is-active' : ''}`}
            aria-pressed={view === item.value}
            onClick={() => setParam('view', item.value)}
          >
            {item.label}
          </button>
        ))}
      </div>

      {view === 'catalog' ? (
        <ViewTransition key={`catalog-${groupSlug}-${tag}`} enter="content-enter" default="none">
          <>
            <Panel className="module-hero">
              <Panel.Header title="Agentic AI assistant" description="Policy answers, workflow guidance, and next-step suggestions in one place." actions={<Link className="button button--primary button--medium" to="/ai">Open assistant</Link>} />
              <Panel.Body>
                <div className="module-hero__grid">
                  <div><strong>NAVOS-style</strong><span>Agentic guidance across HR, payroll, leave, and attendance.</span></div>
                  <div><strong>New</strong><span>Highlighted capabilities are tagged in the catalog.</span></div>
                  <div><strong>Add-ons</strong><span>Optional groups are marked and available by plan.</span></div>
                </div>
              </Panel.Body>
            </Panel>

            <Panel>
              <Panel.Header title="Feature groups" description="Filter by group, tag, or keyword." actions={<span className="count-chip">{visibleGroups.reduce((total, group) => total + group.visibleModules.length, 0)} modules shown</span>} />
              <Panel.Body className="panel__body--flush">
                <div className="catalog-toolbar">
                  <Field label="Search modules" name="moduleSearch" className="table-search">
                    <input id="moduleSearch" name="moduleSearch" type="search" inputMode="search" autoComplete="off" spellCheck={false} placeholder="Search 100+ capabilities…" value={query} onChange={(event) => setParam('q', event.target.value)} />
                  </Field>
                  <div className="catalog-filters">
                    <label className="compact-field">
                      <span>Group</span>
                      <select aria-label="Filter by feature group" value={groupSlug} onChange={(event) => setParam('group', event.target.value)}>
                        <option value="">All groups</option>
                        {moduleGroups.map((group) => <option key={group.slug} value={group.slug}>{group.name}</option>)}
                      </select>
                    </label>
                    <label className="compact-field">
                      <span>Tag</span>
                      <select aria-label="Filter by module tag" value={tag || ''} onChange={(event) => setParam('tag', event.target.value)}>
                        <option value="">All tags</option>
                        {tags.map((item) => <option key={item.value} value={item.value}>{item.label}</option>)}
                      </select>
                    </label>
                  </div>
                </div>

                <div className="group-grid">
                  {visibleGroups.map((group) => (
                    <Panel className="group-card" key={group.slug}>
                      <Panel.Header
                        title={group.name}
                        description={group.description}
                        actions={
                          <>
                            {group.addOn ? <span className="tag-pill tag-pill--add-on">Add-on</span> : null}
                            <span className="count-chip">{group.visibleModules.length}/{group.modules.length}</span>
                          </>
                        }
                      />
                      <Panel.Body>
                        <div className="module-links">
                          {group.visibleModules.map((module) => (
                            <Link key={module.slug} className="module-link" to={`/modules/${module.slug}`}>
                              <span className="module-link__name">{module.name}</span>
                              <span className="module-link__tags">
                                {module.tags.map((item) => <span key={item} className={`tag-pill tag-pill--${item.toLowerCase()}`}>{tagLabel(item)}</span>)}
                                {module.area ? <span className="module-link__route">Live</span> : null}
                              </span>
                            </Link>
                          ))}
                        </div>
                      </Panel.Body>
                    </Panel>
                  ))}
                  {!visibleGroups.length ? (
                    <EmptyState title="No modules found" description="Clear a filter or try a different keyword." />
                  ) : null}
                </div>
              </Panel.Body>
            </Panel>
          </>
        </ViewTransition>
      ) : null}

      {view === 'plans' ? (
        <ViewTransition enter="content-enter" default="none">
          <Panel>
            <Panel.Header title="Plan availability" description="Group-level inclusion across Essential, Growth, and Premium." />
            <Panel.Body className="panel__body--flush">
              <div className="table-wrap">
                <table>
                  <caption className="sr-only">Module availability by plan</caption>
                  <thead>
                    <tr>
                      <th scope="col">Feature group</th>
                      <th scope="col">Modules</th>
                      {plans.map((plan) => <th key={plan} scope="col">{plan}</th>)}
                    </tr>
                  </thead>
                  <tbody>
                    {moduleGroups.map((group) => (
                      <tr key={group.slug}>
                        <td><Link to={`/modules?group=${group.slug}`}><strong>{group.name}</strong></Link></td>
                        <td className="numeric">{group.modules.length}</td>
                        {plans.map((plan) => <td key={plan} className="plan-cell">{availability(group, plan)}</td>)}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </Panel.Body>
          </Panel>
        </ViewTransition>
      ) : null}

      {view === 'api' ? (
        <ViewTransition enter="content-enter" default="none">
          <>
            <Panel>
              <Panel.Header title="API endpoints" description="Live routes exposed by the REST backend." actions={<span className="count-chip">{visibleEndpoints.length} endpoints</span>} />
              <Panel.Body className="panel__body--flush">
                <div className="table-toolbar">
                  <Field label="Filter endpoints" name="endpointFilter" className="table-search">
                    <input id="endpointFilter" name="endpointFilter" type="search" inputMode="search" autoComplete="off" spellCheck={false} placeholder="Filter by module or route…" value={filter} onChange={(event) => setFilter(event.target.value)} />
                  </Field>
                  <span className="table-toolbar__hint">{deferredFilter !== filter ? 'Updating results…' : 'The selected endpoint is stored in the URL.'}</span>
                </div>
                <div className="module-grid">
                  {Object.entries(catalog?.modules || {}).map(([module, values]) => {
                    const shown = values.filter((value) => !deferredFilter || `${module} ${value}`.toLowerCase().includes(deferredFilter.trim().toLowerCase()));
                    if (!shown.length) return null;
                    return (
                      <section className="module-card" key={module}>
                        <header className="module-card__header">
                          <h3>{module.split('_').join(' ')}</h3>
                          <span>{values.length} endpoints</span>
                        </header>
                        <div className="endpoint-list">
                          {shown.map((value) => (
                            <button
                              key={value}
                              type="button"
                              className={`endpoint${endpoint === value ? ' is-active' : ''}`}
                              aria-pressed={endpoint === value}
                              onClick={() => setParam('endpoint', value)}
                            >
                              {value}
                            </button>
                          ))}
                        </div>
                      </section>
                    );
                  })}
                  {!visibleEndpoints.length && !loading ? <EmptyState title="No endpoints found" description="Try a different filter." /> : null}
                </div>
              </Panel.Body>
            </Panel>

            <Panel>
              <Panel.Header title="Endpoint preview" description="A live response from the selected route." actions={<Button variant="primary" busy={busy} disabled={!endpoint} onClick={() => void previewEndpoint()}>{busy ? 'Loading…' : 'Preview'}</Button>} />
              <Panel.Body>
                <p className="selected-endpoint mono">{endpoint || 'Select an endpoint above'}</p>
                <Status kind="error" message={previewError} />
                <pre className="json-view">{preview || 'No preview yet'}</pre>
              </Panel.Body>
            </Panel>
          </>
        </ViewTransition>
      ) : null}
    </>
  );
}
