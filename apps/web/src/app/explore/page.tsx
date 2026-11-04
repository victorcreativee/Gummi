import Link from "next/link";
import type { ReactNode } from "react";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import ProjectRow from "../../components/project/ProjectRow";
import ChallengeRow from "../../components/challenge/ChallengeRow";
import Avatar from "../../components/ui/Avatar";
import Badge from "../../components/ui/Badge";
import { SearchIcon } from "../../components/ui/Icons";
import {
  getChallenges,
  getPeople,
  getProjects,
  type Challenge,
  type PersonCard,
  type Project,
} from "../../lib/api";
import { namedProject } from "../../lib/names";
import { byTrust, getExplorePeople, matches, type ExplorePerson } from "../../lib/explore";
import { ROLE_LABELS, type Role } from "../../lib/roles";

type ExplorePageProps = {
  searchParams: Promise<{ q?: string; tab?: string; role?: string; verified?: string }>;
};

const TABS = [
  { value: "people", label: "People" },
  { value: "projects", label: "Projects" },
  { value: "challenges", label: "Challenges" },
] as const;

type Tab = (typeof TABS)[number]["value"];

const ROLES: Role[] = ["MEMBER", "EXPERT", "ORGANIZATION", "PARTNER"];

/** Builds an /explore link that keeps the current filters except the ones being changed. */
function exploreHref(current: Record<string, string | undefined>, changes: Record<string, string | undefined>) {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries({ ...current, ...changes })) {
    if (value) params.set(key, value);
  }
  const query = params.toString();
  return query ? `/explore?${query}` : "/explore";
}

function Chip({ href, active, children }: { href: string; active: boolean; children: ReactNode }) {
  return (
    <Link
      href={href}
      aria-current={active ? "page" : undefined}
      className={`rounded-md border px-2.5 py-1 text-sm ${
        active ? "border-ink bg-ink text-canvas" : "border-line text-ink-2 hover:bg-paper-2"
      }`}
    >
      {children}
    </Link>
  );
}

function trustLine(person: ExplorePerson) {
  const parts = [];
  if (person.verifiedCount > 0) {
    parts.push(`${person.verifiedCount} verified ${person.verifiedCount === 1 ? "proof" : "proofs"}`);
  } else if (person.proofCount > 0) {
    parts.push(`${person.proofCount} ${person.proofCount === 1 ? "proof" : "proofs"}, none verified yet`);
  }
  if (person.collaboration != null) {
    parts.push(`${person.collaboration.toFixed(1)} collaboration from ${person.ratingCount}`);
  }
  return parts.join(" · ");
}

function PersonRow({ person }: { person: ExplorePerson }) {
  const trust = trustLine(person);
  return (
    <li>
      <Link href={`/profile/${person.id}`} className="flex gap-3 px-4 py-4 hover:bg-paper">
        <Avatar name={person.name} size={36} />
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-2">
            <p className="font-medium">{person.name}</p>
            {person.role !== "MEMBER" && <Badge tone="brand">{ROLE_LABELS[person.role]}</Badge>}
            {person.verifiedCount > 0 && <Badge tone="ok">Verified work</Badge>}
          </div>
          {(person.headline || person.location) && (
            <p className="mt-0.5 truncate text-sm text-ink-2">
              {[person.headline, person.location].filter(Boolean).join(" · ")}
            </p>
          )}
          {person.skills.length > 0 && (
            <p className="mt-2 flex flex-wrap gap-1.5">
              {person.skills.slice(0, 5).map((skill) => (
                <span key={skill} className="rounded-md bg-paper-2 px-1.5 py-0.5 text-xs text-ink-2">
                  {skill}
                </span>
              ))}
              {person.skills.length > 5 && (
                <span className="px-1 text-xs text-ink-3">+{person.skills.length - 5}</span>
              )}
            </p>
          )}
          {trust && <p className="mt-2 text-xs text-ink-3 tabular-nums">{trust}</p>}
        </div>
      </Link>
    </li>
  );
}

function Empty({ children }: { children: ReactNode }) {
  return (
    <div className="mt-6 rounded-lg border border-dashed border-line-2 px-6 py-12 text-center">
      <p className="font-medium">{children}</p>
      <p className="mt-1 text-sm text-ink-2">Try a different word, or clear the filters.</p>
    </div>
  );
}

export default async function ExplorePage({ searchParams }: ExplorePageProps) {
  const params = await searchParams;
  const q = (params.q || "").trim();
  const role = ROLES.includes(params.role as Role) ? (params.role as Role) : undefined;
  const verifiedOnly = params.verified === "1";

  // All three are searched, so a search from the top bar lands where the results are.
  const [allPeople, allProjects, directory, allChallenges] = await Promise.all([
    getExplorePeople().catch((): ExplorePerson[] => []),
    getProjects().catch((): Project[] => []),
    getPeople().catch((): PersonCard[] => []),
    getChallenges().catch((): Challenge[] => []),
  ]);
  const people = allPeople
    .filter((p) => !role || p.role === role)
    .filter((p) => !verifiedOnly || p.verifiedCount > 0)
    .filter((p) => matches(q, p.name, p.headline, p.location, ...p.skills))
    .sort(byTrust);
  const projects = allProjects
    .map((project) => namedProject(project, directory))
    .filter((p) => matches(q, p.title, p.description, p.neededRoles, p.ownerName));
  const challenges = allChallenges
    .filter((c) => c.open)
    .filter((c) => matches(q, c.title, c.brief, c.creatorName));
  const counts: Record<Tab, number> = { people: people.length, projects: projects.length, challenges: challenges.length };

  const chosen = TABS.some((t) => t.value === params.tab) ? (params.tab as Tab) : undefined;
  const tab: Tab = chosen ?? (q ? (TABS.find((t) => counts[t.value] > 0)?.value ?? "people") : "people");
  // Keep the tab in links only when someone chose it; otherwise a new search picks again.
  const current = { q: q || undefined, tab: chosen, role, verified: verifiedOnly ? "1" : undefined };
  // People filters stay on People even when a filter leaves it empty.
  const peopleTab = { ...current, tab: q ? "people" : undefined };

  return (
    <WorkspaceShell active="explore" title="Explore">
      <main className="page">
        <header>
          <h1 className="text-3xl font-semibold tracking-tight">Explore</h1>
          <p className="mt-2 max-w-xl text-sm text-ink-2">
            Find people by what they&apos;ve proven, not who they know. Members, Experts,
            Organizations and Partners, and the projects and challenges they&apos;re working on.
          </p>
        </header>

        <form action="/explore" className="relative mt-8">
          <SearchIcon
            size={15}
            className="pointer-events-none absolute top-1/2 left-3 -translate-y-1/2 text-ink-3"
          />
          <input
            name="q"
            defaultValue={q}
            placeholder={
              tab === "people"
                ? "Search by name, skill, headline or place"
                : tab === "projects"
                  ? "Search projects and the roles they need"
                  : "Search open challenges"
            }
            className="input h-10 pl-9"
            aria-label="Search"
          />
          {current.tab && <input type="hidden" name="tab" value={current.tab} />}
          {role && <input type="hidden" name="role" value={role} />}
          {verifiedOnly && <input type="hidden" name="verified" value="1" />}
        </form>

        <nav className="mt-6 flex gap-5 border-b border-line text-sm" aria-label="What to explore">
          {TABS.map(({ value, label }) => (
            <Link
              key={value}
              href={exploreHref({ q: current.q }, { tab: value === "people" && !q ? undefined : value })}
              aria-current={tab === value ? "page" : undefined}
              className={`-mb-px border-b-2 pb-2.5 ${
                tab === value ? "border-ink font-medium text-ink" : "border-transparent text-ink-2 hover:text-ink"
              }`}
            >
              {label}
              {q && <span className="ml-1.5 text-xs text-ink-3 tabular-nums">{counts[value]}</span>}
            </Link>
          ))}
        </nav>

        {tab === "people" && (
          <>
            <div className="mt-5 flex flex-wrap gap-1.5">
              <Chip href={exploreHref(peopleTab, { role: undefined })} active={!role}>
                Everyone
              </Chip>
              {ROLES.map((r) => (
                <Chip key={r} href={exploreHref(peopleTab, { role: r })} active={role === r}>
                  {ROLE_LABELS[r]}s
                </Chip>
              ))}
              <span className="mx-1 w-px self-stretch bg-line" />
              <Chip href={exploreHref(peopleTab, { verified: verifiedOnly ? undefined : "1" })} active={verifiedOnly}>
                Verified work only
              </Chip>
            </div>
            {people.length > 0 ? (
              <>
                <p className="mt-6 text-xs text-ink-3">
                  {people.length} {people.length === 1 ? "person" : "people"} · Proven work first
                </p>
                <ul className="card-list mt-2">
                  {people.map((person) => (
                    <PersonRow key={person.id} person={person} />
                  ))}
                </ul>
              </>
            ) : (
              <Empty>No one matches{q ? ` “${q}”` : ""}</Empty>
            )}
          </>
        )}

        {tab === "projects" &&
          (projects.length > 0 ? (
            <ul className="card-list mt-6">
              {projects.map((project) => (
                <ProjectRow key={project.id} project={project} />
              ))}
            </ul>
          ) : (
            <Empty>No projects match{q ? ` “${q}”` : ""}</Empty>
          ))}

        {tab === "challenges" &&
          (challenges.length > 0 ? (
            <ul className="card-list mt-6">
              {challenges.map((challenge) => (
                <ChallengeRow key={challenge.id} challenge={challenge} />
              ))}
            </ul>
          ) : (
            <Empty>No open challenges match{q ? ` “${q}”` : ""}</Empty>
          ))}
      </main>
    </WorkspaceShell>
  );
}
