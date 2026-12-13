"use client";

import { useState, type FormEvent } from "react";
import {
  proposeInterview,
  replyToInterview,
  type OpportunityApplication,
  type ReviewedApplication,
} from "../../lib/api";

/** Kigali has no daylight saving: always UTC+2. Interviews are set and shown in Kigali time, like the notifications. */
const KIGALI_OFFSET = "+02:00";
const when = new Intl.DateTimeFormat("en-GB", {
  weekday: "short",
  day: "numeric",
  month: "short",
  hour: "2-digit",
  minute: "2-digit",
  timeZone: "Africa/Kigali",
});

export function kigaliTime(iso: string) {
  return `${when.format(new Date(iso))} Kigali time`;
}

function isLink(where: string) {
  return /^https:\/\/\S+$/i.test(where.trim());
}

function Where({ where }: { where: string }) {
  return isLink(where) ? (
    <a
      href={where}
      target="_blank"
      rel="noopener noreferrer"
      className="link break-all"
    >
      {where}
    </a>
  ) : (
    <>{where}</>
  );
}

/** A one-event calendar file, so the time lands in whatever calendar they use. */
function downloadCalendar(title: string, at: string, where: string) {
  const stamp = (d: Date) =>
    d
      .toISOString()
      .replace(/[-:]/g, "")
      .replace(/\.\d{3}/, "");
  const start = new Date(at);
  const end = new Date(start.getTime() + 60 * 60 * 1000);
  const clean = (text: string) =>
    text.replace(/[\\,;]/g, (c) => `\\${c}`).replace(/\n/g, " ");
  const ics = [
    "BEGIN:VCALENDAR",
    "VERSION:2.0",
    "PRODID:-//GUMMI//Interview//EN",
    "BEGIN:VEVENT",
    `UID:${stamp(start)}-${Math.random().toString(36).slice(2)}@gummiapp.com`,
    `DTSTAMP:${stamp(new Date())}`,
    `DTSTART:${stamp(start)}`,
    `DTEND:${stamp(end)}`,
    `SUMMARY:${clean(title)}`,
    `LOCATION:${clean(where)}`,
    "END:VEVENT",
    "END:VCALENDAR",
  ].join("\r\n");
  const url = URL.createObjectURL(new Blob([ics], { type: "text/calendar" }));
  const a = document.createElement("a");
  a.href = url;
  a.download = "interview.ics";
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function Booked({
  title,
  at,
  where,
}: {
  title: string;
  at: string;
  where: string;
}) {
  return (
    <div className="mt-3 rounded-md border border-line px-3 py-2.5">
      <p className="text-xs font-medium text-ink-3">Interview</p>
      <p className="mt-0.5 text-sm font-medium">{kigaliTime(at)}</p>
      <p className="text-sm text-ink-2">
        <Where where={where} />
      </p>
      <button
        type="button"
        className="btn btn-ghost btn-sm mt-2 -ml-2"
        onClick={() => downloadCalendar(title, at, where)}
      >
        Add to calendar
      </button>
    </div>
  );
}

/** For the poster, on a shortlisted applicant: offer times, see the answer, offer new ones. */
export function PosterInterview({
  application,
  title,
  onSaved,
}: {
  application: ReviewedApplication;
  title: string;
  onSaved: (updated: ReviewedApplication) => void;
}) {
  const options = application.interviewOptions ?? [];
  const asked = application.interviewAskedOther != null;
  const [open, setOpen] = useState(false);
  const [times, setTimes] = useState(["", "", ""]);
  const [where, setWhere] = useState(application.interviewWhere ?? "");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  if (application.status !== "SHORTLISTED" && !application.interviewAt)
    return null;
  const settled = application.status !== "SHORTLISTED";
  const name = application.applicantName || "They";

  async function submit(event: FormEvent) {
    event.preventDefault();
    const chosen = times
      .filter(Boolean)
      .map((t) => new Date(`${t}:00${KIGALI_OFFSET}`).toISOString());
    if (chosen.length === 0) {
      setError("Add at least one time.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      onSaved(await proposeInterview(application.id, chosen, where));
      setOpen(false);
      setTimes(["", "", ""]);
    } catch (e) {
      setError(
        e instanceof Error ? e.message : "Could not send the interview times",
      );
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="mt-3">
      {application.interviewAt && application.interviewWhere && (
        <Booked
          title={`Interview: ${name} for ${title}`}
          at={application.interviewAt}
          where={application.interviewWhere}
        />
      )}
      {options.length > 0 && (
        <p className="rounded-md bg-paper px-3 py-2 text-xs text-ink-2">
          Waiting for {name} to pick: {options.map(kigaliTime).join(" · ")}.
        </p>
      )}
      {asked && options.length === 0 && !application.interviewAt && (
        <p className="rounded-md bg-paper px-3 py-2 text-xs text-ink-2">
          {name} can&apos;t make those times and asked for others
          {application.interviewAskedOther
            ? `: “${application.interviewAskedOther}”`
            : "."}
        </p>
      )}
      {!settled && !open && (
        <button
          type="button"
          className="btn btn-secondary btn-sm mt-2"
          onClick={() => setOpen(true)}
        >
          {options.length || application.interviewAt || asked
            ? "Offer new times"
            : "Set up an interview"}
        </button>
      )}
      {!settled && open && (
        <form
          onSubmit={submit}
          className="mt-2 space-y-3 rounded-md border border-line p-3"
        >
          <fieldset>
            <legend className="text-xs font-medium text-ink-2">
              Up to three times, in Kigali time
            </legend>
            <div className="mt-1.5 grid gap-2 sm:grid-cols-3">
              {times.map((t, i) => (
                <input
                  key={i}
                  type="datetime-local"
                  aria-label={`Time ${i + 1}`}
                  value={t}
                  onChange={(e) =>
                    setTimes((all) =>
                      all.map((x, j) => (j === i ? e.target.value : x)),
                    )
                  }
                  className="input"
                />
              ))}
            </div>
          </fieldset>
          <label className="block">
            <span className="text-xs font-medium text-ink-2">
              Where: a place, or a call link
            </span>
            <input
              value={where}
              onChange={(e) => setWhere(e.target.value)}
              maxLength={200}
              required
              placeholder="Our office, KN 4 Ave, or https://meet…"
              className="input mt-1.5"
            />
          </label>
          {error && <p className="text-xs text-danger">{error}</p>}
          <div className="flex justify-end gap-2">
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={() => setOpen(false)}
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={busy}
              className="btn btn-primary btn-sm"
            >
              Send times
            </button>
          </div>
        </form>
      )}
    </div>
  );
}

/** For the applicant: pick a time, or say none work. */
export function ApplicantInterview({
  application,
  posterName,
  title,
  onSaved,
}: {
  application: OpportunityApplication;
  posterName: string;
  title: string;
  onSaved: () => void;
}) {
  const options = application.interviewOptions ?? [];
  const [declining, setDeclining] = useState(false);
  const [note, setNote] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function answer(time: string | null) {
    setBusy(true);
    setError("");
    try {
      await replyToInterview(application.id, time, time ? undefined : note);
      onSaved();
    } catch (e) {
      setError(
        e instanceof Error ? e.message : "Could not answer the interview",
      );
    } finally {
      setBusy(false);
    }
  }

  if (application.interviewAt && application.interviewWhere) {
    return (
      <Booked
        title={`Interview with ${posterName}: ${title}`}
        at={application.interviewAt}
        where={application.interviewWhere}
      />
    );
  }
  if (application.status !== "SHORTLISTED") return null;
  if (options.length === 0) {
    return application.interviewAskedOther != null ? (
      <p className="mt-3 rounded-md bg-paper px-3 py-2 text-xs text-ink-2">
        You asked {posterName} for other interview times. They&apos;ll send new
        ones here.
      </p>
    ) : null;
  }

  return (
    <div className="mt-3 rounded-md border border-line p-3">
      <p className="text-sm font-medium">
        {posterName} would like to interview you
      </p>
      {application.interviewWhere && (
        <p className="mt-0.5 text-xs text-ink-2">
          Where: <Where where={application.interviewWhere} />
        </p>
      )}
      <p className="mt-2 text-xs text-ink-3">
        Pick the time that works for you.
      </p>
      <div className="mt-1.5 flex flex-wrap gap-2">
        {options.map((t) => (
          <button
            key={t}
            type="button"
            disabled={busy}
            onClick={() => answer(t)}
            className="btn btn-secondary btn-sm"
          >
            {kigaliTime(t)}
          </button>
        ))}
      </div>
      {!declining ? (
        <button
          type="button"
          className="btn btn-ghost btn-sm mt-2 -ml-2"
          onClick={() => setDeclining(true)}
        >
          None of these work
        </button>
      ) : (
        <div className="mt-3 space-y-2">
          <label className="block">
            <span className="text-xs font-medium text-ink-2">
              When are you free? (optional)
            </span>
            <input
              value={note}
              onChange={(e) => setNote(e.target.value)}
              maxLength={300}
              placeholder="Weekdays after 16:00"
              className="input mt-1.5"
            />
          </label>
          <div className="flex justify-end gap-2">
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={() => setDeclining(false)}
            >
              Cancel
            </button>
            <button
              type="button"
              disabled={busy}
              onClick={() => answer(null)}
              className="btn btn-primary btn-sm"
            >
              Ask for other times
            </button>
          </div>
        </div>
      )}
      {error && <p className="mt-2 text-xs text-danger">{error}</p>}
    </div>
  );
}
