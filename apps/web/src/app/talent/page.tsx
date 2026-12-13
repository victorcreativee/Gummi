import Link from "next/link";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import TalentDesk, {
  type TalentResult,
} from "../../components/talent/TalentDesk";
import { getProfessionals, type ProfessionalField } from "../../lib/api";
import { byTrust, getExplorePeople, matches } from "../../lib/explore";
import { CAREER_CATEGORIES } from "../../lib/format";

type TalentPageProps = {
  searchParams: Promise<{
    field?: string;
    pro?: string;
    verified?: string;
    collab?: string;
    skill?: string;
    place?: string;
  }>;
};

const VERIFIED = [0, 1, 3, 5];
const COLLAB = [0, 3, 4, 4.5];

export default async function TalentPage({ searchParams }: TalentPageProps) {
  const filters = await searchParams;
  const field = CAREER_CATEGORIES.some((c) => c.value === filters.field)
    ? filters.field!
    : "";
  const proOnly = filters.pro === "1";
  const minVerified = Math.max(0, Number(filters.verified) || 0);
  const minCollab = Math.max(0, Number(filters.collab) || 0);
  const skill = (filters.skill || "").slice(0, 60);
  const place = (filters.place || "").slice(0, 60);

  const [people, standings] = await Promise.all([
    getExplorePeople().catch(() => []),
    getProfessionals().catch((): ProfessionalField[] => []),
  ]);
  const fieldsBy = new Map<string, ProfessionalField[]>();
  for (const s of standings)
    fieldsBy.set(s.userId, [...(fieldsBy.get(s.userId) || []), s]);

  const results: TalentResult[] = people
    .filter((p) => p.role === "MEMBER" || p.role === "EXPERT")
    .map((p) => ({
      ...p,
      professional: (fieldsBy.get(p.id) || []).map((s) => s.career),
    }))
    .filter(
      (p) => !field || p.field === field || p.professional.includes(field),
    )
    .filter(
      (p) =>
        !proOnly ||
        (field ? p.professional.includes(field) : p.professional.length > 0),
    )
    .filter((p) => p.verifiedCount >= minVerified)
    .filter((p) => !minCollab || (p.collaboration ?? 0) >= minCollab)
    .filter(
      (p) =>
        !skill ||
        p.skills.some((s) => matches(skill, s)) ||
        matches(skill, p.headline),
    )
    .filter((p) => matches(place, p.location))
    .sort(
      (a, b) =>
        Number(field ? b.professional.includes(field) : 0) -
          Number(field ? a.professional.includes(field) : 0) || byTrust(a, b),
    );

  const filtered = Boolean(
    field || proOnly || minVerified || minCollab || skill || place,
  );

  const crumb = (
    <span>
      <Link href="/opportunities" className="text-ink-3 hover:text-ink">
        Opportunities
      </Link>
      <span className="text-ink-3"> / </span>Find talent
    </span>
  );

  return (
    <WorkspaceShell active="opportunities" title={crumb}>
      <main className="page">
        <PageIntro title="Find people by what they've proven.">
          Search Members and Experts by verified work, teammate ratings and the
          fields they&apos;ve been evaluated in. Shortlists stay private to you;
          an invitation tells the person and links them to your opportunity. See
          how every role is going on your{" "}
          <Link href="/hiring" className="link">
            hiring desk
          </Link>
          .
        </PageIntro>

        <form
          method="get"
          className="mt-8 grid gap-3 rounded-lg border border-line p-4 sm:grid-cols-2 lg:grid-cols-3"
        >
          <label className="block text-sm">
            <span className="text-ink-2">Field</span>
            <select
              name="field"
              defaultValue={field}
              className="input mt-1 w-full"
            >
              <option value="">Any field</option>
              {CAREER_CATEGORIES.map((c) => (
                <option key={c.value} value={c.value}>
                  {c.label}
                </option>
              ))}
            </select>
          </label>
          <label className="block text-sm">
            <span className="text-ink-2">Verified proofs</span>
            <select
              name="verified"
              defaultValue={String(minVerified)}
              className="input mt-1 w-full"
            >
              {VERIFIED.map((v) => (
                <option key={v} value={v}>
                  {v === 0 ? "Any" : `At least ${v}`}
                </option>
              ))}
            </select>
          </label>
          <label className="block text-sm">
            <span className="text-ink-2">Teammate rating</span>
            <select
              name="collab"
              defaultValue={String(minCollab)}
              className="input mt-1 w-full"
            >
              {COLLAB.map((v) => (
                <option key={v} value={v}>
                  {v === 0 ? "Any" : `${v.toFixed(1)} or more`}
                </option>
              ))}
            </select>
          </label>
          <label className="block text-sm">
            <span className="text-ink-2">Skill or tool</span>
            <input
              name="skill"
              defaultValue={skill}
              placeholder="Figma, React, After Effects…"
              className="input mt-1 w-full"
            />
          </label>
          <label className="block text-sm">
            <span className="text-ink-2">Location</span>
            <input
              name="place"
              defaultValue={place}
              placeholder="Kigali, Remote…"
              className="input mt-1 w-full"
            />
          </label>
          <label className="flex items-center gap-2 self-end pb-2 text-sm">
            <input
              type="checkbox"
              name="pro"
              value="1"
              defaultChecked={proOnly}
            />
            <span>Only Professionals{field ? " in this field" : ""}</span>
          </label>
          <div className="flex gap-2 sm:col-span-2 lg:col-span-3">
            <button type="submit" className="btn btn-primary btn-sm">
              Search
            </button>
            {filtered && (
              <Link href="/talent" className="btn btn-ghost btn-sm">
                Clear
              </Link>
            )}
          </div>
        </form>

        <TalentDesk results={results.slice(0, 60)} total={results.length} />
      </main>
    </WorkspaceShell>
  );
}
