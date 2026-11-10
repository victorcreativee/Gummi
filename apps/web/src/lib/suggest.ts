import type { Challenge, LearningSession, Opportunity, Project, Trust } from "./api";
import { categoryLabel, sessionFormatLabel, opportunityTypeLabel, splitList } from "./format";
import { meetsRequirements } from "./trust";

export type Suggestion = {
  kind: "Challenge" | "Session" | "Project" | "Opportunity";
  title: string;
  href: string;
  detail: string;
  reason: string;
  score: number;
  /** In a career the person has chosen or shown work in. */
  inField: boolean;
};

type Profile = {
  userId: string;
  skills: string[];
  /** Fields the person has shared proof in. */
  fields: string[];
  trust: Trust | null;
  /** Things they've already joined, applied to or reserved. */
  doneIds: Set<string>;
  /** Teams and opportunities open to Professionals only, so they're only suggested once someone is one. */
  professionalCareers?: string[];
};

type Candidate = {
  kind: Suggestion["kind"];
  id: string;
  title: string;
  href: string;
  detail: string;
  field?: string;
  text: string;
  ownerId: string;
  /** Small nudge for easy starts, used when nothing else matches. */
  starter?: boolean;
};

/** Lowercase words only, so "UI/UX Design" and "ui ux design" compare equal. */
function words(text: string) {
  return text.toLowerCase().replace(/[^\p{L}\p{N}+#]+/gu, " ").trim();
}

/** Skills mentioned in the text, matched on whole words so "UI" doesn't match "build". */
function skillsIn(text: string, skills: string[]) {
  const haystack = ` ${words(text)} `;
  return skills.filter((skill) => {
    const needle = words(skill);
    return needle.length >= 2 && haystack.includes(` ${needle} `);
  });
}

function score(candidate: Candidate, profile: Profile): Suggestion | null {
  if (candidate.ownerId === profile.userId || profile.doneIds.has(candidate.id)) return null;

  const matchedSkills = skillsIn(candidate.text, profile.skills).slice(0, 3);
  const inField = Boolean(candidate.field && profile.fields.includes(candidate.field));
  const points = matchedSkills.length * 2 + (inField ? 3 : 0) + (candidate.starter ? 1 : 0);
  if (points === 0) return null;

  const reason = matchedSkills.length
    ? `Uses your ${matchedSkills.length === 1 ? "skill" : "skills"}: ${matchedSkills.join(", ")}`
    : inField
      ? `In your field: ${categoryLabel(candidate.field)}`
      : "A good first step";

  return {
    kind: candidate.kind,
    title: candidate.title,
    href: candidate.href,
    detail: candidate.detail,
    reason,
    score: points,
    inField,
  };
}

/**
 * A few next steps that fit what someone has shown so far: their skills and the fields they've
 * proven work in. Locked opportunities and full or closed things are never suggested.
 */
export function suggestFor(
  profile: Profile,
  lists: {
    challenges: Challenge[];
    sessions: LearningSession[];
    projects: Project[];
    opportunities: Opportunity[];
  },
  limit = 4
): Suggestion[] {
  const candidates: Candidate[] = [
    ...lists.challenges
      .filter((c) => c.open)
      .map((c) => ({
        kind: "Challenge" as const,
        id: c.id,
        title: c.title,
        href: `/challenges/${c.id}`,
        detail: `${categoryLabel(c.careerCategory)} · set by ${c.creatorName}`,
        field: c.careerCategory,
        text: `${c.title} ${c.brief} ${c.deliverables}`,
        ownerId: c.creatorId,
        starter: c.level === "BEGINNER",
      })),
    ...lists.sessions
      .filter((s) => s.open && s.seatsTaken < s.capacity)
      .map((s) => ({
        kind: "Session" as const,
        id: s.id,
        title: s.title,
        href: `/learn/${s.id}`,
        detail: `${sessionFormatLabel(s.format)} with ${s.hostName} · ${s.priceUsd === 0 ? "Free" : `$${s.priceUsd}`}`,
        field: s.careerCategory,
        text: `${s.title} ${s.summary}`,
        ownerId: s.hostId,
        starter: s.priceUsd === 0,
      })),
    ...lists.projects
      .filter(() => (profile.professionalCareers?.length ?? 0) > 0)
      .filter((p) => p.status === "LOOKING_FOR_MEMBERS" && p.memberCount < p.teamSize)
      .map((p) => ({
        kind: "Project" as const,
        id: p.id,
        title: p.title,
        href: `/projects/${p.id}`,
        detail: splitList(p.neededRoles).length ? `Needs ${splitList(p.neededRoles).join(", ")}` : "Recruiting",
        text: `${p.title} ${p.description || ""} ${p.neededRoles || ""}`,
        ownerId: p.ownerId,
      })),
    ...lists.opportunities
      .filter((o) => profile.professionalCareers?.includes(o.careerCategory))
      .filter((o) => o.open && profile.trust && meetsRequirements(profile.trust, o))
      .map((o) => ({
        kind: "Opportunity" as const,
        id: o.id,
        title: o.title,
        href: `/opportunities/${o.id}`,
        detail: `${opportunityTypeLabel(o.type)} · ${o.posterName}`,
        field: o.careerCategory,
        text: `${o.title} ${o.description}`,
        ownerId: o.posterId,
      })),
  ];

  return candidates
    .map((candidate) => score(candidate, profile))
    .filter((s): s is Suggestion => s !== null)
    .sort((a, b) => b.score - a.score)
    .slice(0, limit);
}
