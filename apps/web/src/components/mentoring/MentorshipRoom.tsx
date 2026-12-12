"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useState } from "react";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import { CheckIcon } from "../ui/Icons";
import MessageButton from "../messages/MessageButton";
import { mentoring, type MentorshipDetail } from "../../lib/api";
import { categoryLabel, formatDate } from "../../lib/format";
import { useStoredUser } from "../../lib/session";

/** One mentorship, for the two people in it: the ask, the notes they keep, and how it ended. */
export default function MentorshipRoom({ id }: { id: string }) {
  const user = useStoredUser();
  const userId = user?.id;
  const [data, setData] = useState<MentorshipDetail | null>(null);
  const [missing, setMissing] = useState(false);
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    if (!userId) return;
    mentoring
      .detail(id)
      .then(setData)
      .catch(() => setMissing(true));
  }, [userId, id]);

  useEffect(load, [load]);

  async function run(action: () => Promise<unknown>, after?: () => void) {
    setBusy(true);
    setMessage("");
    try {
      await action();
      if (after) after();
      else load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
    } finally {
      setBusy(false);
    }
  }

  if (!user) {
    return (
      <p className="mt-8 rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
        <Link href="/login" className="link font-medium">
          Log in
        </Link>{" "}
        to open this mentorship.
      </p>
    );
  }
  if (missing) {
    return (
      <p className="mt-8 rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
        We couldn&apos;t find that mentorship. It may have been taken back.{" "}
        <Link href="/learn/mentoring" className="link font-medium">
          Your mentoring
        </Link>
      </p>
    );
  }
  if (!data) return null;

  const { mentorship: m, mentor, menteeWork } = data;
  const otherId = mentor ? m.menteeId : m.mentorId;
  const otherName = (mentor ? m.menteeName : m.mentorName) || "Gummi member";
  const first = otherName.split(" ")[0];
  const error = message && (
    <p role="alert" className="mt-3 text-sm text-danger">
      {message}
    </p>
  );

  return (
    <div className="mt-8">
      <header className="flex flex-col gap-4 sm:flex-row sm:items-center">
        <div className="flex min-w-0 flex-1 items-center gap-3">
          <Avatar name={otherName} size={40} />
          <div className="min-w-0">
            <h1 className="truncate text-xl font-semibold">
              <Link href={`/profile/${otherId}`} className="hover:underline">
                {otherName}
              </Link>
            </h1>
            <p className="text-sm text-ink-3">
              {mentor
                ? m.status === "ASKED"
                  ? "Asked you to mentor them"
                  : m.status === "ENDED"
                    ? "You mentored them"
                    : "You're mentoring them"
                : m.status === "ACTIVE"
                  ? "Your mentor"
                  : m.status === "ENDED"
                    ? "Mentored you"
                    : "You asked them to mentor you"}{" "}
              in {categoryLabel(m.career)}
            </p>
          </div>
        </div>
        <div className="flex shrink-0 items-center gap-2">
          <StatusBadge status={m.status} />
          {m.status === "ACTIVE" && <MessageButton userId={otherId} name={otherName} />}
        </div>
      </header>

      <section className="mt-8 rounded-lg border border-line p-5">
        <p className="text-xs font-medium text-ink-3">
          {mentor ? `What ${first} is working towards` : "What you asked for"} · {formatDate(m.askedAt)}
        </p>
        <p className="mt-2 text-sm whitespace-pre-line text-ink-2">{m.goal}</p>
        {m.proofId && (
          <Link href={`/proofs/${m.proofId}`} className="btn btn-ghost btn-sm mt-3 -ml-2.5">
            See the work {mentor ? "they" : "you"} shared
          </Link>
        )}
      </section>

      {m.status === "ASKED" && mentor && (
        <section className="mt-6 rounded-lg border border-clay/40 p-5">
          <h2 className="text-sm font-semibold">Will you mentor {first}?</h2>
          <p className="mt-1 text-sm text-ink-2">
            Say yes and you can message each other and keep check-ins here. Say no and {first} is pointed to other mentors.
          </p>
          {error}
          <div className="mt-4 flex justify-end gap-2">
            <button type="button" disabled={busy} onClick={() => run(() => mentoring.answer(m.id, false))} className="btn btn-ghost btn-sm">
              Not this time
            </button>
            <button type="button" disabled={busy} onClick={() => run(() => mentoring.answer(m.id, true))} className="btn btn-primary btn-sm">
              Say yes
            </button>
          </div>
        </section>
      )}

      {m.status === "ASKED" && !mentor && (
        <section className="mt-6 flex flex-col gap-3 rounded-lg border border-line p-4 sm:flex-row sm:items-center sm:justify-between">
          <p className="text-sm text-ink-2">Waiting for {first} to answer. You&apos;ll get a notification.</p>
          <button
            type="button"
            disabled={busy}
            onClick={() => {
              if (window.confirm(`Take your ask back? ${first} won't see it any more.`)) {
                run(() => mentoring.withdraw(m.id), () => (window.location.href = "/learn/mentoring"));
              }
            }}
            className="btn btn-ghost btn-sm shrink-0"
          >
            Take it back
          </button>
          {error}
        </section>
      )}

      {m.status === "DECLINED" && (
        <section className="mt-6 flex flex-col gap-3 rounded-lg border border-line p-4 sm:flex-row sm:items-center sm:justify-between">
          <p className="text-sm text-ink-2">
            {first} couldn&apos;t take you on this time. It&apos;s usually about time, not about you.
          </p>
          <Link href={`/learn/mentors?career=${m.career}`} className="btn btn-secondary btn-sm shrink-0">
            Other mentors
          </Link>
        </section>
      )}

      {(m.status === "ACTIVE" || m.status === "ENDED") && (
        <CheckIns data={data} userId={userId!} onAdded={load} />
      )}

      {m.status === "ENDED" && !mentor && m.helpful == null && <Feedback id={m.id} name={first} onSent={load} />}
      {m.status === "ENDED" && m.helpful != null && (
        <p className="mt-6 text-sm text-ink-2">
          {mentor ? `${first} said this mentorship ${m.helpful ? "helped" : "didn't help much"}.` : `You said it ${m.helpful ? "helped" : "didn't help much"}.`}
          {m.thanks && <span className="mt-2 block whitespace-pre-line text-ink-3">“{m.thanks}”</span>}
        </p>
      )}

      {menteeWork.length > 0 && m.status !== "DECLINED" && (
        <section className="mt-10">
          <h2 className="text-sm font-semibold">{mentor ? `${first}'s work` : "Your work"}</h2>
          <p className="mt-1 text-sm text-ink-2">
            {mentor ? "What they've posted on Gummi, newest first." : "What your mentor sees of your work, newest first."}
          </p>
          <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
            {menteeWork.map((w) => (
              <li key={w.id}>
                <Link href={`/proofs/${w.id}`} className="flex items-center gap-3 px-4 py-3 hover:bg-paper">
                  <span className="min-w-0 flex-1 truncate text-sm">{w.title}</span>
                  {w.sinceStart && m.status !== "ASKED" && <Badge tone="brand">Since you started</Badge>}
                  {w.verified && <Badge tone="ok">Verified</Badge>}
                </Link>
              </li>
            ))}
          </ul>
        </section>
      )}

      {m.status === "ACTIVE" && (
        <div className="mt-10 flex justify-end border-t border-line pt-6">
          <EndButton id={m.id} mentor={mentor} name={first} onEnded={load} />
        </div>
      )}
    </div>
  );
}

function StatusBadge({ status }: { status: MentorshipDetail["mentorship"]["status"] }) {
  if (status === "ACTIVE") return <Badge tone="ok">Going on</Badge>;
  if (status === "ASKED") return <Badge tone="warn">Asked</Badge>;
  if (status === "DECLINED") return <Badge tone="neutral">Not this time</Badge>;
  return <Badge tone="neutral">Ended</Badge>;
}

function CheckIns({ data, userId, onAdded }: { data: MentorshipDetail; userId: string; onAdded: () => void }) {
  const { mentorship: m, checkIns } = data;
  const [note, setNote] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  async function add(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setMessage("");
    try {
      await mentoring.checkIn(m.id, note);
      setNote("");
      onAdded();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't save the check-in");
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="mt-10">
      <h2 className="text-sm font-semibold">
        Check-ins{checkIns.length > 0 && <span className="font-normal text-ink-3 tabular-nums"> · {checkIns.length}</span>}
      </h2>
      <p className="mt-1 text-sm text-ink-2">After you talk, write down what you covered and what comes next. Only the two of you see these.</p>
      {checkIns.length > 0 && (
        <ol className="mt-4 space-y-4">
          {checkIns.map((c) => (
            <li key={c.id} className="border-l-2 border-line pl-4">
              <p className="text-xs text-ink-3">
                {c.authorId === userId ? "You" : c.authorName || "Gummi member"} · {formatDate(c.createdAt)}
              </p>
              <p className="mt-1 text-sm whitespace-pre-line text-ink-2">{c.note}</p>
            </li>
          ))}
        </ol>
      )}
      {m.status === "ACTIVE" && (
        <form onSubmit={add} className="mt-4 space-y-2">
          <label htmlFor="checkin-note" className="sr-only">
            New check-in
          </label>
          <textarea
            id="checkin-note"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            required
            minLength={10}
            maxLength={1000}
            rows={3}
            placeholder="We looked at the storyboard. Next: tighten the opening shot and send the draft by Friday."
            className="textarea"
          />
          {message && (
            <p role="alert" className="text-sm text-danger">
              {message}
            </p>
          )}
          <div className="flex justify-end">
            <button disabled={busy || note.trim().length < 10} className="btn btn-secondary btn-sm">
              {busy ? "Saving…" : "Add check-in"}
            </button>
          </div>
        </form>
      )}
    </section>
  );
}

function EndButton({ id, mentor, name, onEnded }: { id: string; mentor: boolean; name: string; onEnded: () => void }) {
  const [message, setMessage] = useState("");

  async function end() {
    const question = mentor
      ? `End your mentorship with ${name}? Your check-ins stay, and ${name} can say whether it helped.`
      : `End your mentorship with ${name}? Your check-ins stay, and you can say whether it helped.`;
    if (!window.confirm(question)) return;
    try {
      await mentoring.end(id);
      onEnded();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't end the mentorship");
    }
  }

  return (
    <div className="text-right">
      <button type="button" onClick={end} className="btn btn-ghost btn-sm">
        End the mentorship
      </button>
      {message && (
        <p role="alert" className="mt-2 text-sm text-danger">
          {message}
        </p>
      )}
    </div>
  );
}

function Feedback({ id, name, onSent }: { id: string; name: string; onSent: () => void }) {
  const [helpful, setHelpful] = useState<boolean | null>(null);
  const [thanks, setThanks] = useState("");
  const [share, setShare] = useState(true);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  async function send(event: FormEvent) {
    event.preventDefault();
    if (helpful == null) return;
    setBusy(true);
    setMessage("");
    try {
      await mentoring.end(id, { helpful, thanks: thanks.trim() || undefined, thanksPublic: share });
      onSent();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't send it");
    } finally {
      setBusy(false);
    }
  }

  return (
    <form onSubmit={send} className="mt-8 space-y-4 rounded-lg border border-clay/40 p-5">
      <div>
        <h2 className="text-sm font-semibold">Did {name}&apos;s mentoring help?</h2>
        <p className="mt-1 text-sm text-ink-2">
          Only you can answer this. It becomes part of {name}&apos;s record, which is how new members choose a mentor.
        </p>
      </div>
      <div className="flex gap-2" role="radiogroup" aria-label="Did it help?">
        {[
          { value: true, label: "Yes, it helped" },
          { value: false, label: "Not really" },
        ].map((o) => (
          <button
            key={o.label}
            type="button"
            role="radio"
            aria-checked={helpful === o.value}
            onClick={() => setHelpful(o.value)}
            className={`btn btn-sm ${helpful === o.value ? "btn-primary" : "btn-secondary"}`}
          >
            {helpful === o.value && <CheckIcon size={14} />}
            {o.label}
          </button>
        ))}
      </div>
      {helpful && (
        <div>
          <label htmlFor="mentor-thanks" className="label">
            A word for {name} <span className="font-normal text-ink-3">(optional)</span>
          </label>
          <textarea
            id="mentor-thanks"
            value={thanks}
            onChange={(e) => setThanks(e.target.value)}
            maxLength={400}
            rows={3}
            placeholder="What changed for you because of it."
            className="textarea"
          />
          {thanks.trim() && (
            <label className="mt-2 flex items-center gap-2 text-sm text-ink-2">
              <input type="checkbox" checked={share} onChange={(e) => setShare(e.target.checked)} />
              Show it on {name}&apos;s mentor page, with my first name
            </label>
          )}
        </div>
      )}
      {message && (
        <p role="alert" className="text-sm text-danger">
          {message}
        </p>
      )}
      <div className="flex justify-end">
        <button disabled={busy || helpful == null} className="btn btn-primary btn-sm">
          {busy ? "Sending…" : "Send"}
        </button>
      </div>
    </form>
  );
}
