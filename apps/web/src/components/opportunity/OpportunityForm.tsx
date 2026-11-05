"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import type { OpportunityInput } from "../../lib/api";
import { CAREER_CATEGORIES, OPPORTUNITY_TYPES } from "../../lib/format";

const DESCRIPTION_MIN = 50;
const COLLABORATION_LEVELS = ["", "3.0", "3.5", "4.0", "4.5"];

type OpportunityFormProps = {
  initial?: OpportunityInput;
  /** Once people have applied, the type and requirements can't change. */
  rulesLocked?: boolean;
  submitLabel: string;
  submittingLabel: string;
  cancelHref: string;
  onSubmit: (values: OpportunityInput) => Promise<void>;
};

/** Posting and editing an opportunity share one form. */
export default function OpportunityForm({
  initial,
  rulesLocked = false,
  submitLabel,
  submittingLabel,
  cancelHref,
  onSubmit,
}: OpportunityFormProps) {
  const [type, setType] = useState(initial?.type ?? "JOB");
  const [title, setTitle] = useState(initial?.title ?? "");
  const [description, setDescription] = useState(initial?.description ?? "");
  const [careerCategory, setCareerCategory] = useState(initial?.careerCategory ?? "SOFTWARE_ENGINEERING");
  const [location, setLocation] = useState(initial?.location ?? "");
  const [compensation, setCompensation] = useState(initial?.compensation ?? "");
  const [minVerifiedProofs, setMinVerifiedProofs] = useState(initial?.minVerifiedProofs ?? 1);
  const [minCollaborationScore, setMinCollaborationScore] = useState(
    initial?.minCollaborationScore ? initial.minCollaborationScore.toFixed(1) : ""
  );
  const [closesOn, setClosesOn] = useState(initial?.closesOn ?? "");
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  const today = new Date().toLocaleDateString("en-CA");
  // Keep a value the poster chose earlier selectable even if it isn't in the usual list.
  const proofCounts = [0, 1, 2, 3, 5].includes(minVerifiedProofs)
    ? [0, 1, 2, 3, 5]
    : [0, 1, 2, 3, 5, minVerifiedProofs].sort((a, b) => a - b);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (description.trim().length < DESCRIPTION_MIN) {
      setMessage(`Describe it in a little more detail (at least ${DESCRIPTION_MIN} characters).`);
      return;
    }

    setSaving(true);
    setMessage("");
    try {
      await onSubmit({
        type,
        title,
        description,
        careerCategory,
        location: location || undefined,
        compensation: compensation || undefined,
        minVerifiedProofs,
        minCollaborationScore: minCollaborationScore ? Number(minCollaborationScore) : undefined,
        closesOn: closesOn || undefined,
      });
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not save the opportunity");
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="mt-8 space-y-6">
      <fieldset>
        <legend className="label">Type</legend>
        <div className="grid gap-2 sm:grid-cols-3">
          {OPPORTUNITY_TYPES.map(({ value, label, detail }) => (
            <label
              key={value}
              className={`rounded-md border px-3 py-2.5 ${
                type === value ? "border-brand bg-brand-soft" : "border-line"
              } ${rulesLocked ? (type === value ? "" : "opacity-50") : "cursor-pointer hover:bg-paper"}`}
            >
              <input
                type="radio"
                name="type"
                value={value}
                checked={type === value}
                onChange={() => setType(value)}
                disabled={rulesLocked}
                className="sr-only"
              />
              <span className="block text-sm font-medium">{label}</span>
              <span className="block text-xs text-ink-3">{detail}</span>
            </label>
          ))}
        </div>
      </fieldset>

      <div>
        <label htmlFor="title" className="label">
          Title
        </label>
        <input
          id="title"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
          maxLength={160}
          placeholder="Junior product designer"
          className="input"
        />
      </div>

      <div>
        <label htmlFor="description" className="label">
          Description
        </label>
        <textarea
          id="description"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          required
          maxLength={3000}
          rows={6}
          placeholder="What the work is, who it's with, and what success looks like."
          className="textarea"
        />
        <p className="hint">
          {description.trim().length < DESCRIPTION_MIN
            ? `At least ${DESCRIPTION_MIN} characters.`
            : `${description.trim().length} / 3000`}
        </p>
      </div>

      <div className="grid gap-6 sm:grid-cols-3">
        <div>
          <label htmlFor="careerCategory" className="label">
            Field
          </label>
          <select
            id="careerCategory"
            value={careerCategory}
            onChange={(e) => setCareerCategory(e.target.value)}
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
          <label htmlFor="location" className="label">
            Location <span className="font-normal text-ink-3">(optional)</span>
          </label>
          <input
            id="location"
            value={location}
            onChange={(e) => setLocation(e.target.value)}
            maxLength={120}
            placeholder="Kigali or remote"
            className="input"
          />
        </div>
        <div>
          <label htmlFor="compensation" className="label">
            Pay or amount <span className="font-normal text-ink-3">(optional)</span>
          </label>
          <input
            id="compensation"
            value={compensation}
            onChange={(e) => setCompensation(e.target.value)}
            maxLength={120}
            placeholder="$400 / month"
            className="input"
          />
        </div>
      </div>

      <fieldset className="rounded-lg border border-line p-4">
        <legend className="px-1 text-sm font-medium">What unlocks it</legend>
        <div className="grid gap-6 sm:grid-cols-2">
          <div>
            <label htmlFor="minVerifiedProofs" className="label">
              Verified proofs
            </label>
            <select
              id="minVerifiedProofs"
              value={minVerifiedProofs}
              onChange={(e) => setMinVerifiedProofs(Number(e.target.value))}
              disabled={rulesLocked}
              className="input"
            >
              {proofCounts.map((count) => (
                <option key={count} value={count}>
                  {count === 0 ? "None needed" : `At least ${count}`}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label htmlFor="minCollaborationScore" className="label">
              Collaboration score
            </label>
            <select
              id="minCollaborationScore"
              value={minCollaborationScore}
              onChange={(e) => setMinCollaborationScore(e.target.value)}
              disabled={rulesLocked}
              className="input"
            >
              {COLLABORATION_LEVELS.map((level) => (
                <option key={level} value={level}>
                  {level ? `${level} or more` : "None needed"}
                </option>
              ))}
            </select>
          </div>
        </div>
        <p className="hint mt-3">
          {rulesLocked && "People have applied, so the type and requirements stay as they are. "}
          Proofs are verified by peer and Expert review. The collaboration score is the
          average teammate rating from completed projects.
        </p>
      </fieldset>

      <div>
        <label htmlFor="closesOn" className="label">
          Closes <span className="font-normal text-ink-3">(optional)</span>
        </label>
        <input
          id="closesOn"
          type="date"
          min={today}
          value={closesOn}
          onChange={(e) => setClosesOn(e.target.value)}
          className="input sm:w-56"
        />
      </div>

      {message && (
        <p
          role="alert"
          className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
        >
          {message}
        </p>
      )}

      <div className="flex justify-end gap-2 border-t border-line pt-6">
        <Link href={cancelHref} className="btn btn-ghost">
          Cancel
        </Link>
        <button disabled={saving} className="btn btn-primary">
          {saving ? submittingLabel : submitLabel}
        </button>
      </div>
    </form>
  );
}
