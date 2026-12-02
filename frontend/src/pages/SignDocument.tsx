import { useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { useParams } from 'react-router-dom';
import { formatDateTime } from '../api';
import { Badge, Button, Field, LogoMark, Status } from '../components/Ui';

type SignInfo = {
  envelopeId?: string;
  status?: string;
  recipientName?: string;
  documentType?: string;
  documentName?: string;
  consentText?: string;
  requiresOtp?: boolean;
  otpExpiresAt?: string | null;
};

type SignResult = {
  envelopeId?: string;
  status?: string;
  signedAt?: string | null;
  documentId?: string;
};

const API_BASE = import.meta.env.VITE_API_BASE || '';

async function publicRequest<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set('Accept', 'application/json');
  if (init.body) headers.set('Content-Type', 'application/json');
  const response = await fetch(`${API_BASE}${path}`, { ...init, headers, credentials: 'include' });
  const text = await response.text();
  let payload: any = null;
  if (text) {
    try {
      payload = JSON.parse(text);
    } catch {
      payload = text;
    }
  }
  if (!response.ok) {
    const detail = typeof payload === 'string' ? payload : payload?.message || payload?.error;
    throw new Error(detail || `Request failed with status ${response.status}.`);
  }
  return payload as T;
}

export default function SignDocument() {
  const { token = '' } = useParams();
  const [info, setInfo] = useState<SignInfo | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [otp, setOtp] = useState('');
  const [consent, setConsent] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState<SignResult | null>(null);
  const formRef = useRef<HTMLFormElement>(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    publicRequest<SignInfo>(`/api/v1/public/esign/${encodeURIComponent(token)}`)
      .then((payload) => {
        if (active) {
          setInfo(payload);
          setLoadError(null);
        }
      })
      .catch((error: Error) => {
        if (active) setLoadError(error.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [token]);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!otp.trim()) {
      setFormError('Enter the one-time password from your email.');
      formRef.current?.querySelector<HTMLInputElement>('#otp')?.focus();
      return;
    }
    if (!consent) {
      setFormError('Review and accept the consent statement to sign.');
      formRef.current?.querySelector<HTMLInputElement>('#consent')?.focus();
      return;
    }
    setBusy(true);
    setFormError(null);
    try {
      const signed = await publicRequest<SignResult>(`/api/v1/public/esign/${encodeURIComponent(token)}/sign`, {
        method: 'POST',
        body: JSON.stringify({ otp: otp.trim(), consent: true })
      });
      setResult(signed);
      setInfo((current) => ({ ...current, status: signed.status || 'SIGNED' }));
    } catch (error) {
      setFormError((error as Error).message);
    } finally {
      setBusy(false);
    }
  }

  const signed = result !== null || info?.status === 'SIGNED';
  const awaitingSignature = Boolean(info?.requiresOtp);

  return (
    <main className="sign-page">
      <section className="sign-card" aria-labelledby="sign-title">
        <div className="sign-card__brand">
          <LogoMark />
          <div>
            <p className="sign-card__eyebrow">Secure document signing</p>
            <span className="sign-card__product">HRMS Workspace</span>
          </div>
        </div>

        {loading ? (
          <Status kind="loading" message="Loading secure signing link…" />
        ) : loadError ? (
          <>
            <h1 id="sign-title">This link cannot be opened</h1>
            <Status
              kind="error"
              message="The signing link is invalid or has expired."
              detail="Ask the sender to resend the document. Signing links expire after seven days."
            />
            <p className="sign-card__footnote">{loadError}</p>
          </>
        ) : info ? (
          <>
            <h1 id="sign-title">{signed ? 'Document signed' : 'Review and sign'}</h1>
            <p className="sign-card__copy">
              {signed
                ? 'Thank you. Your electronic signature has been recorded and the sender has been notified.'
                : `Hello ${info.recipientName || 'there'}, review the document below and confirm your signature with the one-time password sent to your email.`}
            </p>

            <dl className="sign-summary">
              <div>
                <dt>Document</dt>
                <dd>{info.documentName || info.documentType || 'Document'}</dd>
              </div>
              <div>
                <dt>Type</dt>
                <dd>{info.documentType || 'Document'}</dd>
              </div>
              <div>
                <dt>Recipient</dt>
                <dd>{info.recipientName || '-'}</dd>
              </div>
              <div>
                <dt>Status</dt>
                <dd><Badge>{signed ? 'SIGNED' : info.status || 'PENDING'}</Badge></dd>
              </div>
              {signed && result?.signedAt ? (
                <div>
                  <dt>Signed at</dt>
                  <dd>{formatDateTime(result.signedAt)}</dd>
                </div>
              ) : null}
            </dl>

            {signed ? (
              <Status
                kind="success"
                message="Signature recorded"
                detail="A copy of the signed document is available to the sender from the HRMS documents workspace."
              />
            ) : awaitingSignature ? (
              <form ref={formRef} className="sign-form" onSubmit={submit} noValidate>
                <Status kind="error" message={formError || undefined} />
                <Field
                  label="One-time password"
                  name="otp"
                  hint={info.otpExpiresAt
                    ? `The password expires ${formatDateTime(info.otpExpiresAt)}.`
                    : 'Check the email that delivered this link.'}
                >
                  <input
                    id="otp"
                    name="otp"
                    type="text"
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    maxLength={12}
                    value={otp}
                    aria-invalid={formError ? true : undefined}
                    onChange={(event) => {
                      setOtp(event.target.value.replace(/\s+/g, ''));
                      setFormError(null);
                    }}
                  />
                </Field>

                <label className="sign-consent" htmlFor="consent">
                  <input
                    id="consent"
                    name="consent"
                    type="checkbox"
                    checked={consent}
                    onChange={(event) => {
                      setConsent(event.target.checked);
                      setFormError(null);
                    }}
                  />
                  <span>{info.consentText || 'I agree that this electronic signature is legally binding.'}</span>
                </label>

                <Button type="submit" variant="primary" busy={busy} className="sign-submit">
                  Sign document
                </Button>
              </form>
            ) : (
              <Status
                kind="info"
                message={`This envelope is ${String(info.status || 'unavailable').toLowerCase()}`}
                detail="Contact the sender if you still need to sign this document."
              />
            )}

            <p className="sign-card__footnote">
              This page uses a single-use secure link. Do not forward the link or share your one-time password.
            </p>
          </>
        ) : null}
      </section>
    </main>
  );
}
