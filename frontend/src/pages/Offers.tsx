import { startTransition, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api, formatDate, formatMoney, JsonRecord } from '../api';
import {
  Badge, Button, EmptyState, Field, focusFirstInvalid, PageHeader, Panel, Stat, Status
} from '../components/Ui';

type OfferPage = { content: JsonRecord[]; totalElements: number };
type OfferForm = {
  candidateName: string;
  candidateEmail: string;
  candidatePhone: string;
  offeredCtc: string;
  currency: string;
  joiningDate: string;
  expiresOn: string;
  positionId: string;
  jobProfileId: string;
};
type OfferErrors = Partial<Record<keyof OfferForm, string>>;

const emptyForm: OfferForm = {
  candidateName: '',
  candidateEmail: '',
  candidatePhone: '',
  offeredCtc: '0',
  currency: 'INR',
  joiningDate: '',
  expiresOn: '',
  positionId: '',
  jobProfileId: ''
};

const filters = [
  { value: '', label: 'All offers' },
  { value: 'DRAFT', label: 'Draft' },
  { value: 'PENDING_APPROVAL', label: 'Pending approval' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'SENT', label: 'Sent' },
  { value: 'ACCEPTED', label: 'Accepted' },
  { value: 'CONVERTED', label: 'Converted' },
  { value: 'DECLINED', label: 'Declined' }
];

function today(): string {
  return new Date().toISOString().slice(0, 10);
}

function statusLabel(status: unknown): string {
  const value = String(status || '');
  return value
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
}

export default function Offers() {
  const [searchParams, setSearchParams] = useSearchParams();
  const statusFilter = searchParams.get('status') || '';
  const formRef = useRef<HTMLFormElement>(null);

  const [offers, setOffers] = useState<JsonRecord[]>([]);
  const [total, setTotal] = useState(0);
  const [positions, setPositions] = useState<JsonRecord[]>([]);
  const [jobProfiles, setJobProfiles] = useState<JsonRecord[]>([]);
  const [form, setForm] = useState<OfferForm>({ ...emptyForm });
  const [errors, setErrors] = useState<OfferErrors>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);
  const [busyId, setBusyId] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [offerPage, positionList, profileList] = await Promise.all([
        api<OfferPage>('/api/v1/offers?size=200'),
        api<JsonRecord[]>('/api/v1/positions').catch(() => []),
        api<JsonRecord[]>('/api/v1/job-profiles').catch(() => [])
      ]);
      setOffers(offerPage.content || []);
      setTotal(offerPage.totalElements || 0);
      setPositions(positionList || []);
      setJobProfiles(profileList || []);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load offers. Refresh to try again.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const visibleOffers = useMemo(
    () => statusFilter ? offers.filter((offer) => String(offer.status) === statusFilter) : offers,
    [offers, statusFilter]
  );
  const pendingApproval = offers.filter((offer) => String(offer.status) === 'PENDING_APPROVAL').length;
  const accepted = offers.filter((offer) => ['ACCEPTED', 'CONVERTED'].includes(String(offer.status))).length;

  function update(field: keyof OfferForm, value: string) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  function setStatusFilter(value: string) {
    const next = new URLSearchParams(searchParams);
    if (value) next.set('status', value);
    else next.delete('status');
    startTransition(() => setSearchParams(next, { replace: true }));
  }

  async function create(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const nextErrors: OfferErrors = {};
    if (!form.candidateName.trim()) nextErrors.candidateName = 'Enter the candidate name.';
    if (!form.joiningDate) nextErrors.joiningDate = 'Choose a joining date.';
    if (!form.offeredCtc || Number(form.offeredCtc) <= 0) nextErrors.offeredCtc = 'Enter an offered CTC above zero.';
    if (form.candidateEmail && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.candidateEmail)) {
      nextErrors.candidateEmail = 'Enter a valid email address.';
    }
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      requestAnimationFrame(() => focusFirstInvalid(formRef.current));
      return;
    }

    setBusy(true);
    setError('');
    setNotice('');
    try {
      await api('/api/v1/offers', {
        method: 'POST',
        body: JSON.stringify({
          candidateName: form.candidateName.trim(),
          candidateEmail: form.candidateEmail.trim() || null,
          candidatePhone: form.candidatePhone.trim() || null,
          offeredCtc: Number(form.offeredCtc),
          currency: form.currency || 'INR',
          joiningDate: form.joiningDate,
          expiresOn: form.expiresOn || null,
          positionId: form.positionId || null,
          jobProfileId: form.jobProfileId || null
        })
      });
      setForm({ ...emptyForm, joiningDate: today() });
      setErrors({});
      setNotice('Offer created as a draft. Submit it for approval when ready.');
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to create the offer. Check the details and try again.');
    } finally {
      setBusy(false);
    }
  }

  async function act(id: string, kind: string) {
    setBusyId(id);
    setError('');
    setNotice('');
    try {
      const body = kind === 'approve'
        ? JSON.stringify({ remarks: 'Approved in HRMS Workspace' })
        : kind === 'decline'
          ? JSON.stringify({ reason: 'Declined in HRMS Workspace' })
          : undefined;
      const result = await api<JsonRecord>(`/api/v1/offers/${id}/${kind}`, { method: 'POST', body });
      if (kind === 'convert') {
        setNotice(`Offer converted to onboarding${result.onboardingCaseId ? ' with case ' + String(result.onboardingCaseId).slice(0, 8) : ''}.`);
      } else if (kind === 'send') {
        setNotice('Offer sent. The PDF and e-sign request were queued for delivery.');
      } else {
        setNotice(`Offer ${kind === 'submit' ? 'submitted for approval' : kind === 'approve' ? 'approved' : kind === 'accept' ? 'marked accepted' : 'declined'}.`);
      }
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : `Unable to ${kind} the offer. Try again.`);
    } finally {
      setBusyId('');
    }
  }

  return (
    <>
      <PageHeader
        eyebrow="Hiring"
        title="Offers"
        description="Create, approve, send, and convert candidate offers into onboarding cases."
        meta={`${total} offers in this tenant`}
        actions={<span className="count-chip">{pendingApproval} awaiting approval</span>}
      />

      <Status kind="loading" message={loading ? 'Loading offers…' : undefined} />
      <Status kind="error" message={error} />
      <Status kind="success" message={notice} />

      <div className="stat-grid">
        <Stat label="Total offers" value={total} detail="All time" tone="ink" />
        <Stat label="Pending approval" value={pendingApproval} detail="Needs an approver" tone="amber" />
        <Stat label="Accepted or converted" value={accepted} detail="Ready for onboarding" tone="sage" />
      </div>

      <Panel>
        <Panel.Header title="Create an offer" description="Start a draft and add the candidate, compensation, and role details." />
        <Panel.Body>
          <form ref={formRef} className="form-grid" onSubmit={create} noValidate>
            <Field label="Candidate name" name="candidateName" error={errors.candidateName}>
              <input id="candidateName" name="candidateName" required autoComplete="off" placeholder="Aarav Sharma" value={form.candidateName} onChange={(event) => update('candidateName', event.target.value)} />
            </Field>
            <Field label="Candidate email" name="candidateEmail" error={errors.candidateEmail}>
              <input id="candidateEmail" name="candidateEmail" type="email" autoComplete="off" placeholder="aarav@example.com" value={form.candidateEmail} onChange={(event) => update('candidateEmail', event.target.value)} />
            </Field>
            <Field label="Candidate phone" name="candidatePhone">
              <input id="candidatePhone" name="candidatePhone" autoComplete="off" placeholder="9999999999" value={form.candidatePhone} onChange={(event) => update('candidatePhone', event.target.value)} />
            </Field>
            <Field label="Offered CTC" name="offeredCtc" error={errors.offeredCtc} hint="Annual amount in the selected currency.">
              <input id="offeredCtc" name="offeredCtc" type="number" min="0" step="1000" required autoComplete="off" value={form.offeredCtc} onChange={(event) => update('offeredCtc', event.target.value)} />
            </Field>
            <Field label="Currency" name="currency">
              <select id="currency" name="currency" value={form.currency} onChange={(event) => update('currency', event.target.value)}>
                <option value="INR">INR</option>
                <option value="USD">USD</option>
                <option value="EUR">EUR</option>
              </select>
            </Field>
            <Field label="Joining date" name="joiningDate" error={errors.joiningDate}>
              <input id="joiningDate" name="joiningDate" type="date" required autoComplete="off" value={form.joiningDate} onChange={(event) => update('joiningDate', event.target.value)} />
            </Field>
            <Field label="Expires on" name="expiresOn" hint="Optional deadline for the candidate.">
              <input id="expiresOn" name="expiresOn" type="date" autoComplete="off" value={form.expiresOn} onChange={(event) => update('expiresOn', event.target.value)} />
            </Field>
            <Field label="Position" name="positionId" hint="Optional link to an approved position.">
              <select id="positionId" name="positionId" value={form.positionId} onChange={(event) => update('positionId', event.target.value)}>
                <option value="">No position</option>
                {positions.map((position) => (
                  <option key={position.id} value={position.id}>{position.code} - {position.title}</option>
                ))}
              </select>
            </Field>
            <Field label="Job profile" name="jobProfileId" hint="Optional role profile for the offer.">
              <select id="jobProfileId" name="jobProfileId" value={form.jobProfileId} onChange={(event) => update('jobProfileId', event.target.value)}>
                <option value="">No job profile</option>
                {jobProfiles.map((profile) => (
                  <option key={profile.id} value={profile.id}>{profile.code} - {profile.title}</option>
                ))}
              </select>
            </Field>
            <div className="form-actions">
              <Button variant="primary" type="submit" busy={busy}>{busy ? 'Creating…' : 'Create draft'}</Button>
            </div>
          </form>
        </Panel.Body>
      </Panel>

      <Panel>
        <Panel.Header
          title="Offer pipeline"
          description="Move each offer through approval, delivery, acceptance, and onboarding."
          actions={<span className="count-chip">{visibleOffers.length} shown</span>}
        />
        <Panel.Body className="panel__body--flush">
          <div className="filter-row" role="group" aria-label="Filter offers by status">
            {filters.map((filter) => (
              <button
                key={filter.value}
                type="button"
                className={`filter-chip${statusFilter === filter.value ? ' is-active' : ''}`}
                aria-pressed={statusFilter === filter.value}
                onClick={() => setStatusFilter(filter.value)}
              >
                {filter.label}
              </button>
            ))}
          </div>
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Offers</caption>
              <thead>
                <tr>
                  <th scope="col">Candidate</th>
                  <th scope="col">CTC</th>
                  <th scope="col">Joining</th>
                  <th scope="col">Expires</th>
                  <th scope="col">Status</th>
                  <th scope="col">Actions</th>
                </tr>
              </thead>
              <tbody>
                {visibleOffers.map((offer) => {
                  const id = String(offer.id);
                  const status = String(offer.status || '');
                  return (
                    <tr key={id}>
                      <td>
                        <strong>{offer.candidateName || 'Candidate'}</strong>
                        <span className="table-subtext">{offer.candidateEmail || offer.candidatePhone || 'No contact'}</span>
                      </td>
                      <td className="numeric">{formatMoney(offer.offeredCtc)}</td>
                      <td>{formatDate(offer.joiningDate)}</td>
                      <td>{formatDate(offer.expiresOn)}</td>
                      <td><Badge>{statusLabel(status)}</Badge></td>
                      <td>
                        <div className="row-actions">
                          {status === 'DRAFT' ? (
                            <Button size="small" busy={busyId === id} onClick={() => void act(id, 'submit')}>Submit</Button>
                          ) : null}
                          {status === 'PENDING_APPROVAL' ? (
                            <Button size="small" busy={busyId === id} onClick={() => void act(id, 'approve')}>Approve</Button>
                          ) : null}
                          {status === 'APPROVED' ? (
                            <Button size="small" variant="primary" busy={busyId === id} onClick={() => void act(id, 'send')}>Send</Button>
                          ) : null}
                          {status === 'SENT' ? (
                            <>
                              <Button size="small" busy={busyId === id} onClick={() => void act(id, 'accept')}>Accept</Button>
                              <Button size="small" variant="danger" disabled={busyId === id} onClick={() => void act(id, 'decline')}>Decline</Button>
                            </>
                          ) : null}
                          {status === 'ACCEPTED' ? (
                            <Button size="small" variant="primary" busy={busyId === id} onClick={() => void act(id, 'convert')}>Convert</Button>
                          ) : null}
                          {status === 'CONVERTED' && offer.onboardingCaseId ? (
                            <Link className="button button--secondary button--small" to={`/onboarding?id=${offer.onboardingCaseId}`}>Onboarding</Link>
                          ) : null}
                        </div>
                      </td>
                    </tr>
                  );
                })}
                {!visibleOffers.length ? (
                  <tr><td colSpan={6}><EmptyState title="No offers" description={statusFilter ? 'Try another status filter.' : 'Create an offer to start the hiring pipeline.'} /></td></tr>
                ) : null}
              </tbody>
            </table>
          </div>
        </Panel.Body>
      </Panel>
    </>
  );
}
