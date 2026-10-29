import type { ReactNode } from "react";
import type { BadgeTone } from "../../lib/format";

const TONES: Record<BadgeTone, string> = {
  neutral: "border-line bg-paper text-ink-2",
  brand: "border-brand/20 bg-brand-soft text-brand-ink",
  ok: "border-ok/20 bg-ok-soft text-ok",
  warn: "border-warn/20 bg-warn-soft text-warn",
  danger: "border-danger/20 bg-danger-soft text-danger",
};

type BadgeProps = {
  tone?: BadgeTone;
  children: ReactNode;
  dot?: boolean;
};

export default function Badge({ tone = "neutral", children, dot }: BadgeProps) {
  return (
    <span
      className={`inline-flex h-6 items-center gap-1.5 rounded-full border px-2 text-xs font-medium whitespace-nowrap ${TONES[tone]}`}
    >
      {dot && <span className="h-1.5 w-1.5 rounded-full bg-current" />}
      {children}
    </span>
  );
}
