import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { api, formatDate, formatDateTime, JsonRecord } from '../api';
import {
  Badge, Button, EmptyState, Field, focusFirstInvalid, PageHeader, Panel, Stat, Status
} from '../components/Ui';

type Page = { content: JsonRecord[]; totalElements: number };

type GenerateForm = {
  templateId: string;
  documentType: string;
  employeeId: string;
  offerId: string;
};
type GenerateErrors = Partial<Record<keyof GenerateForm, string>>;

type SignForm = {
  documentId: string;
  recipientName: string;
  recipientEmail: string;
};
type SignErrors = Partial<Record<keyof SignForm, string>>;

const emptyGenerate: GenerateForm = { templateId: '', documentType: '', employeeId: '', offerId: '' };
const emptySign: SignForm = { documentId: '', recipientName: '', recipientEmail: '' };

function statusLabel(status: unknown): string {
  const value = String(status || '');
  return value
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
}

export default function Documents() {
  const generateRef = useRef<HTMLFormElement>(null);
  const signRef = useRef<HTMLFormElement>(null);

  const [templates, setTemplates] = useState<JsonRecord[]>([]);
  const [documents, setDocuments] = useState<JsonRecord[]>([]);
  const [total, setTotal] = useState(0);
  const [employees, setEmployees] = useState<JsonRecord[]>([]);
  const [offers, setOffers] = useState<JsonRecord[]>([]);
  const [generate, setGenerate] = useState<GenerateForm>({ ...emptyGenerate });
  const [sign, setSign] = useState<SignForm>({ ...emptySign });
  const [generateErrors, setGenerateErrors] = useState<GenerateErrors>({});
  const [signErrors, setSignErrors] = useState<SignErrors>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busyGenerate, setBusyGenerate] = useState(false);
  const [busySign, setBusySign] = useState(false);
  const [busyTemplate, setBusyTemplate] = useState('');
  const [busyDownload, setBusyDownload] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [templateList, documentPage, employeePage, offerPage] = await Promise.all([
        api<JsonRecord[]>('/api/v1/document-templates'),
        api<Page>('/api/v1/documents?size=200'),
        api<Page>('/api/v1/employees?size=200').catch(() => ({ content: [], totalElements: 0 })),
        api<Page>('/api/v1/offers?size=200').catch(() => ({ content: [], totalElements: 0 }))
      ]);
      setTemplates(templateList || []);
      setDocuments(documentPage.content || []);
      setTotal(documentPage.totalElements || 0);
      setEmployees(employeePage.content || []);
      setOffers(offerPage.content || []);
      setGenerate((current) => ({
        ...current,
        templateId: current.templateId || String(templateList?.find((item) => item.status === 'PUBLISHED')?.id || '')
      }));
      setSign((current) => ({
        ...current,
        documentId: current.documentId || String(documentPage.content?.[0]?.id || '')
      }));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load documents. Refresh to try again.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const employeesById = useMemo(
    () => new Map(employees.map((employee) => [String(employee.id), employee])),
    [employees]
  );
  const offersById = useMemo(
    () => new Map(offers.map((offer) => [String(offer.id), offer])),
    [offers]
  );
  const publishedTemplates = templates.filter((template) => String(template.status) === 'PUBLISHED');
  const signedDocuments = documents.filter((document) => ['GENERATED', 'SIGNED'].includes(String(document.status)));

  function updateGenerate(field: keyof GenerateForm, value: string) {
    setGenerate((current) => ({ ...current, [field]: value }));
  }

  function updateSign(field: keyof SignForm, value: string) {
    setSign((current) => ({ ...current, [field]: value }));
  }

  function employeeLabel(employeeId: unknown): string {
    const employee = employeesById.get(String(employeeId || ''));
    const name = `${String(employee?.firstName || '')} ${String(employee?.lastName || '')}`.trim();
    return name || String(employee?.employeeCode || '') || (employeeId ? `Employee ${String(employeeId).slice(0, 8)}` : '—');
  }

  function offerLabel(offerId: unknown): string {
    const offer = offersById.get(String(offerId || ''));
    return String(offer?.candidateName || (offerId ? `Offer ${String(offerId).slice(0, 8)}` : '—'));
  }

  async function generateDocument(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const nextErrors: GenerateErrors = {};
    if (!generate.templateId) nextErrors.templateId = 'Select a template.';
    if (!generate.employeeId && !generate.offerId) nextErrors.employeeId = 'Choose an employee or an offer.';
    setGenerateErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      requestAnimationFrame(() => focusFirstInvalid(generateRef.current));
      return;
    }

    setBusyGenerate(true);
    setError('');
    setNotice('');
    try {
      const created = await api<JsonRecord>('/api/v1/documents/generate', {
        method: 'POST',
        body: JSON.stringify({
          templateId: generate.templateId,
          documentType: generate.documentType.trim() || null,
          employeeId: generate.employeeId || null,
          offerId: generate.offerId || null
        })
      });
      setGenerate((current) => ({ ...current, documentType: '' }));
      setGenerateErrors({});
      setSign((current) => ({ ...current, documentId: String(created.id) }));
      setNotice('Document generated and stored. Download or request a signature below.');
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to generate the document. Check the template and try again.');
    } finally {
      setBusyGenerate(false);
    }
  }

  async function download(id: string) {
    setBusyDownload(id);
    setError('');
    setNotice('');
    try {
      const result = await api<{ url: string }>(`/api/v1/documents/${id}/download`);
      window.location.assign(result.url);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to create a download link. Try again.');
    } finally {
      setBusyDownload('');
    }
  }

  async function publishTemplate(id: string) {
    setBusyTemplate(id);
    setError('');
    setNotice('');
    try {
      await api(`/api/v1/document-templates/${id}/publish`, { method: 'POST' });
      setNotice('Template published. New documents can use this version.');
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to publish the template. Try again.');
    } finally {
      setBusyTemplate('');
    }
  }

  async function requestSignature(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const nextErrors: SignErrors = {};
    if (!sign.documentId) nextErrors.documentId = 'Select a document.';
    if (!sign.recipientName.trim()) nextErrors.recipientName = 'Enter the recipient name.';
    if (!sign.recipientEmail.trim()) nextErrors.recipientEmail = 'Enter the recipient email.';
    if (sign.recipientEmail && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(sign.recipientEmail)) {
      nextErrors.recipientEmail = 'Enter a valid email address.';
    }
    setSignErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      requestAnimationFrame(() => focusFirstInvalid(signRef.current));
      return;
    }

    setBusySign(true);
    setError('');
    setNotice('');
    try {
      const envelope = await api<JsonRecord>('/api/v1/esign/envelopes', {
        method: 'POST',
        body: JSON.stringify({
          documentId: sign.documentId,
          recipientName: sign.recipientName.trim(),
          recipientEmail: sign.recipientEmail.trim()
        })
      });
      await api(`/api/v1/esign/envelopes/${envelope.id}/send`, { method: 'POST' });
      setSign((current) => ({ ...current, recipientName: '', recipientEmail: '' }));
      setSignErrors({});
      setNotice('Signature request sent. The recipient receives a signing link and one-time password by email.');
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to send the signature request. Try again.');
    } finally {
      setBusySign(false);
    }
  }

  return (
    <>
      <PageHeader
        eyebrow="Records"
        title="Documents"
        description="Generate letters, download signed PDFs, verify documents, and request e-signatures."
        meta={`${total} documents in this tenant`}
        actions={<span className="count-chip">{publishedTemplates.length} published templates</span>}
      />

      <Status kind="loading" message={loading ? 'Loading documents…' : undefined} />
      <Status kind="error" message={error} />
      <Status kind="success" message={notice} />

      <div className="stat-grid">
        <Stat label="Documents" value={total} detail="Generated files" tone="ink" />
        <Stat label="Signed" value={documents.filter((document) => String(document.status) === 'SIGNED').length} detail="E-sign completed" tone="sage" />
        <Stat label="Templates" value={templates.length} detail={`${publishedTemplates.length} published`} tone="blue" />
      </div>

      <Panel>
        <Panel.Header title="Generate a document" description="Use a published template and bind it to an employee or an offer." />
        <Panel.Body>
          <form ref={generateRef} className="form-grid" onSubmit={generateDocument} noValidate>
            <Field label="Template" name="templateId" error={generateErrors.templateId}>
              <select id="templateId" name="templateId" required value={generate.templateId} onChange={(event) => updateGenerate('templateId', event.target.value)}>
                <option value="">Select template</option>
                {publishedTemplates.map((template) => (
                  <option key={template.id} value={template.id}>{template.name} (v{template.version})</option>
                ))}
              </select>
            </Field>
            <Field label="Document type" name="documentType" hint="Optional label; defaults to the template key.">
              <input id="documentType" name="documentType" autoComplete="off" placeholder="OFFER_LETTER" value={generate.documentType} onChange={(event) => updateGenerate('documentType', event.target.value)} />
            </Field>
            <Field label="Employee" name="employeeId" error={generateErrors.employeeId}>
              <select id="employeeId" name="employeeId" value={generate.employeeId} onChange={(event) => updateGenerate('employeeId', event.target.value)}>
                <option value="">No employee</option>
                {employees.map((employee) => (
                  <option key={employee.id} value={employee.id}>{employee.employeeCode} - {employee.firstName} {employee.lastName}</option>
                ))}
              </select>
            </Field>
            <Field label="Offer" name="offerId">
              <select id="offerId" name="offerId" value={generate.offerId} onChange={(event) => updateGenerate('offerId', event.target.value)}>
                <option value="">No offer</option>
                {offers.map((offer) => (
                  <option key={offer.id} value={offer.id}>{offer.candidateName} - {offer.status}</option>
                ))}
              </select>
            </Field>
            <div className="form-actions">
              <Button variant="primary" type="submit" busy={busyGenerate}>{busyGenerate ? 'Generating…' : 'Generate PDF'}</Button>
            </div>
          </form>
        </Panel.Body>
      </Panel>

      <Panel>
        <Panel.Header
          title="Document library"
          description="Open a signed download link or verify a document using its public token."
          actions={<span className="count-chip">{documents.length} shown</span>}
        />
        <Panel.Body className="panel__body--flush">
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Documents</caption>
              <thead>
                <tr>
                  <th scope="col">Type</th>
                  <th scope="col">Employee</th>
                  <th scope="col">Offer</th>
                  <th scope="col">Status</th>
                  <th scope="col">Issued</th>
                  <th scope="col">Signed</th>
                  <th scope="col">Actions</th>
                </tr>
              </thead>
              <tbody>
                {documents.map((document) => {
                  const id = String(document.id);
                  return (
                    <tr key={id}>
                      <td>
                        <strong>{statusLabel(document.documentType)}</strong>
                        <span className="table-subtext">{document.originalName || 'PDF'}</span>
                      </td>
                      <td>{employeeLabel(document.employeeId)}</td>
                      <td>{offerLabel(document.offerId)}</td>
                      <td><Badge>{statusLabel(document.status)}</Badge></td>
                      <td>{formatDate(document.issuedOn)}</td>
                      <td>{formatDateTime(document.signedAt)}</td>
                      <td>
                        <div className="row-actions">
                          <Button size="small" busy={busyDownload === id} onClick={() => void download(id)}>Download</Button>
                          {document.verificationUrl ? (
                            <a className="button button--quiet button--small" href={String(document.verificationUrl)} target="_blank" rel="noreferrer">Verify</a>
                          ) : null}
                        </div>
                      </td>
                    </tr>
                  );
                })}
                {!documents.length ? (
                  <tr><td colSpan={7}><EmptyState title="No documents" description="Generate a document from a published template." /></td></tr>
                ) : null}
              </tbody>
            </table>
          </div>
        </Panel.Body>
      </Panel>

      <Panel>
        <Panel.Header title="Request an e-signature" description="Send a generated document to a recipient with a one-time password." />
        <Panel.Body>
          <form ref={signRef} className="form-grid" onSubmit={requestSignature} noValidate>
            <Field label="Document" name="documentId" error={signErrors.documentId}>
              <select id="documentId" name="documentId" required value={sign.documentId} onChange={(event) => updateSign('documentId', event.target.value)}>
                <option value="">Select document</option>
                {signedDocuments.map((document) => (
                  <option key={document.id} value={document.id}>{statusLabel(document.documentType)} · {document.originalName || String(document.id).slice(0, 8)}</option>
                ))}
              </select>
            </Field>
            <Field label="Recipient name" name="recipientName" error={signErrors.recipientName}>
              <input id="recipientName" name="recipientName" autoComplete="off" placeholder="Aarav Sharma" value={sign.recipientName} onChange={(event) => updateSign('recipientName', event.target.value)} />
            </Field>
            <Field label="Recipient email" name="recipientEmail" error={signErrors.recipientEmail}>
              <input id="recipientEmail" name="recipientEmail" type="email" autoComplete="off" placeholder="aarav@example.com" value={sign.recipientEmail} onChange={(event) => updateSign('recipientEmail', event.target.value)} />
            </Field>
            <div className="form-actions">
              <Button variant="primary" type="submit" busy={busySign}>{busySign ? 'Sending…' : 'Send for signature'}</Button>
            </div>
          </form>
        </Panel.Body>
      </Panel>

      <Panel>
        <Panel.Header title="Templates" description="Publish a draft to make it available for generation." />
        <Panel.Body className="panel__body--flush">
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Document templates</caption>
              <thead>
                <tr>
                  <th scope="col">Key</th>
                  <th scope="col">Name</th>
                  <th scope="col">Version</th>
                  <th scope="col">Status</th>
                  <th scope="col">Effective from</th>
                  <th scope="col"><span className="sr-only">Actions</span></th>
                </tr>
              </thead>
              <tbody>
                {templates.map((template) => {
                  const id = String(template.id);
                  return (
                    <tr key={id}>
                      <td className="mono">{template.templateKey}</td>
                      <td><strong>{template.name}</strong></td>
                      <td className="numeric">v{template.version}</td>
                      <td><Badge>{statusLabel(template.status)}</Badge></td>
                      <td>{formatDate(template.effectiveFrom)}</td>
                      <td>
                        <div className="row-actions">
                          {String(template.status) === 'DRAFT' ? (
                            <Button size="small" busy={busyTemplate === id} onClick={() => void publishTemplate(id)}>Publish</Button>
                          ) : null}
                        </div>
                      </td>
                    </tr>
                  );
                })}
                {!templates.length ? (
                  <tr><td colSpan={6}><EmptyState title="No templates" description="Templates appear here after they are created." /></td></tr>
                ) : null}
              </tbody>
            </table>
          </div>
        </Panel.Body>
      </Panel>
    </>
  );
}
