import { cloneElement, isValidElement, useEffect, useRef } from 'react';
import type { ButtonHTMLAttributes, ReactElement, ReactNode, Ref } from 'react';
import type { JsonRecord } from '../api';

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'primary' | 'secondary' | 'danger' | 'quiet';
  size?: 'small' | 'medium';
  busy?: boolean;
  ref?: Ref<HTMLButtonElement>;
};

export function Button({
  variant = 'secondary',
  size = 'medium',
  busy = false,
  className = '',
  disabled,
  children,
  ref,
  ...props
}: ButtonProps) {
  const classes = ['button', `button--${variant}`, `button--${size}`, busy ? 'is-busy' : '', className]
    .filter(Boolean)
    .join(' ');
  return (
    <button ref={ref} className={classes} disabled={disabled || busy} {...props}>
      {busy ? <span className="spinner" aria-hidden="true" /> : null}
      <span>{children}</span>
    </button>
  );
}

type FieldProps = {
  label: string;
  name: string;
  hint?: string;
  error?: string;
  className?: string;
  children: ReactNode;
};

export function Field({ label, name, hint, error, className = '', children }: FieldProps) {
  const child = isValidElement(children) ? (children as ReactElement<any>) : null;
  const existingDescribedBy = child?.props?.['aria-describedby'];
  const describedBy = [existingDescribedBy, hint ? `${name}-hint` : null, error ? `${name}-error` : null]
    .filter(Boolean)
    .join(' ') || undefined;
  const control = child
    ? cloneElement(child, {
        'aria-describedby': describedBy,
        'aria-invalid': error ? true : undefined
      })
    : children;

  return (
    <div className={`field ${className}`.trim()}>
      <label className="field__label" htmlFor={name}>{label}</label>
      {control}
      {hint ? <span className="field__hint" id={`${name}-hint`}>{hint}</span> : null}
      {error ? <span className="field__error" id={`${name}-error`}>{error}</span> : null}
    </div>
  );
}

export function focusFirstInvalid(form: HTMLFormElement | null): void {
  if (!form) return;
  const control = form.querySelector<HTMLElement>('[aria-invalid="true"], :invalid');
  control?.focus();
}

type StatusProps = {
  kind?: 'info' | 'loading' | 'success' | 'error';
  message?: string;
  detail?: string;
};

export function Status({ kind = 'info', message, detail }: StatusProps) {
  if (!message) return null;
  return (
    <div className={`status status--${kind}`} role={kind === 'error' ? 'alert' : 'status'} aria-live="polite">
      <span className="status__mark" aria-hidden="true" />
      <div className="status__copy">
        {message ? <strong>{message}</strong> : null}
        {detail ? <span>{detail}</span> : null}
      </div>
    </div>
  );
}

type PageHeaderProps = {
  eyebrow?: string;
  title: string;
  description?: string;
  meta?: string;
  actions?: ReactNode;
};

export function PageHeader({ eyebrow, title, description, meta, actions }: PageHeaderProps) {
  return (
    <header className="page-header">
      <div className="page-header__copy">
        {eyebrow ? <p className="page-header__eyebrow">{eyebrow}</p> : null}
        <h1>{title}</h1>
        {description ? <p className="page-header__description">{description}</p> : null}
        {meta ? <p className="page-header__meta">{meta}</p> : null}
      </div>
      {actions ? <div className="page-header__actions">{actions}</div> : null}
    </header>
  );
}

function PanelFrame({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <section className={`panel ${className}`.trim()}>{children}</section>;
}

function PanelHeader({ title, description, actions }: { title: string; description?: string; actions?: ReactNode }) {
  return (
    <div className="panel__header">
      <div>
        <h2>{title}</h2>
        {description ? <p>{description}</p> : null}
      </div>
      {actions ? <div className="panel__actions">{actions}</div> : null}
    </div>
  );
}

function PanelBody({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <div className={`panel__body ${className}`.trim()}>{children}</div>;
}

function PanelFooter({ children }: { children: ReactNode }) {
  return <div className="panel__footer">{children}</div>;
}

export const Panel = Object.assign(PanelFrame, {
  Header: PanelHeader,
  Body: PanelBody,
  Footer: PanelFooter
});

type StatProps = {
  label: string;
  value: ReactNode;
  detail?: string;
  tone?: 'sage' | 'amber' | 'blue' | 'ink' | 'coral';
};

export function Stat({ label, value, detail, tone = 'sage' }: StatProps) {
  return (
    <article className={`stat stat--${tone}`}>
      <p className="stat__label">{label}</p>
      <p className="stat__value">{value}</p>
      {detail ? <p className="stat__detail">{detail}</p> : null}
    </article>
  );
}

export function Badge({ children, tone = 'neutral' }: { children: ReactNode; tone?: string }) {
  const normalized = String(children || '').toLowerCase().replace(/\s+/g, '_');
  const known = ['active', 'approved', 'present', 'pending', 'rejected', 'cancelled', 'inactive', 'completed', 'draft', 'processed']
    .includes(normalized)
    ? normalized
    : 'neutral';
  return <span className={`badge badge--${known}`}>{children}</span>;
}

export function EmptyState({ title, description }: { title: string; description?: string }) {
  return (
    <div className="empty-state">
      <span className="empty-state__mark" aria-hidden="true">—</span>
      <strong>{title}</strong>
      {description ? <span>{description}</span> : null}
    </div>
  );
}

export function MetricBars({ data, tone = 'sage' }: { data: JsonRecord; tone?: string }) {
  const entries = Object.entries(data).sort((a, b) => Number(b[1] || 0) - Number(a[1] || 0));
  if (!entries.length) return <EmptyState title="No data yet" description="Metrics appear after records are added." />;
  const max = entries.reduce((largest, [, value]) => Math.max(largest, Number(value) || 0), 1);
  return (
    <div className="metric-bars">
      {entries.map(([label, value]) => {
        const amount = Number(value) || 0;
        return (
          <div className="metric-bar" key={label}>
            <span className="metric-bar__label" title={label.split('_').join(' ')}>{label.split('_').join(' ')}</span>
            <span className="metric-bar__track">
              <span className={`metric-bar__fill metric-bar__fill--${tone}`} style={{ inlineSize: `${(amount / max) * 100}%` }} />
            </span>
            <span className="metric-bar__value">{String(value)}</span>
          </div>
        );
      })}
    </div>
  );
}

export function LogoMark({ size = 'small' }: { size?: 'small' | 'large' }) {
  return <span className={`logo-mark logo-mark--${size}`} aria-hidden="true">H</span>;
}

export function Avatar({ value, size = 'small' }: { value: string; size?: 'small' | 'large' }) {
  return <span className={`avatar avatar--${size}`} aria-hidden="true">{value.slice(0, 1).toUpperCase() || 'U'}</span>;
}

type ConfirmDialogProps = {
  open: boolean;
  title: string;
  description: string;
  confirmLabel: string;
  onConfirm: () => void;
  onCancel: () => void;
};

export function ConfirmDialog({ open, title, description, confirmLabel, onConfirm, onCancel }: ConfirmDialogProps) {
  const dialogRef = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;
    if (open && !dialog.open) dialog.showModal();
    if (!open && dialog.open) dialog.close();
  }, [open]);

  return (
    <dialog
      ref={dialogRef}
      className="confirm-dialog"
      aria-labelledby="confirm-dialog-title"
      aria-describedby="confirm-dialog-description"
      onCancel={(event) => {
        event.preventDefault();
        onCancel();
      }}
    >
      <div className="confirm-dialog__body">
        <p className="confirm-dialog__eyebrow">Confirm action</p>
        <h2 id="confirm-dialog-title">{title}</h2>
        <p id="confirm-dialog-description">{description}</p>
        <div className="confirm-dialog__actions">
          <Button onClick={onCancel}>Cancel</Button>
          <Button variant="danger" onClick={onConfirm}>{confirmLabel}</Button>
        </div>
      </div>
    </dialog>
  );
}
