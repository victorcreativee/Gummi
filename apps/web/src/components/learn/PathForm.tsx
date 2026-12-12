"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { ChevronDownIcon, PlusIcon, XIcon } from "../ui/Icons";
import { getChallenges, paths, type Challenge, type PathInput, type StepKind } from "../../lib/api";
import { CAREER_CATEGORIES, SESSION_FORMATS, categoryLabel } from "../../lib/format";

const MAX_STEPS = 12;

export const STEP_KINDS: { value: StepKind; label: string; detail: string }[] = [
  { value: "CHALLENGE", label: "Challenge", detail: "Enter a challenge. Done when they submit proof to it." },
  { value: "SESSION", label: "Session", detail: "Attend a session. Done when a session of this kind, in this field, has ended with them in it." },
  { value: "PROOF", label: "Proof", detail: "Build something and post it. Done when they link a proof of their own." },
  { value: "PROFESSIONAL", label: "Professional", detail: "Become a Professional. Done when they pass Gummi's checks in this field." },
];

type DraftStep = PathInput["steps"][number] & { key: string };

let counter = 0;
const newKey = () => `step-${++counter}`;

function starterSteps(): DraftStep[] {
  return [
    { key: newKey(), kind: "CHALLENGE", title: "", detail: "" },
    { key: newKey(), kind: "PROOF", title: "", detail: "" },
    { key: newKey(), kind: "PROFESSIONAL", title: "Pass Gummi's checks and become a Professional", detail: "" },
  ];
}

/** The Expert's path builder: what the path is, and its steps in order. */
export default function PathForm({ pathId, initial }: { pathId?: string; initial?: PathInput }) {
  const router = useRouter();
  const [title, setTitle] = useState(initial?.title ?? "");
  const [summary, setSummary] = useState(initial?.summary ?? "");
  const [career, setCareer] = useState(initial?.career ?? CAREER_CATEGORIES[0].value);
  const [steps, setSteps] = useState<DraftStep[]>(
    initial ? initial.steps.map((s) => ({ ...s, detail: s.detail ?? "", key: s.id ?? newKey() })) : starterSteps()
  );
  const [challenges, setChallenges] = useState<Challenge[]>([]);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  useEffect(() => {
    getChallenges()
      .then(setChallenges)
      .catch(() => setChallenges([]));
  }, []);

  function change(key: string, patch: Partial<DraftStep>) {
    setSteps((current) => current.map((s) => (s.key === key ? { ...s, ...patch } : s)));
  }

  function move(index: number, by: number) {
    setSteps((current) => {
      const next = [...current];
      const [step] = next.splice(index, 1);
      next.splice(index + by, 0, step);
      return next;
    });
  }

  async function save(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    const data: PathInput = {
      title,
      summary,
      career,
      steps: steps.map((s) => ({
        id: s.id,
        kind: s.kind,
        title: s.title,
        detail: s.detail || undefined,
        challengeId: s.kind === "CHALLENGE" ? s.challengeId : undefined,
        format: s.kind === "SESSION" ? s.format : undefined,
      })),
    };
    try {
      const saved = pathId ? await paths.update(pathId, data) : await paths.create(data);
      router.push(`/learn/paths/${saved.path.id}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't save the path");
      setSaving(false);
    }
  }

  const hasProfessional = steps.some((s) => s.kind === "PROFESSIONAL");
  // The path's own field first, then the rest, so any challenge can still be used.
  const sortedChallenges = [...challenges].sort(
    (a, b) => Number(b.careerCategory === career) - Number(a.careerCategory === career)
  );

  return (
    <form onSubmit={save} className="mt-8 space-y-6">
      <div>
        <label htmlFor="path-title" className="label">
          Path name
        </label>
        <input
          id="path-title"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
          maxLength={120}
          placeholder="From first frame to client work"
          className="input"
        />
      </div>

      <div>
        <label htmlFor="path-summary" className="label">
          Who it&apos;s for and where it leads
        </label>
        <textarea
          id="path-summary"
          value={summary}
          onChange={(e) => setSummary(e.target.value)}
          required
          minLength={30}
          maxLength={600}
          rows={3}
          placeholder="For motion designers starting out: one finished piece, honest critique, real client work, then Gummi's checks."
          className="textarea"
        />
        <p className="hint">{summary.trim().length < 30 ? "At least 30 characters." : `${summary.trim().length} / 600`}</p>
      </div>

      <div>
        <label htmlFor="path-career" className="label">
          Field
        </label>
        <select id="path-career" value={career} onChange={(e) => setCareer(e.target.value)} className="input">
          {CAREER_CATEGORIES.map((c) => (
            <option key={c.value} value={c.value}>
              {c.label}
            </option>
          ))}
        </select>
      </div>

      <fieldset>
        <legend className="label">Steps, in order</legend>
        <p className="hint mt-0">
          Every step is checked against what people actually do, so nobody finishes a path by ticking boxes.
        </p>
        <ol className="mt-3 space-y-3">
          {steps.map((step, index) => (
            <li key={step.key} className="rounded-lg border border-line p-4">
              <div className="flex items-center gap-2">
                <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-paper-2 text-xs font-semibold tabular-nums">
                  {index + 1}
                </span>
                <select
                  aria-label={`What step ${index + 1} asks for`}
                  value={step.kind}
                  onChange={(e) => change(step.key, { kind: e.target.value as StepKind })}
                  className="input min-w-0 flex-1"
                >
                  {STEP_KINDS.map((k) => (
                    <option key={k.value} value={k.value} disabled={k.value === "PROFESSIONAL" && hasProfessional && step.kind !== "PROFESSIONAL"}>
                      {k.label}
                    </option>
                  ))}
                </select>
                <button
                  type="button"
                  aria-label={`Move step ${index + 1} up`}
                  disabled={index === 0}
                  onClick={() => move(index, -1)}
                  className="btn btn-ghost btn-sm px-2 disabled:opacity-30"
                >
                  <ChevronDownIcon size={14} className="rotate-180" />
                </button>
                <button
                  type="button"
                  aria-label={`Move step ${index + 1} down`}
                  disabled={index === steps.length - 1}
                  onClick={() => move(index, 1)}
                  className="btn btn-ghost btn-sm px-2 disabled:opacity-30"
                >
                  <ChevronDownIcon size={14} />
                </button>
                <button
                  type="button"
                  aria-label={`Remove step ${index + 1}`}
                  disabled={steps.length === 1}
                  onClick={() => setSteps((current) => current.filter((s) => s.key !== step.key))}
                  className="btn btn-ghost btn-sm px-2 disabled:opacity-30"
                >
                  <XIcon size={14} />
                </button>
              </div>
              <p className="mt-1.5 text-xs text-ink-3 sm:ml-8">{STEP_KINDS.find((k) => k.value === step.kind)?.detail}</p>

              <div className="mt-3 space-y-3 sm:ml-8">
                {step.kind === "CHALLENGE" && (
                  <select
                    aria-label={`Challenge for step ${index + 1}`}
                    value={step.challengeId ?? ""}
                    onChange={(e) => {
                      const chosen = challenges.find((c) => c.id === e.target.value);
                      change(step.key, {
                        challengeId: e.target.value || undefined,
                        title: step.title || (chosen ? `Enter “${chosen.title}”` : ""),
                      });
                    }}
                    required
                    className="input"
                  >
                    <option value="">Choose a challenge…</option>
                    {sortedChallenges.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.title}
                        {c.careerCategory !== career ? ` (${categoryLabel(c.careerCategory)})` : ""}
                      </option>
                    ))}
                  </select>
                )}
                {step.kind === "SESSION" && (
                  <select
                    aria-label={`Kind of session for step ${index + 1}`}
                    value={step.format ?? ""}
                    onChange={(e) => change(step.key, { format: e.target.value || undefined })}
                    required
                    className="input"
                  >
                    <option value="">Choose the kind of session…</option>
                    {SESSION_FORMATS.map((f) => (
                      <option key={f.value} value={f.value}>
                        {f.label}
                      </option>
                    ))}
                  </select>
                )}
                <input
                  aria-label={`Title of step ${index + 1}`}
                  value={step.title}
                  onChange={(e) => change(step.key, { title: e.target.value })}
                  required
                  maxLength={120}
                  placeholder={
                    step.kind === "PROOF"
                      ? "Make a 30-second explainer for a real organization"
                      : step.kind === "SESSION"
                        ? "Get your work critiqued"
                        : "What this step is"
                  }
                  className="input"
                />
                <textarea
                  aria-label={`Advice for step ${index + 1}`}
                  value={step.detail ?? ""}
                  onChange={(e) => change(step.key, { detail: e.target.value })}
                  maxLength={600}
                  rows={2}
                  placeholder="Your advice: what good looks like, and what people usually get wrong. (Optional)"
                  className="textarea"
                />
              </div>
            </li>
          ))}
        </ol>
        {steps.length < MAX_STEPS && (
          <button
            type="button"
            onClick={() => setSteps((current) => [...current, { key: newKey(), kind: "PROOF", title: "", detail: "" }])}
            className="btn btn-secondary btn-sm mt-3"
          >
            <PlusIcon size={14} /> Add a step
          </button>
        )}
      </fieldset>

      {message && (
        <p role="alert" className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
          {message}
        </p>
      )}

      <div className="flex justify-end gap-2 border-t border-line pt-6">
        <Link href={pathId ? `/learn/paths/${pathId}` : "/learn/paths"} className="btn btn-ghost">
          Cancel
        </Link>
        <button disabled={saving} className="btn btn-primary">
          {saving ? "Saving…" : pathId ? "Save changes" : "Save as draft"}
        </button>
      </div>
    </form>
  );
}
