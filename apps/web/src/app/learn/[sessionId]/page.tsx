import Link from "next/link";
import SaveButton from "../../../components/ui/SaveButton";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import {
  DetailCrumb,
  DetailMissing,
  DetailTitle,
  PersonLink,
  Property,
  SectionTitle,
} from "../../../components/ui/Detail";
import DateStub from "../../../components/learn/DateStub";
import SessionPanel from "../../../components/learn/SessionPanel";
import Avatar from "../../../components/ui/Avatar";
import Badge from "../../../components/ui/Badge";
import LocalTime from "../../../components/ui/LocalTime";
import { ArrowLeftIcon, TargetIcon } from "../../../components/ui/Icons";
import {
  getChallenge,
  getLearningSession,
  getSessionSeats,
  getTeachingRecord,
  type Seat,
} from "../../../lib/api";
import AfterSession from "../../../components/learn/AfterSession";
import TeachingRecordCard from "../../../components/learn/TeachingRecordCard";
import {
  categoryLabel,
  formatDuration,
  formatPrice,
  sessionFormatLabel,
} from "../../../lib/format";

type SessionPageProps = {
  params: Promise<{ sessionId: string }>;
};

export default async function SessionPage({ params }: SessionPageProps) {
  const { sessionId } = await params;
  const [session, seats] = await Promise.all([
    getLearningSession(sessionId).catch(() => null),
    getSessionSeats(sessionId).catch((): Seat[] => []),
  ]);
  const [challenge, record] = await Promise.all([
    session?.challengeId
      ? getChallenge(session.challengeId).catch(() => null)
      : null,
    session ? getTeachingRecord(session.hostId).catch(() => null) : null,
  ]);

  const crumb = (
    <DetailCrumb href="/learn" section="Learn" title={session?.title} />
  );

  if (!session) {
    return (
      <WorkspaceShell active="learn" title={crumb}>
        <DetailMissing thing="session" href="/learn" back="All sessions" />
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <article className="page-detail">
        <div className="flex items-center justify-between gap-3">
          <Link href="/learn" className="btn btn-ghost btn-sm -ml-2.5">
            <ArrowLeftIcon size={14} /> All sessions
          </Link>
          <SaveButton
            kind="SESSION"
            targetId={session.id}
            title={session.title}
          />
        </div>

        <div className="detail-grid mt-10">
          <DetailTitle
            eyebrow={`${sessionFormatLabel(session.format)} / ${categoryLabel(session.careerCategory)}`}
          >
            {session.title}
          </DetailTitle>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <div className="flex overflow-hidden rounded-lg border border-line">
                <DateStub
                  iso={session.startsAt}
                  muted={session.past || session.cancelled}
                />
                <div className="flex min-w-0 flex-1 items-center justify-between gap-3 px-4 py-3">
                  <div className="min-w-0">
                    <p className="font-medium tabular-nums">
                      <LocalTime
                        iso={session.startsAt}
                        options={{ hour: "numeric", minute: "2-digit" }}
                      />
                    </p>
                    <p className="text-xs text-ink-3">
                      {formatDuration(session.durationMinutes)}, your time
                    </p>
                    {(session.cancelled || session.past) && (
                      <p className="mt-1.5">
                        {session.cancelled ? (
                          <Badge tone="danger">Cancelled</Badge>
                        ) : (
                          <Badge>Ended</Badge>
                        )}
                      </p>
                    )}
                  </div>
                  <p className="shrink-0 text-xl font-semibold tabular-nums">
                    {formatPrice(session.price, session.currency)}
                  </p>
                </div>
              </div>

              <div className="mt-3">
                <SessionPanel session={session} seats={seats} />
              </div>

              <dl className="mt-4 border-y border-line py-3">
                <Property label="With">
                  <PersonLink id={session.hostId} name={session.hostName} />
                </Property>
                <Property label="Seats">
                  <span className="tabular-nums">
                    {session.seatsTaken} of {session.capacity} taken
                  </span>
                </Property>
              </dl>
              {record && (
                <div className="mt-4">
                  <TeachingRecordCard record={record} name={session.hostName} />
                </div>
              )}
            </div>
          </aside>

          <div className="min-w-0">
            <p className="mt-8 text-[17px] leading-8 whitespace-pre-line text-ink">
              {session.summary}
            </p>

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
                    Build it after the session. Your submission becomes proof,
                    reviewed by peers and Experts.
                  </p>
                </div>
              </Link>
            )}

            <AfterSession sessionId={session.id} />

            <section className="mt-16 border-t border-line pt-10">
              <SectionTitle count={seats.length}>
                {session.past && !session.cancelled
                  ? "Who came"
                  : "Who’s coming"}
              </SectionTitle>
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
                <p className="mt-4 text-sm text-ink-3">
                  Be the first to take a seat.
                </p>
              )}
            </section>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}
