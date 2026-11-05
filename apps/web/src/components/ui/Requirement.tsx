import { CheckIcon } from "./Icons";

/** One thing to reach: ticked when it's met, an open diamond until then. */
export default function Requirement({ label, have, met }: { label: string; have?: string; met: boolean }) {
  return (
    <li className="flex items-start gap-2.5">
      <span className="flex h-5 w-4 shrink-0 items-center justify-center">
        {met ? (
          <CheckIcon size={15} className="text-ok" />
        ) : (
          <svg width="11" height="11" viewBox="0 0 11 11" aria-hidden="true">
            <path d="M5.5 1 L10 5.5 L5.5 10 L1 5.5 Z" fill="none" stroke="var(--line-2)" strokeWidth="1.2" />
          </svg>
        )}
      </span>
      <span className="min-w-0 text-sm">
        {label}
        {have && <span className="block text-xs text-ink-3 tabular-nums">{have}</span>}
      </span>
    </li>
  );
}
