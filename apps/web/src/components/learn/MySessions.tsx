"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import LocalTime, { DAY_AND_TIME } from "../ui/LocalTime";
import Badge from "../ui/Badge";
import { getLearningSessions, getUserLearning, type LearningSession } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

type Mine = { session: LearningSession; hosting: boolean };

/** Sessions the viewer has a seat in or is hosting, until they end. */
export default function MySessions() {
  const user = useStoredUser();
  const userId = user?.id;
  const [mine, setMine] = useState<Mine[]>([]);

  useEffect(() => {
    if (!userId) return;
    Promise.all([
      getUserLearning(userId).catch((): LearningSession[] => []),
      getLearningSessions({ hostId: userId }).catch((): LearningSession[] => []),
    ]).then(([seated, hosted]) => {
      const all = [
        ...hosted.map((session) => ({ session, hosting: true })),
        ...seated.map((session) => ({ session, hosting: false })),
      ];
      setMine(
        all
          .filter(({ session }) => !session.past)
          .sort((a, b) => a.session.startsAt.localeCompare(b.session.startsAt))
      );
    });
  }, [userId]);

  if (mine.length === 0) return null;

  return (
    <section className="mt-8">
      <h2 className="text-sm font-semibold">Your sessions</h2>
      <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
        {mine.map(({ session, hosting }) => (
          <li key={session.id}>
            <Link href={`/learn/${session.id}`} className="flex items-center gap-4 px-4 py-3 hover:bg-paper">
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium">{session.title}</p>
                <p className="mt-0.5 text-xs text-ink-3">
                  <LocalTime iso={session.startsAt} options={DAY_AND_TIME} />
                  {hosting ? ` · ${session.seatsTaken} of ${session.capacity} seats taken` : ` · With ${session.hostName}`}
                </p>
              </div>
              {session.cancelled ? (
                <Badge tone="danger">Cancelled</Badge>
              ) : !session.open ? (
                <Badge tone="ok" dot>In progress</Badge>
              ) : (
                <Badge tone={hosting ? "brand" : "neutral"}>{hosting ? "Hosting" : "Seat reserved"}</Badge>
              )}
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}
