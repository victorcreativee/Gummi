"use client";

import { CAREER_CATEGORIES } from "../../lib/format";

const MAX = 4;

/** The fields a team needs. Gummi suggests Professionals in these fields to the lead. */
export default function CareerPicker({
  value,
  onChange,
  id = "careers",
  label = "Fields the team needs",
  hint = "Gummi suggests proven people in these fields. Left empty, it uses your own.",
}: {
  value: string[];
  onChange: (next: string[]) => void;
  id?: string;
  label?: string;
  hint?: string;
}) {
  function toggle(career: string) {
    if (value.includes(career)) onChange(value.filter((c) => c !== career));
    else if (value.length < MAX) onChange([...value, career]);
  }

  return (
    <div>
      <p id={`${id}-label`} className="label">
        {label} <span className="font-normal text-ink-3">(up to {MAX})</span>
      </p>
      <div role="group" aria-labelledby={`${id}-label`} className="mt-1 flex flex-wrap gap-1.5">
        {CAREER_CATEGORIES.map((career) => {
          const on = value.includes(career.value);
          const full = !on && value.length >= MAX;
          return (
            <button
              key={career.value}
              type="button"
              aria-pressed={on}
              disabled={full}
              onClick={() => toggle(career.value)}
              className={`rounded-md border px-2.5 py-1 text-sm transition-colors disabled:opacity-40 ${
                on ? "border-clay bg-clay/10 text-ink" : "border-line text-ink-2 hover:border-ink-3 hover:text-ink"
              }`}
            >
              {career.label}
            </button>
          );
        })}
      </div>
      <p className="hint">{hint}</p>
    </div>
  );
}
