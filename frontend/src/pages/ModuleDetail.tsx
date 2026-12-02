import { ViewTransition } from 'react';
import { Link, useParams } from 'react-router-dom';
import { findGroupBySlug, findModuleBySlug } from '../moduleCatalog';
import type { ModuleTag, Plan } from '../moduleCatalog';
import { Badge, EmptyState, PageHeader, Panel } from '../components/Ui';

const capabilities = [
  { title: 'Configure', description: 'Set up rules, policies, and defaults for this capability.' },
  { title: 'Operate', description: 'Run day-to-day actions with guided validation and status feedback.' },
  { title: 'Review', description: 'Track exceptions, approvals, and ownership across the workspace.' },
  { title: 'Report', description: 'Export records and inspect trends through shared analytics.' }
];

function tagLabel(tag: ModuleTag): string {
  return tag === 'ADD-ON' ? 'Add-on' : tag === 'AI' ? 'AI' : 'New';
}

export default function ModuleDetail() {
  const { slug } = useParams();
  const item = findModuleBySlug(slug);
  const group = findGroupBySlug(item?.groupSlug);

  if (!item || !group) {
    return (
      <>
        <PageHeader eyebrow="Module catalog" title="Module not found" description="The requested capability is not in this catalog." />
        <Panel>
          <Panel.Body>
            <EmptyState title="Unknown module" description="Return to the catalog to browse available capabilities." />
            <div className="form-actions">
              <Link className="button button--primary button--medium" to="/modules">Back to catalog</Link>
            </div>
          </Panel.Body>
        </Panel>
      </>
    );
  }

  const related = group.modules.filter((entry) => entry.slug !== item.slug).slice(0, 6);

  return (
    <ViewTransition key={item.slug} enter="content-enter" default="none">
      <>
        <PageHeader
          eyebrow={group.name}
          title={item.name}
          description={item.description}
          meta={`${group.modules.length} modules in this group · ${item.plans.join(' / ')}`}
          actions={
            item.area ? (
              <Link className="button button--primary button--medium" to={item.area}>Open related workspace</Link>
            ) : (
              <Link className="button button--secondary button--medium" to="/modules">Back to catalog</Link>
            )
          }
        />

        <div className="content-grid content-grid--two">
          <Panel>
            <Panel.Header title="Module overview" description="Catalog status and availability." />
            <Panel.Body>
              <dl className="detail-list">
                <div><dt>Category</dt><dd><Link to={`/modules?group=${group.slug}`}>{group.name}</Link></dd></div>
                <div><dt>Slug</dt><dd className="mono">{item.slug}</dd></div>
                <div><dt>Plans</dt><dd className="detail-list__chips">{item.plans.map((plan: Plan) => <Badge key={plan}>{plan}</Badge>)}</dd></div>
                <div><dt>Tags</dt><dd className="detail-list__chips">{item.tags.length ? item.tags.map((tag) => <span key={tag} className={`tag-pill tag-pill--${tag.toLowerCase()}`}>{tagLabel(tag)}</span>) : 'Standard'}</dd></div>
                <div><dt>Status</dt><dd>{item.area ? 'Workspace route available' : 'Catalog preview'}</dd></div>
              </dl>
            </Panel.Body>
          </Panel>

          <Panel>
            <Panel.Header title="What it covers" description="A practical capability map, not a feature claim." />
            <Panel.Body>
              <ul className="capability-list">
                {capabilities.map((capability) => (
                  <li key={capability.title}>
                    <strong>{capability.title}</strong>
                    <span>{capability.description}</span>
                  </li>
                ))}
              </ul>
            </Panel.Body>
          </Panel>
        </div>

        <Panel>
          <Panel.Header title={`Related in ${group.name}`} description="Nearby capabilities in the same feature group." />
          <Panel.Body>
            <div className="related-modules">
              {related.map((entry) => (
                <Link key={entry.slug} className="related-module" to={`/modules/${entry.slug}`}>
                  <strong>{entry.name}</strong>
                  <span>{entry.tags.map(tagLabel).join(' · ') || 'Standard'}</span>
                </Link>
              ))}
            </div>
          </Panel.Body>
        </Panel>
      </>
    </ViewTransition>
  );
}
