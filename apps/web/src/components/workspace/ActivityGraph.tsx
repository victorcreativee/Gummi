type ActivityGraphProps = {
  /** ISO dates of things the person did (proofs, skills, …). */
  dates: (string | undefined | null)[];
  weeks?: number;
};

const LEVEL_VARS = [
  "var(--graph-0)",
  "var(--graph-1)",
  "var(--graph-2)",
  "var(--graph-3)",
];

function dayKey(date: Date) {
  return `${date.getFullYear()}-${date.getMonth()}-${date.getDate()}`;
}

/** GitHub-style contribution graph built from real activity dates. */
export default function ActivityGraph({ dates, weeks = 26 }: ActivityGraphProps) {
  const counts = new Map<string, number>();
  for (const iso of dates) {
    if (!iso) continue;
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) continue;
    const key = dayKey(d);
    counts.set(key, (counts.get(key) || 0) + 1);
  }

  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const start = new Date(today);
  start.setDate(today.getDate() - today.getDay() - (weeks - 1) * 7);

  const columns: { date: Date; count: number; future: boolean }[][] = [];
  const monthLabels: { index: number; label: string }[] = [];
  let total = 0;

  for (let w = 0; w < weeks; w++) {
    const column = [];
    for (let d = 0; d < 7; d++) {
      const date = new Date(start);
      date.setDate(start.getDate() + w * 7 + d);
      const count = counts.get(dayKey(date)) || 0;
      const future = date > today;
      if (!future) total += count;
      column.push({ date, count, future });
    }
    const first = column[0].date;
    if (w === 0 || first.getDate() <= 7) {
      monthLabels.push({
        index: w,
        label: first.toLocaleDateString("en-US", { month: "short" }),
      });
    }
    columns.push(column);
  }

  const level = (n: number) => (n === 0 ? 0 : n === 1 ? 1 : n <= 3 ? 2 : 3);

  return (
    <div>
      {/* rtl container starts scrolled to the most recent weeks on small screens */}
      <div className="overflow-x-auto pb-1" dir="rtl">
        <div className="inline-flex flex-col gap-1.5" dir="ltr">
          <div className="relative h-4 text-[11px] text-ink-3">
            {monthLabels.map((m) => (
              <span
                key={`${m.index}-${m.label}`}
                className="absolute"
                style={{ left: m.index * 15 }}
              >
                {m.label}
              </span>
            ))}
          </div>
          <div className="flex gap-[3px]">
            {columns.map((column, w) => (
              <div key={w} className="flex flex-col gap-[3px]">
                {column.map(({ date, count, future }) => (
                  <span
                    key={date.toISOString()}
                    title={
                      future
                        ? ""
                        : `${count || "No"} contribution${count === 1 ? "" : "s"} on ${date.toLocaleDateString("en-US", { month: "short", day: "numeric" })}`
                    }
                    className="h-3 w-3 rounded-[3px]"
                    style={{
                      backgroundColor: future
                        ? "transparent"
                        : LEVEL_VARS[level(count)],
                    }}
                  />
                ))}
              </div>
            ))}
          </div>
        </div>
      </div>

      <div className="mt-3 flex flex-wrap items-center justify-between gap-3 text-xs text-ink-3">
        <span>
          {total} contribution{total === 1 ? "" : "s"} in the last {weeks} weeks
        </span>
        <span className="flex items-center gap-1">
          Less
          {LEVEL_VARS.map((c) => (
            <span
              key={c}
              className="h-3 w-3 rounded-[3px]"
              style={{ backgroundColor: c }}
            />
          ))}
          More
        </span>
      </div>
    </div>
  );
}
