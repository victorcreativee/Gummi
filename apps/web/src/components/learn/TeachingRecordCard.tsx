import type { TeachingRecord } from "../../lib/api";
import { formatDate } from "../../lib/format";

/** Public: a host's sessions taught, people taught, ratings, and comments attendees chose to share. */
export default function TeachingRecordCard({
  record,
  name,
}: {
  record: TeachingRecord;
  name?: string | null;
}) {
  if (record.sessionsTaught === 0) return null;
  const first = name?.trim().split(/\s+/)[0] || "This host";
  return (
    <section className="rounded-lg border border-line p-4">
      <h3 className="text-sm font-semibold">{first}&apos;s teaching</h3>
      <p className="mt-1 text-sm text-ink-2 tabular-nums">
        {record.sessionsTaught}{" "}
        {record.sessionsTaught === 1 ? "session" : "sessions"} taught ·{" "}
        {record.peopleTaught} {record.peopleTaught === 1 ? "person" : "people"}
        {record.average != null &&
          ` · rated ${record.average.toFixed(1)} by ${record.ratingCount}`}
      </p>
      {record.comments.length > 0 && (
        <ul className="mt-3 space-y-3">
          {record.comments.map((c, i) => (
            <li key={i} className="text-sm">
              <p className="whitespace-pre-line">“{c.comment}”</p>
              <p className="mt-0.5 text-xs text-ink-3">
                {c.firstName} · {c.sessionTitle} · {formatDate(c.createdAt)}
              </p>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
