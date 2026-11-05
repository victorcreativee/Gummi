"use client";

import Link from "next/link";
import { ReactNode, useEffect, useState } from "react";
import Badge from "../ui/Badge";
import { XIcon } from "../ui/Icons";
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

type SkillCheckPanelProps<S> = {
  userId: string;
  skills: S[];
  onRemove: (skill: S) => void;
  /** Reloads the check after skills, proofs or reviews change. */
  version: string;
  /** The add-a-skill form. */
  children: ReactNode;
};

/** Each skill you claim, checked against the work you've shared, and where you manage them. */
export default function SkillCheckPanel<S extends { skillName: string }>({
  userId,
  skills,
  onRemove,
  version,
  children,
}: SkillCheckPanelProps<S>) {
  const [checks, setChecks] = useState<SkillCheck[] | null>(null);

  useEffect(() => {
    getSkillReport(userId)
      .then((report) => setChecks(report.skills))
      .catch(() => setChecks(null));
  }, [userId, version]);

  const skillNamed = (name: string) => skills.find((skill) => skill.skillName === name);
  // Until the check loads, or if it can't, the skills themselves still show.
  const rows: SkillCheck[] =
    checks?.filter((check) => skillNamed(check.skill)) ??
    skills.map((skill) => ({
      skill: skill.skillName,
      level: "CLAIMED",
      verifiedProofs: 0,
      reviews: 0,
      proofs: [],
    }));

  return (
    <section id="skill-check" className="scroll-mt-16">
      <h2 className="text-lg font-semibold tracking-tight">Skills</h2>
      <p className="mt-0.5 text-sm text-ink-2">Measured against your work. Levels rise only when people review it.</p>

      {rows.length > 0 && (
        <ul className="card mt-3 divide-y divide-line overflow-hidden">
          {rows.map((check) => {
            const level = SKILL_LEVELS[check.level];
            const skill = skillNamed(check.skill);
            return (
              <li key={check.skill} className="px-4 py-3">
                <div className="flex items-center justify-between gap-3">
                  <p className="min-w-0 truncate text-sm font-medium">{check.skill}</p>
                  <span className="flex shrink-0 items-center gap-1.5">
                    <Badge tone={level.tone}>{level.label}</Badge>
                    {skill && (
                      <button
                        type="button"
                        onClick={() => onRemove(skill)}
                        aria-label={`Remove ${check.skill}`}
                        className="rounded p-1 text-ink-3 hover:bg-paper-2 hover:text-ink"
                      >
                        <XIcon size={12} />
                      </button>
                    )}
                  </span>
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
      )}

      {children}

      <AiSkillEvaluation version={version} />
    </section>
  );
}
