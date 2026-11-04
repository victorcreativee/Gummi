"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Badge from "../ui/Badge";
import AiSkillEvaluation from "./AiSkillEvaluation";
import { getSkillReport, type SkillCheck } from "../../lib/api";
import { SKILL_LEVELS } from "../../lib/format";

function evidenceLine(check: SkillCheck) {
  if (check.proofs.length === 0) return SKILL_LEVELS.CLAIMED.detail;
  const parts = [`In ${check.proofs.length} ${check.proofs.length === 1 ? "proof" : "proofs"}`];
  if (check.verifiedProofs > 0) parts.push(`${check.verifiedProofs} verified`);
  if (check.reviews > 0) parts.push(`${check.reviews} ${check.reviews === 1 ? "review" : "reviews"}`);
  if (check.bestScore != null) parts.push(`best score ${check.bestScore}`);
  return parts.join(" · ");
}

/** Each skill you claim, checked against the work you've shared. `version` reloads it after changes. */
export default function SkillCheckPanel({ userId, version }: { userId: string; version: string }) {
  const [checks, setChecks] = useState<SkillCheck[] | null>(null);

  useEffect(() => {
    getSkillReport(userId)
      .then((report) => setChecks(report.skills))
      .catch(() => setChecks(null));
  }, [userId, version]);

  if (!checks || checks.length === 0) return null;

  return (
    <section id="skill-check" className="scroll-mt-16">
      <h2 className="text-sm font-semibold">Skill check</h2>
      <p className="mt-0.5 text-sm text-ink-2">
        Your skills, measured against your work. Levels rise only when people review it.
      </p>

      <ul className="card mt-3 divide-y divide-line overflow-hidden">
        {checks.map((check) => {
          const level = SKILL_LEVELS[check.level];
          return (
            <li key={check.skill} className="px-4 py-3">
              <div className="flex items-center justify-between gap-3">
                <p className="min-w-0 truncate text-sm font-medium">{check.skill}</p>
                <Badge tone={level.tone}>{level.label}</Badge>
              </div>
              <p className="mt-0.5 text-xs text-ink-3 tabular-nums">{evidenceLine(check)}</p>
              {check.proofs.length > 0 && (
                <p className="mt-1.5 flex flex-wrap gap-1.5">
                  {check.proofs.slice(0, 3).map((proof) => (
                    <Link
                      key={proof.id}
                      href={`/proofs/${proof.id}`}
                      className="max-w-full truncate rounded-md bg-paper-2 px-1.5 py-0.5 text-xs text-ink-2 hover:text-ink"
                    >
                      {proof.title}
                    </Link>
                  ))}
                </p>
              )}
              {check.nextStep && <p className="mt-1.5 text-xs text-ink-2">{check.nextStep}</p>}
            </li>
          );
        })}
      </ul>

      <AiSkillEvaluation version={version} />
    </section>
  );
}
