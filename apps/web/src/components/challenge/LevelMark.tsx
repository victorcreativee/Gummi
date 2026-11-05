import { CHALLENGE_LEVELS, humanize } from "../../lib/format";

const STEP = 9;

/** How hard a challenge is: one, two or three Imigongo peaks filled in. */
export default function LevelMark({ level }: { level: string }) {
  const filled = CHALLENGE_LEVELS.findIndex((l) => l.value === level) + 1;
  return (
    <span className="inline-flex shrink-0 items-center gap-1.5 text-xs text-ink-2">
      <svg width={STEP * 3} height="9" viewBox={`0 0 ${STEP * 3} 9`} aria-hidden="true">
        {CHALLENGE_LEVELS.map((l, index) => {
          const x = index * STEP;
          return (
            <path
              key={l.value}
              d={`M${x + 0.8} 8 L${x + 4.5} 1 L${x + 8.2} 8 Z`}
              fill={index < filled ? "var(--warn)" : "none"}
              stroke={index < filled ? "var(--warn)" : "var(--line-2)"}
              strokeWidth="1"
              strokeLinejoin="round"
            />
          );
        })}
      </svg>
      {humanize(level)}
    </span>
  );
}
