import type { Challenge } from "../../lib/api";
import { categoryLabel, formatDay, humanize } from "../../lib/format";

/** "Tech Builder · Intermediate · Closes Nov 30, 2026 · 3 submissions" */
export default function ChallengeMeta({ challenge }: { challenge: Challenge }) {
  const parts = [
    categoryLabel(challenge.careerCategory),
    humanize(challenge.level),
    !challenge.open
      ? `Closed ${formatDay(challenge.deadline)}`
      : challenge.deadline
        ? `Closes ${formatDay(challenge.deadline)}`
        : "No deadline",
    `${challenge.submissionCount} ${challenge.submissionCount === 1 ? "submission" : "submissions"}`,
  ];
  return <span className="tabular-nums">{parts.join(" · ")}</span>;
}
