import Link from "next/link";
import type { ReactNode } from "react";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import SessionPanel from "../../../components/learn/SessionPanel";
import Avatar from "../../../components/ui/Avatar";
import Badge from "../../../components/ui/Badge";
import LocalTime, { DAY_AND_TIME } from "../../../components/ui/LocalTime";
import { ArrowLeftIcon, TargetIcon } from "../../../components/ui/Icons";
import { getChallenge, getLearningSession, getSessionSeats, type Seat } from "../../../lib/api";
import {
  categoryLabel,
  formatDuration,
  formatPrice,
  sessionFormatLabel,
} from "../../../lib/format";

type SessionPageProps = {
  params: Promise<{ sessionId: string }>;
};

function Property({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="grid grid-cols-[120px_1fr] items-start gap-3 py-1.5 text-sm sm:grid-cols-[160px_1fr] lg:grid-cols-[96px_1fr]">
      <dt className="pt-0.5 text-ink-3">{label}</dt>
      <dd className="min-w-0 text-ink">{children}</dd>
    </div>
  );
}

export default async function SessionPage({ params }: SessionPageProps) {
  const { sessionId } = await params;
  const [session, seats] = await Promise.all([
    getLearningSession(sessionId).catch(() => null),
    getSessionSeats(sessionId).catch((): Seat[] => []),
  ]);
  const challenge = session?.challengeId
    ? await getChallenge(session.challengeId).catch(() => null)
    : null;

  const crumb = (
    <span>
      <Link href="/learn" className="text-ink-3 hover:text-ink">
        Learn
      </Link>
      {session && (
        <>
          <span className="text-ink-3"> / </span>
          {session.title}
        </>
      )}
    </span>
  );

  if (!session) {
    return (
      <WorkspaceShell active="learn" title={crumb}>
        <section className="mx-auto max-w-md px-4 py-24 text-center">
          <p className="font-serif text-4xl italic">Hmm.</p>
          <h1 className="mt-4 text-xl font-semibold">We couldn&apos;t find that session</h1>
          <p className="mt-2 text-sm text-ink-2">The link may be incomplete.</p>
          <Link href="/learn" className="btn btn-primary mt-6">
            All sessions
          </Link>
        </section>
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <article className="page-detail">
        <Link href="/learn" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All sessions
        </Link>

        <div className="detail-grid mt-10">
          <header className="min-w-0">
            <p className="eyebrow">
              {sessionFormatLabel(session.format)} / {categoryLabel(session.careerCategory)}
            </p>
            <h1 className="mt-2 text-4xl leading-tight font-semibold tracking-tight md:text-[44px]">
              {session.title}
            </h1>
          </header>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <dl className="border-y border-line py-3">
                <Property label="With">{session.hostName}</Property>
                <Property label="When">
                  <LocalTime iso={session.startsAt} options={DAY_AND_TIME} />
                  <span className="text-ink-3"> · {formatDuration(session.durationMinutes)}</span>
                  {session.cancelled ? (
                    <span className="ml-2">
                      <Badge tone="danger">Cancelled</Badge>
                    </span>
                  ) : session.past ? (
                    <span className="ml-2">
                      <Badge>Ended</Badge>
                    </span>
                  ) : null}
                </Property>
                <Property label="Price">{formatPrice(session.priceUsd)}</Property>
                <Property label="Seats">
                  <span className="tabular-nums">
                    {session.seatsTaken} of {session.capacity} taken
                  </span>
                </Property>
              </dl>
            </div>
          </aside>

          <div className="min-w-0">
            <p className="mt-10 text-[17px] leading-8 whitespace-pre-line text-ink">{session.summary}</p>

            {challenge && (
              <Link
                href={`/challenges/${challenge.id}`}
                className="mt-10 flex gap-3 rounded-lg border border-line p-4 hover:bg-paper"
              >
                <TargetIcon size={18} className="mt-0.5 shrink-0 text-brand" />
                <div>
                  <p className="text-xs text-ink-3">Practice challenge</p>
                  <p className="mt-0.5 font-medium">{challenge.title}</p>
                  <p className="mt-0.5 text-sm text-ink-2">
                    Build it after the session. Your submission becomes proof, reviewed by peers and
                    Experts.
                  </p>
                </div>
              </Link>
            )}

            <section className="mt-16 border-t border-line pt-10">
              <h2 className="text-lg font-semibold tracking-tight">
                Who&apos;s coming <span className="font-normal text-ink-3">{seats.length}</span>
              </h2>
              {seats.length > 0 ? (
                <ul className="mt-4 flex flex-wrap gap-2">
                  {seats.map((seat) => (
                    <li key={seat.id}>
                      <Link
                        href={`/profile/${seat.userId}`}
                        className="flex items-center gap-2 rounded-md border border-line py-1 pr-3 pl-1 text-sm hover:bg-paper"
                      >
                        <Avatar name={seat.name} size={22} />
                        {seat.name}
                      </Link>
                    </li>
                  ))}
                </ul>
              ) : (
                <p className="mt-4 text-sm text-ink-3">Be the first to take a seat.</p>
              )}

              <div className="mt-6">
                <SessionPanel session={session} seats={seats} />
              </div>
            </section>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}
