import {
  getAllProfiles,
  getAllSkills,
  getPeople,
  getProofStats,
  getReputations,
  type Reputation,
} from "./api";
import { normalizeRole, type Role } from "./roles";

export type ExplorePerson = {
  id: string;
  name: string;
  role: Role;
  headline?: string | null;
  location?: string | null;
  field?: string | null;
  skills: string[];
  proofCount: number;
  verifiedCount: number;
  collaboration: number | null;
  ratingCount: number;
};

/**
 * Everyone on Gummi with their trust signals, joined from the services that own each piece.
 * Fine at today's size; a search index should replace this once the directory grows.
 */
export async function getExplorePeople(): Promise<ExplorePerson[]> {
  const [people, skills, profiles, stats, reputations] = await Promise.all([
    getPeople(),
    getAllSkills().catch(() => []),
    getAllProfiles().catch(() => []),
    getProofStats().catch(() => []),
    getReputations().catch((): Record<string, Reputation> => ({})),
  ]);

  const skillsBy = new Map<string, string[]>();
  for (const { userId, skillName } of skills) {
    skillsBy.set(userId, [...(skillsBy.get(userId) || []), skillName]);
  }
  const profileBy = new Map(profiles.map((p) => [p.userId, p]));
  const statsBy = new Map(stats.map((s) => [s.userId, s]));

  return people.map((person) => {
    const profile = profileBy.get(person.id);
    const stat = statsBy.get(person.id);
    const reputation = reputations[person.id];
    return {
      id: person.id,
      name: person.fullName,
      role: normalizeRole(person.role),
      headline: profile?.headline,
      location: profile?.location,
      field: profile?.careerCategory,
      skills: skillsBy.get(person.id) || [],
      proofCount: stat?.proofCount || 0,
      verifiedCount: stat?.verifiedCount || 0,
      collaboration: reputation?.overall ?? null,
      ratingCount: reputation?.ratingCount || 0,
    };
  });
}

/** Proven work first: verified proofs, then teammate ratings, then any proof at all. */
export function byTrust(a: ExplorePerson, b: ExplorePerson) {
  return (
    b.verifiedCount - a.verifiedCount ||
    (b.collaboration ?? 0) - (a.collaboration ?? 0) ||
    b.proofCount - a.proofCount ||
    a.name.localeCompare(b.name)
  );
}

/** Case-insensitive match on any of the given text fields. */
export function matches(query: string, ...fields: (string | null | undefined)[]) {
  const q = query.trim().toLowerCase();
  return !q || fields.some((field) => field?.toLowerCase().includes(q));
}
