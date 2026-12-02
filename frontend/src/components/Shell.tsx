import { startTransition, useEffect, useState, ViewTransition } from 'react';
import type { MouseEvent } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { loadSession, logout } from '../api';
import { Avatar, Button, LogoMark } from './Ui';

const navigation = [
  {
    section: 'Workspace',
    items: [
      { to: '/', label: 'Overview', hint: 'Analytics', end: true },
      { to: '/employees', label: 'Employees', hint: 'Directory', end: false },
      { to: '/offers', label: 'Offers', hint: 'Hiring pipeline', end: false },
      { to: '/leave', label: 'Leave', hint: 'Requests', end: false }
    ]
  },
  {
    section: 'Operations',
    items: [
      { to: '/attendance', label: 'Attendance', hint: 'Check-in & out', end: false },
      { to: '/payroll', label: 'Payroll', hint: 'Runs & payslips', end: false },
      { to: '/onboarding', label: 'Onboarding', hint: 'New joiners', end: false },
      { to: '/ess', label: 'Self Service', hint: 'Employee view', end: false },
      { to: '/employee-tools', label: 'Employee Tools', hint: '9 tools', end: false },
      { to: '/offboarding', label: 'Offboarding', hint: 'Resignations', end: false }
    ]
  },
  {
    section: 'Platform',
    items: [
      { to: '/documents', label: 'Documents', hint: 'Letters & e-sign', end: false },
      { to: '/ai', label: 'AI Assist', hint: 'Agentic AI', end: false },
      { to: '/modules', label: 'All Modules', hint: '180 modules', end: false }
    ]
  }
];

const pageTitles: Record<string, string> = {
  '/': 'Overview',
  '/employees': 'Employees',
  '/offers': 'Offers',
  '/onboarding': 'Onboarding',
  '/documents': 'Documents',
  '/leave': 'Leave',
  '/attendance': 'Attendance',
  '/payroll': 'Payroll',
  '/ess': 'Self Service',
  '/employee-tools': 'Employee Tools',
  '/offboarding': 'Offboarding',
  '/ai': 'AI Assist',
  '/modules': 'All Modules'
};

type AppNavLinkProps = {
  to: string;
  label: string;
  hint?: string;
  end?: boolean;
  onNavigate: () => void;
};

function AppNavLink({ to, label, hint, end, onNavigate }: AppNavLinkProps) {
  const navigate = useNavigate();
  const location = useLocation();

  function handleClick(event: MouseEvent<HTMLAnchorElement>) {
    if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    onNavigate();
    if (location.pathname === to) return;
    startTransition(() => navigate(to));
  }

  return (
    <NavLink
      to={to}
      end={end}
      onClick={handleClick}
      className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}
    >
      <span className="nav-link__label">{label}</span>
      {hint ? <span className="nav-link__hint">{hint}</span> : null}
    </NavLink>
  );
}

export default function Shell() {
  const navigate = useNavigate();
  const location = useLocation();
  const session = loadSession();
  const [navOpen, setNavOpen] = useState(false);

  useEffect(() => {
    setNavOpen(false);
  }, [location.pathname]);

  async function signOut() {
    await logout();
    navigate('/login', { replace: true });
  }

  const roles = session?.roles?.map((role) => role.replace('ROLE_', '')).join(' · ') || 'Authenticated';

  return (
    <div className="app-shell" data-nav-open={navOpen}>
      <a className="skip-link" href="#main-content">Skip to content</a>
      <aside className="app-sidebar" id="app-navigation" aria-label="Primary navigation">
        <div className="app-brand">
          <ViewTransition name="brand-mark" share="morph" default="none">
            <LogoMark />
          </ViewTransition>
          <div>
            <p className="app-brand__name">HRMS Workspace</p>
            <p className="app-brand__caption">People operations</p>
          </div>
        </div>

        <nav className="app-nav">
          {navigation.map((group) => (
            <div className="nav-group" key={group.section}>
              <p className="nav-group__title">{group.section}</p>
              {group.items.map((item) => (
                <AppNavLink key={item.to} {...item} onNavigate={() => setNavOpen(false)} />
              ))}
            </div>
          ))}
        </nav>

        <div className="app-sidebar__footer">
          <p className="tenant-chip"><span>Tenant</span><strong>{session?.tenantId || 'DEFAULT'}</strong></p>
          <Button variant="quiet" onClick={() => { void signOut(); }}>Sign out</Button>
        </div>
      </aside>

      <div className="app-main">
        <header className="app-topbar">
          <div className="app-topbar__left">
            <button
              className="menu-button"
              type="button"
              aria-label={navOpen ? 'Close navigation' : 'Open navigation'}
              aria-expanded={navOpen}
              aria-controls="app-navigation"
              onClick={() => setNavOpen((open) => !open)}
            >
              <span aria-hidden="true">{navOpen ? '×' : '≡'}</span>
            </button>
            <div>
              <p className="app-topbar__eyebrow">Workspace</p>
              <p className="app-topbar__title">{pageTitles[location.pathname] || (location.pathname.startsWith('/modules/') ? 'Module Detail' : 'HRMS')}</p>
            </div>
          </div>
          <div className="app-topbar__user">
            <Avatar value={session?.fullName || session?.username || 'User'} />
            <div>
              <strong>{session?.fullName || session?.username || 'User'}</strong>
              <span>{roles}</span>
            </div>
          </div>
        </header>
        <main className="app-content" id="main-content" tabIndex={-1}>
          <Outlet />
        </main>
      </div>
      {navOpen ? <button className="nav-scrim" type="button" aria-label="Close navigation" onClick={() => setNavOpen(false)} /> : null}
    </div>
  );
}
