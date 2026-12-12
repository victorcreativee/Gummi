import Link from "next/link";
import type { ReactNode } from "react";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import ProjectRow from "../../components/project/ProjectRow";
import ChallengeRow from "../../components/challenge/ChallengeRow";
import WorkCard, { CraftPatterns } from "../../components/explore/WorkCard";
import Avatar from "../../components/ui/Avatar";
import Badge from "../../components/ui/Badge";
import { ArrowRightIcon, SearchIcon } from "../../components/ui/Icons";
import {
  getChallenges,
  getExploreProofs,
  getLearningSessions,
  getOpportunities,
  getPeople,
  getProjects,
  type Challenge,
  type ExploreProof,
  type LearningSession,
  type Opportunity,
  type PersonCard,
  type Project,
} from "../../lib/api";
import { CAREER_CATEGORIES, categoryLabel, formatPrice, opportunityTypeLabel } from "../../lib/format";
import { namedProject } from "../../lib/names";
import { byTrust, getExplorePeople, matches, type ExplorePerson } from "../../lib/explore";
import { ROLE_LABELS, type Role } from "../../lib/roles";

type ExplorePageProps = {
  searchParams: Promise<{ q?: string; tab?: string; role?: string; verified?: string; field?: string }>;
};

const TABS = [
  { value: "discover", label: "Discover" },
  { value: "work", label: "Work" },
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

function SectionHead({ title, href, label }: { title: string; href?: string; label?: string }) {
  return (
    <div className="flex items-baseline justify-between gap-4">
      <h2 className="text-lg font-semibold tracking-tight">{title}</h2>
      {href && (
        <Link href={href} className="inline-flex items-center gap-1 text-sm text-ink-2 hover:text-ink">
          {label} <ArrowRightIcon size={13} />
        </Link>
      )}
    </div>
  );
}

function PersonTile({ person }: { person: ExplorePerson }) {
  return (
    <li className="rounded-lg border border-line bg-canvas transition-colors hover:border-line-2">
      <Link href={`/profile/${person.id}`} className="flex h-full flex-col p-4">
        <span className="flex items-center gap-3">
          <Avatar name={person.name} size={36} />
          <span className="min-w-0">
            <span className="block truncate text-sm font-medium">{person.name}</span>
            {person.role !== "MEMBER" && <span className="block text-xs text-ink-3">{ROLE_LABELS[person.role]}</span>}
          </span>
        </span>
        <span className="mt-3 line-clamp-2 flex-1 text-sm text-ink-2">
          {person.headline || person.skills.slice(0, 3).join(", ")}
        </span>
        <span className="mt-3 text-xs text-ink-3 tabular-nums">{trustLine(person) || "Just getting started"}</span>
      </Link>
    </li>
  );
}

type Opening = { key: string; kind: string; title: string; detail: string; href: string };

function OpeningRow({ opening }: { opening: Opening }) {
  return (
    <li>
      <Link href={opening.href} className="group flex items-baseline gap-3 py-3">
        <span className="w-24 shrink-0 text-xs text-ink-3">{opening.kind}</span>
        <span className="min-w-0">
          <span className="block truncate text-sm font-medium group-hover:underline">{opening.title}</span>
          <span className="block truncate text-xs text-ink-3">{opening.detail}</span>
        </span>
      </Link>
    </li>
  );
}

export default async function ExplorePage({ searchParams }: ExplorePageProps) {
  const params = await searchParams;
  const q = (params.q || "").trim();
  const role = ROLES.includes(params.role as Role) ? (params.role as Role) : undefined;
  const verifiedOnly = params.verified === "1";

  // All three are searched, so a search from the top bar lands where the results are.
  const [allPeople, allProjects, directory, allChallenges, allWork, sessions, opportunities] = await Promise.all([
    getExplorePeople().catch((): ExplorePerson[] => []),
    getProjects().catch((): Project[] => []),
    getPeople().catch((): PersonCard[] => []),
    getChallenges().catch((): Challenge[] => []),
    getExploreProofs(60).catch((): ExploreProof[] => []),
    getLearningSessions().catch((): LearningSession[] => []),
    getOpportunities().catch((): Opportunity[] => []),
  ]);
  const field = CAREER_CATEGORIES.some((c) => c.value === params.field) ? params.field : undefined;
  const inField = (value?: string | null) => !field || value === field;
  const ownerOf = (proof: ExploreProof) =>
    proof.ownerName || directory.find((person) => person.id === proof.userId)?.fullName || "Gummi member";
  const fieldsOf = new Map<string, Set<string>>();
  allWork.forEach((proof) => {
    fieldsOf.set(proof.userId, (fieldsOf.get(proof.userId) || new Set()).add(proof.careerCategory));
  });

  const work = allWork
    .filter((proof) => inField(proof.careerCategory))
    .filter((proof) => matches(q, proof.title, proof.description, proof.toolsUsed, ownerOf(proof)));
  const people = allPeople
    .filter((p) => !role || p.role === role)
    .filter((p) => !verifiedOnly || p.verifiedCount > 0)
    .filter((p) => !field || p.field === field || fieldsOf.get(p.id)?.has(field))
    .filter((p) => matches(q, p.name, p.headline, p.location, ...p.skills))
    .sort(byTrust);
  const projects = allProjects
    .map((project) => namedProject(project, directory))
    .filter((p) => matches(q, p.title, p.description, p.neededRoles, p.ownerName));
  const challenges = allChallenges
    .filter((c) => c.open && inField(c.careerCategory))
    .filter((c) => matches(q, c.title, c.brief, c.creatorName));
  const counts: Record<Tab, number> = {
    discover: 0,
    work: work.length,
    people: people.length,
    projects: projects.length,
    challenges: challenges.length,
  };

  // People worth meeting have something to show; empty accounts stay out of Discover.
  const peopleToKnow = people.filter((p) => p.proofCount > 0 || (p.headline && p.skills.length > 0)).slice(0, 8);
  const openings: Opening[] = [
    ...challenges.map((c) => ({
      key: c.id,
      kind: "Challenge",
      title: c.title,
      detail: `${categoryLabel(c.careerCategory)} · set by ${c.creatorName}`,
      href: `/challenges/${c.id}`,
    })),
    ...sessions
      .filter((s) => s.open && inField(s.careerCategory))
      .map((s) => ({
        key: s.id,
        kind: "Session",
        title: s.title,
        detail: `With ${s.hostName} · ${formatPrice(s.price, s.currency)}`,
        href: `/learn/${s.id}`,
      })),
    ...opportunities
      .filter((o) => o.open && inField(o.careerCategory))
      .map((o) => ({
        key: o.id,
        kind: opportunityTypeLabel(o.type),
        title: o.title,
        detail: `${o.posterName}${o.location ? ` · ${o.location}` : ""}`,
        href: `/opportunities/${o.id}`,
      })),
    // Projects don't have a field, so a field filter leaves them out.
    ...(field ? [] : projects)
      .filter((p) => p.status === "LOOKING_FOR_MEMBERS" && p.memberCount < p.teamSize)
      .map((p) => ({
        key: p.id,
        kind: "Project",
        title: p.title,
        detail: `Needs ${p.teamSize - p.memberCount} more · led by ${p.ownerName || "a Gummi member"}`,
        href: `/projects/${p.id}`,
      })),
  ];

  const chosen = TABS.some((t) => t.value === params.tab) ? (params.tab as Tab) : undefined;
  const tab: Tab = chosen ?? (q ? (TABS.find((t) => counts[t.value] > 0)?.value ?? "work") : "discover");
  // Keep the tab in links only when someone chose it; otherwise a new search picks again.
  const current = { q: q || undefined, tab: chosen, role, verified: verifiedOnly ? "1" : undefined, field };
  const peopleTab = { ...current, tab: "people" };

  return (
    <WorkspaceShell active="explore" title="Explore">
      <main className="page">
        <CraftPatterns />
        <header>
          <h1 className="font-serif text-4xl tracking-tight md:text-5xl">See what people are making.</h1>
          <p className="mt-2 max-w-xl text-ink-2">
            Real work, reviewed by the people who do it. Find someone to hire, learn from or build with.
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
                  : tab === "challenges"
                    ? "Search open challenges"
                    : "Search work, skills, tools or people"
            }
            className="input h-10 pl-9"
            aria-label="Search"
          />
          {current.tab && <input type="hidden" name="tab" value={current.tab} />}
          {role && <input type="hidden" name="role" value={role} />}
          {verifiedOnly && <input type="hidden" name="verified" value="1" />}
          {field && <input type="hidden" name="field" value={field} />}
        </form>

        <nav className="mt-6 flex gap-5 overflow-x-auto border-b border-line text-sm whitespace-nowrap" aria-label="What to explore">
          {TABS.map(({ value, label }) => (
            <Link
              key={value}
              href={exploreHref({ q: current.q, field }, { tab: value === "discover" ? undefined : value })}
              aria-current={tab === value ? "page" : undefined}
              className={`-mb-px border-b-2 pb-2.5 ${
                tab === value ? "border-ink font-medium text-ink" : "border-transparent text-ink-2 hover:text-ink"
              }`}
            >
              {label}
              {q && value !== "discover" && <span className="ml-1.5 text-xs text-ink-3 tabular-nums">{counts[value]}</span>}
            </Link>
          ))}
        </nav>

        {(tab === "discover" || tab === "work") && (
          <div className="mt-5 flex flex-wrap gap-1.5">
            <Chip href={exploreHref(current, { field: undefined })} active={!field}>
              All fields
            </Chip>
            {CAREER_CATEGORIES.map(({ value, label }) => (
              <Chip key={value} href={exploreHref(current, { field: value })} active={field === value}>
                {label}
              </Chip>
            ))}
          </div>
        )}

        {tab === "discover" && (
          <>
            <section className="mt-10">
              <SectionHead
                title="Work worth seeing"
                href={work.length > 6 ? exploreHref(current, { tab: "work" }) : undefined}
                label="All work"
              />
              {work.length > 0 ? (
                <ul className="mt-4 grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
                  {work.slice(0, 6).map((proof) => (
                    <WorkCard key={proof.id} proof={proof} ownerName={ownerOf(proof)} />
                  ))}
                </ul>
              ) : (
                <Empty>No work in this field yet</Empty>
              )}
            </section>

            {peopleToKnow.length > 0 && (
              <section className="mt-14">
                <SectionHead title="People to know" href={exploreHref(current, { tab: "people" })} label="Everyone" />
                <ul className="mt-4 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                  {peopleToKnow.map((person) => (
                    <PersonTile key={person.id} person={person} />
                  ))}
                </ul>
              </section>
            )}

            {openings.length > 0 && (
              <section className="mt-14">
                <SectionHead title="Open right now" />
                <ul className="mt-2 grid grid-cols-1 gap-x-16 divide-y divide-line lg:grid-cols-2 lg:divide-y-0">
                  {openings.slice(0, 10).map((opening) => (
                    <OpeningRow key={opening.key} opening={opening} />
                  ))}
                </ul>
              </section>
            )}
          </>
        )}

        {tab === "work" &&
          (work.length > 0 ? (
            <ul className="mt-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
              {work.map((proof) => (
                <WorkCard key={proof.id} proof={proof} ownerName={ownerOf(proof)} />
              ))}
            </ul>
          ) : (
            <Empty>No work matches{q ? ` “${q}”` : ""}</Empty>
          ))}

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
