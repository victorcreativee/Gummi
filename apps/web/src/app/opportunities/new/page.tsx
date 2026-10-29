"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { createOpportunity } from "../../../lib/api";
import { CAREER_CATEGORIES, OPPORTUNITY_TYPES } from "../../../lib/format";
import { canOffer, useStoredUser } from "../../../lib/session";

const DESCRIPTION_MIN = 50;
const COLLABORATION_LEVELS = ["", "3.0", "3.5", "4.0", "4.5"];

export default function NewOpportunityPage() {
  const router = useRouter();
  const user = useStoredUser();
  const [type, setType] = useState("JOB");
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [careerCategory, setCareerCategory] = useState("TECH_BUILDER");
  const [location, setLocation] = useState("");
  const [compensation, setCompensation] = useState("");
  const [minVerifiedProofs, setMinVerifiedProofs] = useState(1);
  const [minCollaborationScore, setMinCollaborationScore] = useState("");
  const [closesOn, setClosesOn] = useState("");
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  const crumb = (
    <span>
      <Link href="/opportunities" className="text-ink-3 hover:text-ink">
        Opportunities
      </Link>
      <span className="text-ink-3"> / </span>New
    </span>
  );

  if (!user || !canOffer(user.role)) {
    return (
      <WorkspaceShell active="opportunities" title={crumb}>
        <main className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">
            Opportunities are offered by Organizations, Partners and Experts
          </h1>
          <p className="mt-2 text-sm text-ink-2">
            {user
              ? "Members earn them. Build proof and work well with teams, and they unlock."
              : "Log in to offer one."}
          </p>
          <Link href={user ? "/opportunities" : "/login"} className="btn btn-primary mt-6">
            {user ? "Browse opportunities" : "Log in"}
          </Link>
        </main>
      </WorkspaceShell>
    );
  }

  const today = new Date().toLocaleDateString("en-CA");

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (description.trim().length < DESCRIPTION_MIN) {
      setMessage(`Describe it in a little more detail (at least ${DESCRIPTION_MIN} characters).`);
      return;
    }

    setSaving(true);
    setMessage("");
    try {
      const opportunity = await createOpportunity({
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
      router.push(`/opportunities/${opportunity.id}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not post the opportunity");
      setSaving(false);
    }
  }

  return (
    <WorkspaceShell active="opportunities" title={crumb}>
      <main className="mx-auto max-w-2xl px-4 pt-8 pb-24 md:px-8 md:pt-12">
        <Link href="/opportunities" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All opportunities
        </Link>

        <h1 className="mt-6 text-3xl font-semibold tracking-tight">Offer an opportunity</h1>
        <p className="mt-2 text-sm text-ink-2">
          Say what it is and what unlocks it. Applicants come with their verified proof and
          teammate ratings, not a CV.
        </p>

        <form onSubmit={handleSubmit} className="mt-8 space-y-6">
          <fieldset>
            <legend className="label">Type</legend>
            <div className="grid gap-2 sm:grid-cols-3">
              {OPPORTUNITY_TYPES.map(({ value, label, detail }) => (
                <label
                  key={value}
                  className={`cursor-pointer rounded-md border px-3 py-2.5 ${
                    type === value ? "border-brand bg-brand-soft" : "border-line hover:bg-paper"
                  }`}
                >
                  <input
                    type="radio"
                    name="type"
                    value={value}
                    checked={type === value}
                    onChange={() => setType(value)}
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
                  className="input"
                >
                  {[0, 1, 2, 3, 5].map((count) => (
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
            <Link href="/opportunities" className="btn btn-ghost">
              Cancel
            </Link>
            <button disabled={saving} className="btn btn-primary">
              {saving ? "Posting…" : "Post opportunity"}
            </button>
          </div>
        </form>
      </main>
    </WorkspaceShell>
  );
}
