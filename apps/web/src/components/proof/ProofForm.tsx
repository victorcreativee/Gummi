"use client";

import { FormEvent, useState } from "react";
import type { ProofInput } from "../../lib/api";
import { CAREER_CATEGORIES, PROOF_TYPES } from "../../lib/format";

// Limits match the proof service, so the form stops people before the server has to.
const LIMITS = {
  title: 160,
  description: 1200,
  challenge: 1200,
  process: 1600,
  outcome: 1200,
  proofLink: 500,
  toolsUsed: 500,
};

type ProofFormProps = {
  initial?: Partial<ProofInput>;
  /** A challenge answer keeps the challenge's field and type. */
  lockedFieldAndType?: boolean;
  submitLabel: string;
  submittingLabel: string;
  onSubmit: (values: ProofInput) => Promise<void>;
  onCancel: () => void;
};

const EMPTY: ProofInput = {
  title: "",
  careerCategory: "SOFTWARE_ENGINEERING",
  proofType: "PROJECT",
  description: "",
  challenge: "",
  process: "",
  outcome: "",
  proofLink: "",
  toolsUsed: "",
};

function Counter({ value, max }: { value?: string; max: number }) {
  const length = value?.length || 0;
  if (length < max * 0.8) return null;
  return (
    <span className={`text-xs tabular-nums ${length > max ? "text-danger" : "text-ink-3"}`}>
      {length} / {max}
    </span>
  );
}

/** Creating and editing a proof share one form. */
export default function ProofForm({
  initial,
  lockedFieldAndType,
  submitLabel,
  submittingLabel,
  onSubmit,
  onCancel,
}: ProofFormProps) {
  const [values, setValues] = useState<ProofInput>({ ...EMPTY, ...stripNulls(initial) });
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");
  const hasStory = Boolean(initial?.challenge || initial?.process || initial?.outcome);

  function set<K extends keyof ProofInput>(key: K, value: ProofInput[K]) {
    setValues((current) => ({ ...current, [key]: value }));
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    const link = values.proofLink?.trim();
    if (link && !/^https?:\/\/\S+$/.test(link)) {
      setMessage("The link should start with http:// or https://");
      return;
    }

    setSaving(true);
    setMessage("");
    try {
      await onSubmit({ ...values, proofLink: link });
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not save the proof");
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <div>
        <div className="flex items-baseline justify-between">
          <label htmlFor="proofTitle" className="label">
            Title
          </label>
          <Counter value={values.title} max={LIMITS.title} />
        </div>
        <input
          id="proofTitle"
          value={values.title}
          onChange={(e) => set("title", e.target.value)}
          required
          maxLength={LIMITS.title}
          placeholder="e.g. Portfolio website for a photographer"
          className="input"
        />
      </div>

      {lockedFieldAndType ? (
        <p className="rounded-md bg-paper px-3 py-2 text-sm text-ink-2">
          This answers a challenge, so its field and type come from the challenge.
        </p>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="careerCategory" className="label">
              Field
            </label>
            <select
              id="careerCategory"
              value={values.careerCategory}
              onChange={(e) => set("careerCategory", e.target.value)}
              className="input"
            >
              {CAREER_CATEGORIES.map(({ value, label }) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label htmlFor="proofType" className="label">
              Type
            </label>
            <select
              id="proofType"
              value={values.proofType}
              onChange={(e) => set("proofType", e.target.value)}
              className="input"
            >
              {PROOF_TYPES.map(({ value, label }) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>
            <p className="hint">Answering a challenge? Submit from the challenge&apos;s page.</p>
          </div>
        </div>
      )}

      <div>
        <div className="flex items-baseline justify-between">
          <label htmlFor="proofDescription" className="label">
            Summary
          </label>
          <Counter value={values.description} max={LIMITS.description} />
        </div>
        <textarea
          id="proofDescription"
          value={values.description}
          onChange={(e) => set("description", e.target.value)}
          required
          maxLength={LIMITS.description}
          rows={3}
          placeholder="In a few sentences: the problem, what you did, and what changed."
          className="textarea"
        />
      </div>

      <details open={hasStory} className="group rounded-md border border-line">
        <summary className="flex cursor-pointer list-none items-center justify-between px-3 py-2 text-sm font-medium">
          Tell the full story
          <span className="text-xs font-normal text-ink-3 group-open:hidden">
            Problem · Process · Outcome (optional)
          </span>
        </summary>
        <div className="space-y-4 border-t border-line p-3">
          {(
            [
              ["challenge", "The problem", "What problem, need or creative goal were you solving?", 2],
              ["process", "Process", "How did you approach it? What decisions did you make?", 3],
              ["outcome", "Outcome", "What shipped, improved or got delivered?", 2],
            ] as const
          ).map(([key, label, placeholder, rows]) => (
            <div key={key}>
              <div className="flex items-baseline justify-between">
                <label htmlFor={key} className="label">
                  {label}
                </label>
                <Counter value={values[key]} max={LIMITS[key]} />
              </div>
              <textarea
                id={key}
                value={values[key] || ""}
                onChange={(e) => set(key, e.target.value)}
                maxLength={LIMITS[key]}
                rows={rows}
                placeholder={placeholder}
                className="textarea"
              />
            </div>
          ))}
        </div>
      </details>

      <div className="grid gap-4 sm:grid-cols-2">
        <div>
          <label htmlFor="proofLink" className="label">
            Link
          </label>
          <input
            id="proofLink"
            type="url"
            value={values.proofLink || ""}
            onChange={(e) => set("proofLink", e.target.value)}
            maxLength={LIMITS.proofLink}
            placeholder="https://github.com/…"
            className="input"
          />
          <p className="hint">GitHub, Behance, YouTube, a live site. Links beat claims.</p>
        </div>
        <div>
          <label htmlFor="toolsUsed" className="label">
            Tools used
          </label>
          <input
            id="toolsUsed"
            value={values.toolsUsed || ""}
            onChange={(e) => set("toolsUsed", e.target.value)}
            maxLength={LIMITS.toolsUsed}
            placeholder="Figma, Next.js, Premiere Pro"
            className="input"
          />
          <p className="hint">Separate with commas.</p>
        </div>
      </div>

      {message && (
        <p
          role="alert"
          className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
        >
          {message}
        </p>
      )}

      <div className="flex justify-end gap-2 border-t border-line pt-4">
        <button type="button" onClick={onCancel} className="btn btn-ghost">
          Cancel
        </button>
        <button disabled={saving} className="btn btn-primary">
          {saving ? submittingLabel : submitLabel}
        </button>
      </div>
    </form>
  );
}

function stripNulls(values?: Partial<ProofInput>) {
  return Object.fromEntries(
    Object.entries(values || {}).filter(([, value]) => value !== null && value !== undefined)
  ) as Partial<ProofInput>;
}
