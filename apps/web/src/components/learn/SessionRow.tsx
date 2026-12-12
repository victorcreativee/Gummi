import Link from "next/link";
import DateStub from "./DateStub";
import LocalTime from "../ui/LocalTime";
import Badge from "../ui/Badge";
import type { LearningSession } from "../../lib/api";
import { categoryLabel, formatDuration, formatPrice, sessionFormatLabel } from "../../lib/format";

const FEW_SEATS = 3;

export default function SessionRow({ session }: { session: LearningSession }) {
  const seatsLeft = Math.max(session.capacity - session.seatsTaken, 0);
  const over = session.past || session.cancelled;
  return (
    <li>
      <Link href={`/learn/${session.id}`} className="flex h-full hover:bg-paper">
        <DateStub iso={session.startsAt} muted={over} />

        <div className="flex min-w-0 flex-1 flex-col px-4 py-4">
          <div className="flex items-baseline justify-between gap-4">
            <p className="text-xs text-ink-3 tabular-nums">
              <LocalTime iso={session.startsAt} options={{ hour: "numeric", minute: "2-digit" }} /> ·{" "}
              {formatDuration(session.durationMinutes)}
            </p>
            <p className="shrink-0 font-semibold tabular-nums">{formatPrice(session.price, session.currency)}</p>
          </div>
          <p className={`mt-1 font-medium ${over ? "text-ink-2" : ""}`}>{session.title}</p>
          <p className="mt-1 line-clamp-2 text-sm text-ink-2">{session.summary}</p>
          <div className="mt-auto flex flex-wrap items-center justify-between gap-x-4 gap-y-1 pt-3 text-xs text-ink-3">
            <span>
              {sessionFormatLabel(session.format)} · {categoryLabel(session.careerCategory)} · With{" "}
              {session.hostName}
            </span>
            {session.cancelled ? (
              <Badge tone="danger">Cancelled</Badge>
            ) : session.past ? (
              <span>Ended</span>
            ) : !session.open ? (
              <span>In progress</span>
            ) : seatsLeft === 0 ? (
              <span>Full</span>
            ) : (
              <span className={`tabular-nums ${seatsLeft <= FEW_SEATS ? "font-medium text-warn" : ""}`}>
                {seatsLeft} {seatsLeft === 1 ? "seat" : "seats"} left
              </span>
            )}
          </div>
        </div>
      </Link>
    </li>
  );
}
