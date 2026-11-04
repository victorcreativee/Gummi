import Link from "next/link";
import LocalTime, { DAY_AND_TIME } from "../ui/LocalTime";
import Badge from "../ui/Badge";
import type { LearningSession } from "../../lib/api";
import { categoryLabel, formatDuration, formatPrice, sessionFormatLabel } from "../../lib/format";

export default function SessionRow({ session }: { session: LearningSession }) {
  const seatsLeft = Math.max(session.capacity - session.seatsTaken, 0);
  return (
    <li>
      <Link href={`/learn/${session.id}`} className="flex gap-4 px-4 py-4 hover:bg-paper">
        <div className="min-w-0 flex-1">
          <p className="text-xs text-ink-3">
            <LocalTime iso={session.startsAt} options={DAY_AND_TIME} /> · {formatDuration(session.durationMinutes)}
          </p>
          <p className="mt-1 font-medium">{session.title}</p>
          <p className="mt-1 line-clamp-2 text-sm text-ink-2">{session.summary}</p>
          <p className="mt-2 text-xs text-ink-3">
            {sessionFormatLabel(session.format)} · {categoryLabel(session.careerCategory)} · With{" "}
            {session.hostName}
          </p>
        </div>
        <div className="shrink-0 text-right">
          <p className="font-semibold tabular-nums">{formatPrice(session.priceUsd)}</p>
          <p className="mt-1 text-xs text-ink-3 tabular-nums">
            {session.cancelled ? (
              <Badge tone="danger">Cancelled</Badge>
            ) : session.past ? (
              "Ended"
            ) : !session.open ? (
              "In progress"
            ) : seatsLeft === 0 ? (
              "Full"
            ) : (
              `${seatsLeft} ${seatsLeft === 1 ? "seat" : "seats"} left`
            )}
          </p>
        </div>
      </Link>
    </li>
  );
}
