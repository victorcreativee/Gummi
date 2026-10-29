import type { Reputation } from "../../lib/api";

const CRITERIA = [
  ["reliability", "Reliability"],
  ["contribution", "Contribution"],
  ["communication", "Communication"],
  ["delivery", "Delivery"],
] as const;

/** Averages of every teammate rating someone has received. */
export default function ReputationCard({ reputation }: { reputation: Reputation | null }) {
  if (!reputation || reputation.ratingCount === 0 || reputation.overall === null) {
    return (
      <p className="mt-2 leading-6 text-ink-3">
        No teammate ratings yet. They arrive when a project is completed.
      </p>
    );
  }

  return (
    <div className="mt-3">
      <p className="flex items-baseline gap-1.5">
        <span className="text-2xl font-semibold tabular-nums">{reputation.overall.toFixed(1)}</span>
        <span className="text-ink-3">/ 5</span>
      </p>
      <p className="text-xs text-ink-3">
        From {reputation.ratingCount} {reputation.ratingCount === 1 ? "rating" : "ratings"} across{" "}
        {reputation.projectCount} {reputation.projectCount === 1 ? "project" : "projects"}
      </p>
      <dl className="mt-4 space-y-2.5">
        {CRITERIA.map(([key, label]) => {
          const value = reputation[key] ?? 0;
          return (
            <div key={key}>
              <div className="flex justify-between text-xs">
                <dt className="text-ink-2">{label}</dt>
                <dd className="tabular-nums">{value.toFixed(1)}</dd>
              </div>
              <div className="mt-1 h-1 rounded-full bg-paper-2">
                <div className="h-1 rounded-full bg-brand" style={{ width: `${(value / 5) * 100}%` }} />
              </div>
            </div>
          );
        })}
      </dl>
    </div>
  );
}
