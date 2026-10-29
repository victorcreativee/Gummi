type ScoreInputProps = {
  label: string;
  hint?: string;
  value: number;
  onChange: (value: number) => void;
};

/** A 1–5 rating as a row of buttons; 0 means not rated yet. */
export default function ScoreInput({ label, hint, value, onChange }: ScoreInputProps) {
  return (
    <fieldset className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
      <legend className="sr-only">{label}</legend>
      <div>
        <p className="text-sm font-medium">{label}</p>
        {hint && <p className="text-xs text-ink-3">{hint}</p>}
      </div>
      <div className="flex gap-1">
        {[1, 2, 3, 4, 5].map((score) => (
          <button
            key={score}
            type="button"
            aria-label={`${label} ${score} of 5`}
            aria-pressed={value === score}
            onClick={() => onChange(score)}
            className={`h-8 w-8 rounded-md border text-sm tabular-nums ${
              value >= score && value > 0
                ? "border-brand bg-brand text-white"
                : "border-line text-ink-2 hover:bg-paper-2"
            }`}
          >
            {score}
          </button>
        ))}
      </div>
    </fieldset>
  );
}
