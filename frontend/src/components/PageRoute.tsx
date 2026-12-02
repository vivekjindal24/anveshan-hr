import { Suspense, ViewTransition } from 'react';
import type { ReactNode } from 'react';

function PageSkeleton() {
  return (
    <div className="page-skeleton" aria-busy="true" aria-label="Loading page">
      <div className="page-skeleton__title" />
      <div className="page-skeleton__grid">
        <span />
        <span />
        <span />
        <span />
      </div>
      <div className="page-skeleton__panel" />
    </div>
  );
}

export default function PageRoute({ children }: { children: ReactNode }) {
  return (
    <ViewTransition enter="page-enter" exit="page-exit" default="none">
      <Suspense fallback={<ViewTransition exit="skeleton-exit" default="none"><PageSkeleton /></ViewTransition>}>
        <ViewTransition enter="content-enter" default="none">{children}</ViewTransition>
      </Suspense>
    </ViewTransition>
  );
}
