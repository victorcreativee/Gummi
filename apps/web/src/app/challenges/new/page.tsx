"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { createChallenge } from "../../../lib/api";
import { CAREER_CATEGORIES, CHALLENGE_LEVELS } from "../../../lib/format";
import { canSetChallenges, useStoredUser } from "../../../lib/session";

const BRIEF_MIN = 50;

export default function NewChallengePage() {
  const router = useRouter();
  const user = useStoredUser();
  const [title, setTitle] = useState("");
  const [careerCategory, setCareerCategory] = useState("TECH_BUILDER");
  const [level, setLevel] = useState("BEGINNER");
  const [brief, setBrief] = useState("");
  const [deliverables, setDeliverables] = useState("");
  const [deadline, setDeadline] = useState("");
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (brief.trim().length < BRIEF_MIN) {
      setMessage(`Give a little more detail in the brief (at least ${BRIEF_MIN} characters).`);
      return;
    }

    setSaving(true);
    setMessage("");
    try {
      const challenge = await createChallenge({
        title,
        careerCategory,
        level,
        brief,
        deliverables,
        deadline: deadline || undefined,
      });
      router.push(`/challenges/${challenge.id}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not create the challenge");
      setSaving(false);
    }
  }

  const crumb = (
    <span>
      <Link href="/challenges" className="text-ink-3 hover:text-ink">
        Challenges
      </Link>
      <span className="text-ink-3"> / </span>New
    </span>
  );

  if (!user || !canSetChallenges(user.role)) {
    return (
      <WorkspaceShell active="challenges" title={crumb}>
        <main className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">Challenges are set by Experts and Organizations</h1>
          <p className="mt-2 text-sm text-ink-2">
            {user
              ? "Members take challenges on. Expert status comes from verified work."
              : "Log in with an Expert or Organization account to set one."}
          </p>
          <a href={user ? "/challenges" : "/login"} className="btn btn-primary mt-6">
            {user ? "Browse challenges" : "Log in"}
          </a>
        </main>
      </WorkspaceShell>
    );
  }

  // Deadlines are whole days; today is the earliest.
  const today = new Date().toLocaleDateString("en-CA");

  return (
    <WorkspaceShell active="challenges" title={crumb}>
      <main className="mx-auto max-w-2xl px-4 pt-8 pb-24 md:px-8 md:pt-12">
        <Link href="/challenges" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All challenges
        </Link>

        <h1 className="mt-6 text-3xl font-semibold tracking-tight">Set a challenge</h1>
        <p className="mt-2 text-sm text-ink-2">
          A good challenge is a real problem with a clear finish line. Every submission becomes
          proof of work that peers and Experts review.
        </p>

        <form onSubmit={handleSubmit} className="mt-8 space-y-6">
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
              placeholder="Redesign a confusing checkout screen"
              className="input"
            />
          </div>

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

          <fieldset>
            <legend className="label">Level</legend>
            <div className="grid gap-2 sm:grid-cols-3">
              {CHALLENGE_LEVELS.map(({ value, label, detail }) => (
                <label
                  key={value}
                  className={`cursor-pointer rounded-md border px-3 py-2.5 ${
                    level === value ? "border-brand bg-brand-soft" : "border-line hover:bg-paper"
                  }`}
                >
                  <input
                    type="radio"
                    name="level"
                    value={value}
                    checked={level === value}
                    onChange={() => setLevel(value)}
                    className="sr-only"
                  />
                  <span className="block text-sm font-medium">{label}</span>
                  <span className="block text-xs text-ink-3">{detail}</span>
                </label>
              ))}
            </div>
          </fieldset>

          <div>
            <label htmlFor="brief" className="label">
              The brief
            </label>
            <textarea
              id="brief"
              value={brief}
              onChange={(e) => setBrief(e.target.value)}
              required
              maxLength={2000}
              rows={6}
              placeholder="What's the problem, who has it, and what constraints matter?"
              className="textarea"
            />
            <p className="hint">
              {brief.trim().length < BRIEF_MIN
                ? `At least ${BRIEF_MIN} characters.`
                : `${brief.trim().length} / 2000`}
            </p>
          </div>

          <div>
            <label htmlFor="deliverables" className="label">
              What to submit
            </label>
            <textarea
              id="deliverables"
              value={deliverables}
              onChange={(e) => setDeliverables(e.target.value)}
              required
              maxLength={1200}
              rows={3}
              placeholder="A link to the design file and a short note on your decisions."
              className="textarea"
            />
          </div>

          <div>
            <label htmlFor="deadline" className="label">
              Deadline <span className="font-normal text-ink-3">(optional)</span>
            </label>
            <input
              id="deadline"
              type="date"
              min={today}
              value={deadline}
              onChange={(e) => setDeadline(e.target.value)}
              className="input sm:w-56"
            />
            <p className="hint">Submissions are accepted until the end of this day.</p>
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
            <Link href="/challenges" className="btn btn-ghost">
              Cancel
            </Link>
            <button disabled={saving} className="btn btn-primary">
              {saving ? "Publishing…" : "Publish challenge"}
            </button>
          </div>
        </form>
      </main>
    </WorkspaceShell>
  );
}
