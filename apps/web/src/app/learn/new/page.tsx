"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { createLearningSession, getChallenges, type Challenge } from "../../../lib/api";
import {
  CAREER_CATEGORIES,
  SESSION_FORMATS,
  formatCents,
  formatDuration,
  formatPrice,
} from "../../../lib/format";
import { canTeach, useStoredUser } from "../../../lib/session";

const SUMMARY_MIN = 30;
const PLATFORM_FEE_PERCENT = 12;
const DURATIONS = [30, 45, 60, 90, 120, 180, 240];
const PRICES = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10];

export default function NewSessionPage() {
  const router = useRouter();
  const user = useStoredUser();
  const [title, setTitle] = useState("");
  const [summary, setSummary] = useState("");
  const [format, setFormat] = useState("WORKSHOP");
  const [careerCategory, setCareerCategory] = useState("TECH_BUILDER");
  const [startsAt, setStartsAt] = useState("");
  const [durationMinutes, setDurationMinutes] = useState(60);
  const [capacity, setCapacity] = useState(20);
  const [priceUsd, setPriceUsd] = useState(3);
  const [meetingLink, setMeetingLink] = useState("");
  const [challengeId, setChallengeId] = useState("");
  const [myChallenges, setMyChallenges] = useState<Challenge[]>([]);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  const userId = user?.id;
  useEffect(() => {
    if (!userId) return;
    getChallenges()
      .then((all) => setMyChallenges(all.filter((c) => c.creatorId === userId && c.open)))
      .catch(() => setMyChallenges([]));
  }, [userId]);

  const crumb = (
    <span>
      <Link href="/learn" className="text-ink-3 hover:text-ink">
        Learn
      </Link>
      <span className="text-ink-3"> / </span>New session
    </span>
  );

  if (!user || !canTeach(user.role)) {
    return (
      <WorkspaceShell active="learn" title={crumb}>
        <main className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">Sessions are taught by Experts</h1>
          <p className="mt-2 text-sm text-ink-2">
            {user
              ? "Expert status comes from verified work. Until then, learn from those who have it."
              : "Log in with an Expert account to host a session."}
          </p>
          <Link href={user ? "/learn" : "/login"} className="btn btn-primary mt-6">
            {user ? "Browse sessions" : "Log in"}
          </Link>
        </main>
      </WorkspaceShell>
    );
  }

  const feeCents = Math.round(priceUsd * PLATFORM_FEE_PERCENT);
  // The browser's datetime-local value has no timezone; Date reads it as local time.
  const now = new Date();
  const minStart = new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 16);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (summary.trim().length < SUMMARY_MIN) {
      setMessage(`Say a little more about the session (at least ${SUMMARY_MIN} characters).`);
      return;
    }

    setSaving(true);
    setMessage("");
    try {
      const session = await createLearningSession({
        title,
        summary,
        format,
        careerCategory,
        startsAt: new Date(startsAt).toISOString(),
        durationMinutes,
        capacity,
        priceUsd,
        meetingLink,
        challengeId: challengeId || undefined,
      });
      router.push(`/learn/${session.id}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not publish the session");
      setSaving(false);
    }
  }

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <main className="mx-auto max-w-2xl px-4 pt-8 pb-24 md:px-8 md:pt-12">
        <Link href="/learn" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All sessions
        </Link>

        <h1 className="mt-6 text-3xl font-semibold tracking-tight">Host a session</h1>
        <p className="mt-2 text-sm text-ink-2">
          Teach something you do for real. Keep it practical and affordable, and give people
          something to build afterwards.
        </p>

        <form onSubmit={handleSubmit} className="mt-8 space-y-6">
          <fieldset>
            <legend className="label">Format</legend>
            <div className="grid gap-2 sm:grid-cols-2">
              {SESSION_FORMATS.map(({ value, label, detail }) => (
                <label
                  key={value}
                  className={`cursor-pointer rounded-md border px-3 py-2.5 ${
                    format === value ? "border-brand bg-brand-soft" : "border-line hover:bg-paper"
                  }`}
                >
                  <input
                    type="radio"
                    name="format"
                    value={value}
                    checked={format === value}
                    onChange={() => setFormat(value)}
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
              placeholder="How I design fintech dashboards"
              className="input"
            />
          </div>

          <div>
            <label htmlFor="summary" className="label">
              What people will learn
            </label>
            <textarea
              id="summary"
              value={summary}
              onChange={(e) => setSummary(e.target.value)}
              required
              maxLength={2000}
              rows={5}
              placeholder="What you'll cover, what people should bring, and what they'll be able to do after."
              className="textarea"
            />
            <p className="hint">
              {summary.trim().length < SUMMARY_MIN
                ? `At least ${SUMMARY_MIN} characters.`
                : `${summary.trim().length} / 2000`}
            </p>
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

          <div className="grid gap-6 sm:grid-cols-2">
            <div>
              <label htmlFor="startsAt" className="label">
                Starts
              </label>
              <input
                id="startsAt"
                type="datetime-local"
                min={minStart}
                value={startsAt}
                onChange={(e) => setStartsAt(e.target.value)}
                required
                className="input"
              />
              <p className="hint">In your local time.</p>
            </div>
            <div>
              <label htmlFor="duration" className="label">
                Length
              </label>
              <select
                id="duration"
                value={durationMinutes}
                onChange={(e) => setDurationMinutes(Number(e.target.value))}
                className="input"
              >
                {DURATIONS.map((minutes) => (
                  <option key={minutes} value={minutes}>
                    {formatDuration(minutes)}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="grid gap-6 sm:grid-cols-2">
            <div>
              <label htmlFor="capacity" className="label">
                Seats
              </label>
              <input
                id="capacity"
                type="number"
                min={1}
                max={200}
                value={capacity}
                onChange={(e) => setCapacity(Number(e.target.value))}
                required
                className="input"
              />
            </div>
            <div>
              <label htmlFor="price" className="label">
                Price per seat
              </label>
              <select
                id="price"
                value={priceUsd}
                onChange={(e) => setPriceUsd(Number(e.target.value))}
                className="input"
              >
                {PRICES.map((price) => (
                  <option key={price} value={price}>
                    {formatPrice(price)}
                  </option>
                ))}
              </select>
              <p className="hint">
                {priceUsd === 0
                  ? "Free for everyone."
                  : `You keep ${formatCents(priceUsd * 100 - feeCents)} a seat; GUMMI keeps ${formatCents(feeCents)} (${PLATFORM_FEE_PERCENT}%).`}
              </p>
            </div>
          </div>

          <div>
            <label htmlFor="meetingLink" className="label">
              Meeting link
            </label>
            <input
              id="meetingLink"
              type="url"
              value={meetingLink}
              onChange={(e) => setMeetingLink(e.target.value)}
              required
              maxLength={500}
              placeholder="https://meet.google.com/…"
              className="input"
            />
            <p className="hint">Only you and people with a seat can see it.</p>
          </div>

          <div>
            <label htmlFor="challenge" className="label">
              Practice challenge <span className="font-normal text-ink-3">(optional)</span>
            </label>
            <select
              id="challenge"
              value={challengeId}
              onChange={(e) => setChallengeId(e.target.value)}
              className="input"
              disabled={myChallenges.length === 0}
            >
              <option value="">{myChallenges.length === 0 ? "You have no open challenges" : "None"}</option>
              {myChallenges.map((challenge) => (
                <option key={challenge.id} value={challenge.id}>
                  {challenge.title}
                </option>
              ))}
            </select>
            <p className="hint">
              Learners build it afterwards, and their work is reviewed like any proof.{" "}
              <Link href="/challenges/new" className="link">
                Set a challenge
              </Link>
            </p>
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
            <Link href="/learn" className="btn btn-ghost">
              Cancel
            </Link>
            <button disabled={saving} className="btn btn-primary">
              {saving ? "Publishing…" : "Publish session"}
            </button>
          </div>
        </form>
      </main>
    </WorkspaceShell>
  );
}
