"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import EmptyPanel from "../ui/EmptyPanel";
import OfferForm from "./OfferForm";
import { mentoring, type MentorshipLine, type MyMentoring as Mine } from "../../lib/api";
import { categoryLabel, formatDate, mentorRecord } from "../../lib/format";
import { useStoredUser } from "../../lib/session";

/** Both sides of someone's mentoring: who's mentoring them, who they mentor, and their offers. */
export default function MyMentoring() {
  const user = useStoredUser();
  const userId = user?.id;
  const [data, setData] = useState<Mine | null>(null);
  const [failed, setFailed] = useState(false);
  const [editing, setEditing] = useState<string | null>(null);

  const load = useCallback(() => {
    if (!userId) return;
    mentoring
      .mine()
      .then((d) => {
        setData(d);
        setFailed(false);
      })
      .catch(() => setFailed(true));
  }, [userId]);

  useEffect(load, [load]);

  if (!user) {
    return (
      <p className="mt-8 rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
        <Link href="/login" className="link font-medium">
          Log in
        </Link>{" "}
        to see your mentoring.
      </p>
    );
  }
  if (failed) return <p className="mt-8 text-sm text-danger">We couldn&apos;t load your mentoring. Try again in a moment.</p>;
  if (!data) return null;

  const asks = data.asMentor.filter((l) => l.mentorship.status === "ASKED");
  const mentees = data.asMentor.filter((l) => l.mentorship.status === "ACTIVE");
  const mentors = data.asMentee.filter((l) => {
    const m = l.mentorship;
    return m.status === "ASKED" || m.status === "ACTIVE" || (m.status === "ENDED" && m.helpful == null);
  });
  const finished = [...data.asMentee, ...data.asMentor].filter(
    (l) => (l.mentorship.status === "ENDED" && !mentors.includes(l)) || (l.mentorship.status === "DECLINED" && l.mentorship.menteeId === userId)
  );
  const free = data.canMentorIn.filter((c) => !data.offers.some((o) => o.offer.career === c));
  const nothing = asks.length + mentees.length + mentors.length + finished.length === 0;

  return (
    <div className="mt-8 space-y-10">
      {asks.length > 0 && (
        <Section title="Asking you to mentor them" count={asks.length}>
          {asks.map((line) => (
            <Row key={line.mentorship.id} line={line} side="mentor" />
          ))}
        </Section>
      )}

      {mentees.length > 0 && (
        <Section title="People you mentor" count={mentees.length}>
          {mentees.map((line) => (
            <Row key={line.mentorship.id} line={line} side="mentor" />
          ))}
        </Section>
      )}

      {mentors.length > 0 && (
        <Section title="Your mentors" count={mentors.length}>
          {mentors.map((line) => (
            <Row key={line.mentorship.id} line={line} side="mentee" />
          ))}
        </Section>
      )}

      {nothing && user.role === "MEMBER" && (
        <EmptyPanel title="No mentors yet">
          Find someone a few steps ahead of you in your field.{" "}
          <Link href="/learn/mentors" className="link">
            Browse mentors
          </Link>
        </EmptyPanel>
      )}

      {(data.canMentorIn.length > 0 || data.offers.length > 0) && (
        <section aria-labelledby="offers">
          <h2 id="offers" className="text-sm font-semibold">
            Mentoring others
          </h2>
          <p className="mt-1 text-sm text-ink-2">
            {user.role === "EXPERT"
              ? "Take a few new members at a time in any field you know."
              : "You're a Professional, so you can mentor new members in your field."}
          </p>
          <div className="mt-4 space-y-3">
            {data.offers.map((card) =>
              editing === card.offer.id ? (
                <OfferForm
                  key={card.offer.id}
                  careers={[card.offer.career]}
                  existing={card}
                  onSaved={() => {
                    setEditing(null);
                    load();
                  }}
                  onCancel={() => setEditing(null)}
                />
              ) : (
                <div key={card.offer.id} className="flex flex-col gap-3 rounded-lg border border-line p-4 sm:flex-row sm:items-center">
                  <div className="min-w-0 flex-1">
                    <p className="flex flex-wrap items-center gap-2 text-sm font-medium">
                      {categoryLabel(card.offer.career)}
                      {!card.offer.open && <Badge tone="neutral">Paused</Badge>}
                    </p>
                    <p className="text-xs text-ink-3">
                      {card.offer.spots - card.spotsLeft} of {card.offer.spots} spots taken · {mentorRecord(card.mentored, card.helped)}
                    </p>
                  </div>
                  <div className="flex shrink-0 gap-2">
                    <Link href={`/learn/mentors/${card.offer.id}`} className="btn btn-ghost btn-sm">
                      View
                    </Link>
                    <button type="button" onClick={() => setEditing(card.offer.id)} className="btn btn-secondary btn-sm">
                      Edit
                    </button>
                  </div>
                </div>
              )
            )}
            {free.length > 0 &&
              data.offers.length < 3 &&
              (editing === "new" || data.offers.length === 0 ? (
                <OfferForm
                  careers={free}
                  onSaved={() => {
                    setEditing(null);
                    load();
                  }}
                  onCancel={data.offers.length > 0 ? () => setEditing(null) : undefined}
                />
              ) : (
                <button type="button" onClick={() => setEditing("new")} className="btn btn-secondary btn-sm">
                  Mentor in another field
                </button>
              ))}
          </div>
        </section>
      )}

      {user.role === "MEMBER" && data.canMentorIn.length === 0 && (
        <p className="text-sm text-ink-3">
          Once you pass Gummi&apos;s checks in a field, you can mentor new members there too.
        </p>
      )}

      {finished.length > 0 && (
        <Section title="Finished" count={finished.length}>
          {finished.map((line) => (
            <Row key={line.mentorship.id} line={line} side={line.mentorship.menteeId === userId ? "mentee" : "mentor"} />
          ))}
        </Section>
      )}
    </div>
  );
}

function Section({ title, count, children }: { title: string; count: number; children: React.ReactNode }) {
  return (
    <section>
      <h2 className="text-sm font-semibold">
        {title} <span className="font-normal text-ink-3 tabular-nums">· {count}</span>
      </h2>
      <ul className="mt-3 divide-y divide-line rounded-lg border border-line">{children}</ul>
    </section>
  );
}

function Row({ line, side }: { line: MentorshipLine; side: "mentor" | "mentee" }) {
  const m = line.mentorship;
  const other = side === "mentor" ? m.menteeName : m.mentorName;
  let status: React.ReactNode;
  switch (m.status) {
    case "ASKED":
      status = side === "mentor" ? <Badge tone="warn">Waiting for you</Badge> : <Badge tone="neutral">Asked</Badge>;
      break;
    case "ACTIVE":
      status = <Badge tone="ok">Going on</Badge>;
      break;
    case "DECLINED":
      status = <Badge tone="neutral">Not this time</Badge>;
      break;
    default:
      status = side === "mentee" && m.helpful == null ? <Badge tone="warn">Say how it went</Badge> : <Badge tone="neutral">Ended</Badge>;
  }
  const detail =
    m.status === "ACTIVE"
      ? line.lastCheckIn
        ? `Last check-in ${formatDate(line.lastCheckIn)}`
        : "No check-ins yet"
      : m.status === "ASKED"
        ? `Asked ${formatDate(m.askedAt)}`
        : m.endedAt
          ? `${m.status === "DECLINED" ? "Answered" : "Ended"} ${formatDate(m.endedAt)}`
          : "";

  return (
    <li>
      <Link href={`/learn/mentoring/${m.id}`} className="flex items-center gap-3 px-4 py-3 hover:bg-paper">
        <Avatar name={other || undefined} size={28} />
        <div className="min-w-0 flex-1">
          <p className="truncate text-sm font-medium">{other || "Gummi member"}</p>
          <p className="truncate text-xs text-ink-3">
            {categoryLabel(m.career)}
            {detail ? ` · ${detail}` : ""}
          </p>
        </div>
        <span className="shrink-0">{status}</span>
      </Link>
    </li>
  );
}
