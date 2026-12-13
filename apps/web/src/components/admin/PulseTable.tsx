"use client";

import { useEffect, useState } from "react";
import { admin, type AdminPulse } from "../../lib/api";

const short = new Intl.DateTimeFormat("en-GB", {
  day: "numeric",
  month: "short",
  timeZone: "UTC",
});

/** Weekly counts for each step of the loop, oldest week first. The last column is the week in progress. */
export default function PulseTable() {
  const [pulse, setPulse] = useState<AdminPulse | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    admin
      .pulse()
      .then(setPulse)
      .catch((e: Error) => setError(e.message));
  }, []);

  if (error) return <p className="mt-6 text-sm text-danger">{error}</p>;
  if (!pulse) return <p className="mt-6 text-sm text-ink-3">Loading…</p>;

  const last = pulse.weeks.length - 1;

  return (
    <section className="mt-6">
      <p className="text-sm text-ink-2">
        Each step of the loop, week by week (Kigali weeks, Monday to Sunday).
        The last column is this week, still going. The change compares the last
        two full weeks.
      </p>
      {pulse.unavailable.length > 0 && (
        <p className="mt-2 text-xs text-danger">
          Couldn&apos;t read: {pulse.unavailable.join(", ")}. Those rows are
          missing.
        </p>
      )}
      <div className="mt-4 overflow-x-auto rounded-lg border border-line">
        <table className="w-full min-w-[640px] text-sm tabular-nums">
          <thead>
            <tr className="border-b border-line text-xs text-ink-3">
              <th scope="col" className="px-3 py-2 text-left font-medium">
                Step
              </th>
              {pulse.weeks.map((w, i) => (
                <th
                  key={w}
                  scope="col"
                  className={`px-2 py-2 text-right font-medium ${i === last ? "text-ink-2" : ""}`}
                >
                  {i === last ? "This week" : short.format(new Date(w))}
                </th>
              ))}
              <th scope="col" className="px-3 py-2 text-right font-medium">
                Change
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-line">
            {pulse.metrics.map((m) => (
              <tr key={m.key}>
                <th
                  scope="row"
                  className="px-3 py-2 text-left font-medium whitespace-nowrap"
                >
                  {m.label}
                </th>
                {m.counts.map((c, i) => (
                  <td
                    key={pulse.weeks[i]}
                    className={`px-2 py-2 text-right ${c === 0 ? "text-ink-3" : ""} ${i === last ? "bg-paper" : ""}`}
                  >
                    {c}
                  </td>
                ))}
                <td
                  className={`px-3 py-2 text-right text-xs ${
                    m.change > 0
                      ? "text-ok"
                      : m.change < 0
                        ? "text-danger"
                        : "text-ink-3"
                  }`}
                >
                  {m.change > 0
                    ? `+${m.change}`
                    : m.change === 0
                      ? "same"
                      : m.change}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
