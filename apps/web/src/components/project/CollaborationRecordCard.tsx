import type { CollaborationRecord } from "../../lib/api";

const DIMENSION = {
  reliability: "reliability",
  contribution: "contribution",
  communication: "communication",
  delivery: "delivery",
} as const;

/**
 * What working with someone has looked like, from what happened on their projects. Facts first,
 * then the trend; nothing here is self-reported.
 */
export default function CollaborationRecordCard({
  record,
  firstName,
}: {
  record: CollaborationRecord;
  firstName: string;
}) {
  const lines: { label: string; value: string; detail?: string }[] = [];
  if (record.completedProjects > 0) {
    lines.push({
      label: "Projects finished",
      value: String(record.completedProjects),
      detail:
        record.ledProjects > 0 ? `${record.ledProjects} as lead` : undefined,
    });
  }
  if (record.teammates > 0) {
    lines.push({
      label: "Teammates",
      value: String(record.teammates),
      detail:
        record.workedAgain > 0
          ? `${record.workedAgain} came back for another project`
          : undefined,
    });
  }
  if (record.tasksDone > 0) {
    lines.push({
      label: "Team tasks done",
      value: String(record.tasksDone),
      detail:
        record.onTimeRate !== null
          ? `${Math.round(record.onTimeRate * 100)}% of ${record.datedTasks} with a due date were on time`
          : undefined,
    });
  }
  if (record.activeProjects > 0) {
    lines.push({ label: "In progress", value: String(record.activeProjects) });
  }

  const trend =
    record.recentRating !== null && record.earlierRating !== null
      ? record.recentRating - record.earlierRating
      : null;

  if (lines.length === 0) return null;

  return (
    <div className="mt-4 border-t border-line pt-4">
      <p className="text-xs font-medium text-ink-3">On their projects</p>
      <dl className="mt-2 space-y-2">
        {lines.map((line) => (
          <div key={line.label}>
            <div className="flex justify-between gap-3">
              <dt className="text-ink-2">{line.label}</dt>
              <dd className="font-medium tabular-nums">{line.value}</dd>
            </div>
            {line.detail && <p className="text-xs text-ink-3">{line.detail}</p>}
          </div>
        ))}
      </dl>
      {(trend !== null || record.strongest || record.weakest) && (
        <ul className="mt-3 space-y-1 text-xs text-ink-2">
          {trend !== null && (
            <li>
              {Math.abs(trend) < 0.2
                ? `Teammate ratings have held steady (${record.recentRating!.toFixed(1)} lately).`
                : trend > 0
                  ? `Teammate ratings are rising: ${record.recentRating!.toFixed(1)} on recent projects, up from ${record.earlierRating!.toFixed(1)}.`
                  : `Teammate ratings dipped: ${record.recentRating!.toFixed(1)} on recent projects, down from ${record.earlierRating!.toFixed(1)}.`}
            </li>
          )}
          {record.strongest && (
            <li>
              Teammates rate {firstName}&apos;s {DIMENSION[record.strongest]}{" "}
              highest.
            </li>
          )}
          {record.weakest && (
            <li>Room to grow: {DIMENSION[record.weakest]}.</li>
          )}
        </ul>
      )}
    </div>
  );
}
