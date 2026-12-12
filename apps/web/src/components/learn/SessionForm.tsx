"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { useAccess } from "../../lib/access";
import { getChallenges, type Challenge, type SessionInput } from "../../lib/api";
import {
  CAREER_CATEGORIES,
  SESSION_FORMATS,
  formatCents,
  formatDuration,
  formatPrice,
  minorUnits,
} from "../../lib/format";

const SUMMARY_MIN = 30;
const PLATFORM_FEE_PERCENT = 12;
const DURATIONS = [30, 45, 60, 90, 120, 180, 240];
/** Learning stays affordable in either currency: never a $300 course. */
const PRICES: Record<string, number[]> = {
  USD: [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10],
  RWF: [0, 500, 1000, 1500, 2000, 3000, 5000, 7000, 10000, 15000],
};

type SessionFormProps = {
  hostId: string;
  initial?: SessionInput;
  /** Seats already reserved: they fix the price and set the smallest capacity. */
  seatsTaken?: number;
  submitLabel: string;
  submittingLabel: string;
  cancelHref: string;
  onSubmit: (values: SessionInput) => Promise<void>;
};

/** The browser's datetime-local value has no timezone, so convert to and from local time. */
function toLocalInput(iso: string) {
  const date = new Date(iso);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

/** Hosting and editing a session share one form. */
export default function SessionForm({
  hostId,
  initial,
  seatsTaken = 0,
  submitLabel,
  submittingLabel,
  cancelHref,
  onSubmit,
}: SessionFormProps) {
  const { careers, professionalIn } = useAccess();
  const [title, setTitle] = useState(initial?.title ?? "");
  const [summary, setSummary] = useState(initial?.summary ?? "");
  const [format, setFormat] = useState(initial?.format ?? "WORKSHOP");
  const [careerCategory, setCareerCategory] = useState(initial?.careerCategory ?? "SOFTWARE_ENGINEERING");
  const [startsAt, setStartsAt] = useState(initial ? toLocalInput(initial.startsAt) : "");
  const [durationMinutes, setDurationMinutes] = useState(initial?.durationMinutes ?? 60);
  const [capacity, setCapacity] = useState(initial?.capacity ?? 20);
  const [price, setPrice] = useState(initial?.price ?? 2000);
  const [currency, setCurrency] = useState(initial?.currency ?? "RWF");
  const [meetingLink, setMeetingLink] = useState(initial?.meetingLink ?? "");
  const [challengeId, setChallengeId] = useState(initial?.challengeId ?? "");
  const [myChallenges, setMyChallenges] = useState<Challenge[]>([]);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  useEffect(() => {
    getChallenges()
      .then((all) =>
        setMyChallenges(all.filter((c) => c.creatorId === hostId && (c.open || c.id === initial?.challengeId)))
      )
      .catch(() => setMyChallenges([]));
  }, [hostId, initial?.challengeId]);

  // Members teach only what they've passed in, so start on a career they can pick.
  const field = !initial && careers.length > 0 && !careers.includes(careerCategory) ? careers[0] : careerCategory;

  const priceLocked = seatsTaken > 0;
  const feeCents = Math.round((price * minorUnits(currency) * PLATFORM_FEE_PERCENT) / 100);
  const prices = PRICES[currency].includes(price) ? PRICES[currency] : [...PRICES[currency], price].sort((a, b) => a - b);
  const minStart = toLocalInput(new Date().toISOString());
  // A duration the host set that isn't in the list still shows as selected.
  const durations = DURATIONS.includes(durationMinutes) ? DURATIONS : [...DURATIONS, durationMinutes].sort((a, b) => a - b);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (summary.trim().length < SUMMARY_MIN) {
      setMessage(`Say a little more about the session (at least ${SUMMARY_MIN} characters).`);
      return;
    }
    if (capacity < seatsTaken) {
      setMessage(`${seatsTaken} people already have a seat, so keep at least ${seatsTaken} seats.`);
      return;
    }

    setSaving(true);
    setMessage("");
    try {
      await onSubmit({
        title,
        summary,
        format,
        careerCategory: field,
        startsAt: new Date(startsAt).toISOString(),
        durationMinutes,
        capacity,
        price,
        currency,
        meetingLink,
        challengeId: challengeId || undefined,
      });
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not save the session");
      setSaving(false);
    }
  }

  return (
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
          value={field}
          onChange={(e) => setCareerCategory(e.target.value)}
          className="input"
        >
          {CAREER_CATEGORIES.filter(({ value }) => professionalIn(value) || value === initial?.careerCategory).map(({ value, label }) => (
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
            {durations.map((minutes) => (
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
            min={Math.max(1, seatsTaken)}
            max={200}
            value={capacity}
            onChange={(e) => setCapacity(Number(e.target.value))}
            required
            className="input"
          />
          {seatsTaken > 0 && <p className="hint">{seatsTaken} already taken.</p>}
        </div>
        <div>
          <label htmlFor="price" className="label">
            Price per seat
          </label>
          <div className="flex gap-2">
            <select
              id="price"
              value={price}
              onChange={(e) => setPrice(Number(e.target.value))}
              disabled={priceLocked}
              className="input min-w-0 flex-1"
            >
              {prices.map((option) => (
                <option key={option} value={option}>
                  {formatPrice(option, currency)}
                </option>
              ))}
            </select>
            <select
              aria-label="Currency"
              value={currency}
              onChange={(e) => {
                setCurrency(e.target.value);
                setPrice(0);
              }}
              disabled={priceLocked}
              className="input w-24"
            >
              <option value="RWF">RWF</option>
              <option value="USD">USD</option>
            </select>
          </div>
          <p className="hint">
            {priceLocked
              ? "People have reserved at this price, so it stays as it is."
              : price === 0
                ? "Free for everyone."
                : `You keep ${formatCents(price * minorUnits(currency) - feeCents, currency)} a seat; Gummi keeps ${formatCents(feeCents, currency)} (${PLATFORM_FEE_PERCENT}%). Paid when the session ends.`}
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
