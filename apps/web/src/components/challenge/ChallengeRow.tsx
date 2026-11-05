import Link from "next/link";
import LevelMark from "./LevelMark";
import type { Challenge } from "../../lib/api";
import { categoryLabel, daysUntil, deadlineText } from "../../lib/format";

export default function ChallengeRow({ challenge }: { challenge: Challenge }) {
  const { open, deadline, submissionCount } = challenge;
  const soon = open && deadline != null && daysUntil(deadline) <= 7;
  return (
    <li>
      <Link href={`/challenges/${challenge.id}`} className="flex h-full flex-col px-4 py-4 hover:bg-paper">
        <div className="flex items-center justify-between gap-4">
          <p className="min-w-0 truncate text-xs text-ink-3">{categoryLabel(challenge.careerCategory)}</p>
          <LevelMark level={challenge.level} />
        </div>
        <p className={`mt-1.5 font-medium ${open ? "" : "text-ink-2"}`}>{challenge.title}</p>
        {open && <p className="mt-1 line-clamp-2 text-sm text-ink-2">{challenge.brief}</p>}
        <div className="mt-auto flex flex-wrap justify-between gap-x-4 gap-y-1 pt-3 text-xs text-ink-3">
          <span className="tabular-nums">
            <span className={soon ? "font-medium text-warn" : ""}>{deadlineText(challenge)}</span>
            {" · "}
            {submissionCount === 0
              ? open
                ? "Be the first to submit"
                : "No submissions"
              : `${submissionCount} ${submissionCount === 1 ? "submission" : "submissions"}`}
          </span>
          <span>Set by {challenge.creatorName}</span>
        </div>
      </Link>
    </li>
  );
}
