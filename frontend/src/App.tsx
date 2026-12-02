import { lazy, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import PageRoute from './components/PageRoute';
import Shell from './components/Shell';
import Login from './pages/Login';
import { bootstrapSession, loadSession } from './api';

const Dashboard = lazy(() => import('./pages/Dashboard'));
const Employees = lazy(() => import('./pages/Employees'));
const Offers = lazy(() => import('./pages/Offers'));
const Onboarding = lazy(() => import('./pages/Onboarding'));
const Documents = lazy(() => import('./pages/Documents'));
const SignDocument = lazy(() => import('./pages/SignDocument'));
const Leave = lazy(() => import('./pages/Leave'));
const Attendance = lazy(() => import('./pages/Attendance'));
const Payroll = lazy(() => import('./pages/Payroll'));
const Ess = lazy(() => import('./pages/Ess'));
const EmployeeTools = lazy(() => import('./pages/EmployeeTools'));
const Offboarding = lazy(() => import('./pages/Offboarding'));
const AiAssist = lazy(() => import('./pages/AiAssist'));
const Modules = lazy(() => import('./pages/Modules'));
const ModuleDetail = lazy(() => import('./pages/ModuleDetail'));

function Protected({ children }: { children: ReactNode }) {
  return loadSession() ? children : <Navigate to="/login" replace />;
}

export default function App() {
  const [ready, setReady] = useState(false);

  useEffect(() => {
    bootstrapSession()
      .catch(() => null)
      .finally(() => setReady(true));
  }, []);

  if (!ready) {
    return <div className="boot-screen" role="status">Loading workspace…</div>;
  }

  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/sign/:token" element={<SignDocument />} />
        <Route
          path="/"
          element={
            <Protected>
              <Shell />
            </Protected>
          }
        >
          <Route index element={<PageRoute><Dashboard /></PageRoute>} />
          <Route path="employees" element={<PageRoute><Employees /></PageRoute>} />
          <Route path="offers" element={<PageRoute><Offers /></PageRoute>} />
          <Route path="onboarding" element={<PageRoute><Onboarding /></PageRoute>} />
          <Route path="documents" element={<PageRoute><Documents /></PageRoute>} />
          <Route path="leave" element={<PageRoute><Leave /></PageRoute>} />
          <Route path="attendance" element={<PageRoute><Attendance /></PageRoute>} />
          <Route path="payroll" element={<PageRoute><Payroll /></PageRoute>} />
          <Route path="ess" element={<PageRoute><Ess /></PageRoute>} />
          <Route path="employee-tools" element={<PageRoute><EmployeeTools /></PageRoute>} />
          <Route path="offboarding" element={<PageRoute><Offboarding /></PageRoute>} />
          <Route path="ai" element={<PageRoute><AiAssist /></PageRoute>} />
          <Route path="modules" element={<PageRoute><Modules /></PageRoute>} />
          <Route path="modules/:slug" element={<PageRoute><ModuleDetail /></PageRoute>} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
