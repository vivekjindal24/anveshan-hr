import { useEffect, useRef, useState, ViewTransition } from 'react';
import type { FormEvent } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api';
import { Badge, Button, EmptyState, Field, focusFirstInvalid, PageHeader, Panel, Status } from '../components/Ui';

type Capabilities = { provider: string; capabilities: string[] };
type AiAction = { label: string; route: string; kind: string };
type AiResult = { answer: string; provider: string; suggestedActions: string[]; actions?: AiAction[] };

export default function AiAssist() {
  const formRef = useRef<HTMLFormElement>(null);
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const requestedCapability = searchParams.get('capability') || '';
  const [capabilities, setCapabilities] = useState<Capabilities | null>(null);
  const [capability, setCapability] = useState(requestedCapability || 'HR_POLICY_QA');
  const [prompt, setPrompt] = useState('Summarize the leave approval process');
  const [result, setResult] = useState<AiResult | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [promptError, setPromptError] = useState('');

  useEffect(() => {
    let active = true;
    api<Capabilities>('/api/ai/capabilities')
      .then((data) => {
        if (!active) return;
        setCapabilities(data);
        setCapability((current) => {
          const available = data.capabilities || [];
          if (requestedCapability && available.includes(requestedCapability)) return requestedCapability;
          if (current && available.includes(current)) return current;
          return available[0] || 'HR_POLICY_QA';
        });
      })
      .catch((cause) => {
        if (active) setError(cause instanceof Error ? cause.message : 'Unable to load AI capabilities. Refresh to try again.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [requestedCapability]);

  async function ask(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!prompt.trim()) {
      setPromptError('Enter a prompt for the assistant.');
      requestAnimationFrame(() => focusFirstInvalid(formRef.current));
      return;
    }
    setPromptError('');
    setBusy(true);
    setError('');
    try {
      const response = await api<AiResult>('/api/ai/assist', {
        method: 'POST',
        body: JSON.stringify({ capability, prompt: prompt.trim() })
      });
      setResult(response);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to reach the assistant. Try again.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <PageHeader
        eyebrow="Assistive intelligence"
        title="AI Assist"
        description="Ask policy and workflow questions, route NAVOS actions, or reach Bella for employee helpdesk support."
        meta={capabilities ? `Provider: ${capabilities.provider}` : 'Loading provider'}
      />

      <Status kind="loading" message={loading ? 'Loading capabilities…' : undefined} />
      <Status kind="error" message={error} />

      <div className="content-grid content-grid--two">
        <Panel>
          <Panel.Header title="Ask the assistant" description="Choose a capability and write a focused prompt." />
          <Panel.Body>
            <form ref={formRef} className="form-stack" onSubmit={ask} noValidate>
              <Field label="Capability" name="capability" hint="Capabilities come from the configured provider.">
                <select id="capability" name="capability" autoComplete="off" value={capability} onChange={(event) => setCapability(event.target.value)}>
                  {(capabilities?.capabilities || []).map((item) => <option key={item} value={item}>{item}</option>)}
                </select>
              </Field>
              <Field label="Prompt" name="prompt" error={promptError} hint="Be specific about the policy or workflow.">
                <textarea id="prompt" name="prompt" rows={5} autoComplete="off" placeholder="Ask a question…" value={prompt} onChange={(event) => setPrompt(event.target.value)} />
              </Field>
              <div className="form-actions">
                <Button variant="primary" type="submit" busy={busy}>{busy ? 'Thinking…' : 'Ask assistant'}</Button>
              </div>
            </form>
          </Panel.Body>
        </Panel>

        <Panel>
          <Panel.Header title="Response" description="The latest answer and available agent actions." actions={result ? <Badge>{result.provider}</Badge> : null} />
          <Panel.Body>
            {result ? (
              <ViewTransition key={`${result.provider}-${result.answer}`} enter="content-enter" default="none">
                <div className="answer-stack">
                  <div className="answer">{result.answer}</div>
                  {result.actions?.length ? (
                    <>
                      <p className="answer-stack__label">Agent actions</p>
                      <div className="ai-actions">
                        {result.actions.map((action) => (
                          <Button
                            key={`${action.kind}-${action.route}-${action.label}`}
                            className="ai-action"
                            variant="secondary"
                            size="small"
                            onClick={() => navigate(action.route)}
                          >
                            {action.label}
                          </Button>
                        ))}
                      </div>
                    </>
                  ) : result.suggestedActions?.length ? (
                    <>
                      <p className="answer-stack__label">Suggested next steps</p>
                      <ul className="suggestion-list">
                        {result.suggestedActions.map((item) => <li key={item}>{item}</li>)}
                      </ul>
                    </>
                  ) : null}
                </div>
              </ViewTransition>
            ) : (
              <EmptyState title="No response yet" description="Ask a question to see the assistant's answer here." />
            )}
          </Panel.Body>
        </Panel>
      </div>
    </>
  );
}
