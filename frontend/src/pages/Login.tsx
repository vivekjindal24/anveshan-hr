import { ViewTransition } from 'react';
import { Navigate, useSearchParams } from 'react-router-dom';
import { loadSession, loginUrl } from '../api';
import { LogoMark, Status } from '../components/Ui';

export default function Login() {
  const [params] = useSearchParams();
  const authError = params.get('authError') || params.get('error');

  if (loadSession()) {
    return <Navigate to="/" replace />;
  }

  return (
    <div className="login-page">
      <section className="login-story" aria-label="About HRMS Workspace">
        <ViewTransition name="brand-mark" share="morph" default="none">
          <LogoMark size="large" />
        </ViewTransition>
        <p className="login-story__eyebrow">People operations, clarified</p>
        <h1>One workspace for the whole employee lifecycle.</h1>
        <p className="login-story__copy">Manage records, leave, attendance, payroll, and service requests from a single operating view.</p>
        <div className="login-story__facts">
          <div><strong>21</strong><span>REST modules</span></div>
          <div><strong>18</strong><span>Live API surfaces</span></div>
          <div><strong>1</strong><span>Unified tenant</span></div>
        </div>
      </section>

      <section className="login-panel" aria-label="Sign in">
        <div className="login-panel__inner">
          <p className="login-panel__eyebrow">Welcome back</p>
          <h2>Sign in to your workspace</h2>
          <p className="login-panel__description">Use your company account. You will be redirected to the secure sign-in service.</p>
          <Status
            kind="error"
            message={authError ? 'Sign in could not be completed.' : undefined}
            detail={authError ? 'Check your account status or contact your administrator. If your access was removed, you will need to be re-enabled.' : undefined}
          />
          <a className="button button--primary button--medium" href={loginUrl()}>
            <span>Continue with secure sign-in</span>
          </a>
          <p className="login-panel__description">Accounts are managed by your HR administrator. This application never stores your password.</p>
        </div>
      </section>
    </div>
  );
}
