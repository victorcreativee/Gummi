import Link from "next/link";
import SaveButton from "../../../components/ui/SaveButton";
import type { ReactNode } from "react";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import ViewBeacon from "../../../components/reach/ViewBeacon";
import { EditOwnProfile } from "../../../components/profile/ViewerLinks";
import ShareProfile from "../../../components/profile/ShareProfile";
import ReportButton from "../../../components/ui/ReportButton";
import MessageButton from "../../../components/messages/MessageButton";
import ActivityGraph from "../../../components/workspace/ActivityGraph";
import WorkCard, { CraftPatterns } from "../../../components/explore/WorkCard";
import ProjectRow from "../../../components/project/ProjectRow";
import ReputationCard from "../../../components/project/ReputationCard";
import CollaborationRecordCard from "../../../components/project/CollaborationRecordCard";
import Avatar from "../../../components/ui/Avatar";
import Badge from "../../../components/ui/Badge";
import { ROLE_LABELS, normalizeRole } from "../../../lib/roles";
import {
  getBuilderSkills,
  getChallenges,
  getOpportunities,
  getProfessionalCareers,
  getServices,
  type Service,
  getPerson,
  getReputation,
  getCollaborationRecord,
  getSkillReport,
  getUserProfile,
  getUserProjects,
  getUserProofs,
  type Challenge,
  type ExploreProof,
  type Opportunity,
  type Project,
  type SkillLevel,
} from "../../../lib/api";
import {
  SKILL_LEVELS,
  categoryLabel,
  firstName,
  opportunityTypeLabel,
  formatPrice,
} from "../../../lib/format";

// The strongest evidence comes first.
const LEVEL_ORDER: SkillLevel[] = [
  "PROVEN",
  "VERIFIED",
  "REVIEWED",
  "SHOWN",
  "CLAIMED",
];

type PublicProfilePageProps = {
  params: Promise<{
    userId: string;
  }>;
};

type Skill = { id: string; skillName: string; createdAt?: string };
type ProfileProof = ExploreProof & { createdAt?: string };

function Figure({ value, label }: { value: ReactNode; label: string }) {
  return (
    <div>
      <dd className="text-2xl leading-none font-semibold tabular-nums">
        {value}
      </dd>
      <dt className="mt-1 text-xs text-ink-3">{label}</dt>
    </div>
  );
}

function Heading({ children }: { children: ReactNode }) {
  return <h2 className="text-lg font-semibold tracking-tight">{children}</h2>;
}

export default async function PublicProfilePage({
  params,
}: PublicProfilePageProps) {
  const { userId } = await params;

  const [
    person,
    profile,
    skills,
    proofs,
    projects,
    reputation,
    skillReport,
    challenges,
    opportunities,
    professionalCareers,
    services,
    record,
  ] = await Promise.all([
    getPerson(userId).catch(() => null),
    getUserProfile(userId).catch(() => null),
    getBuilderSkills(userId).catch(() => [] as Skill[]),
    getUserProofs(userId).catch(() => [] as ProfileProof[]),
    getUserProjects(userId).catch((): Project[] => []),
    getReputation(userId).catch(() => null),
    getSkillReport(userId).catch(() => null),
    getChallenges().catch((): Challenge[] => []),
    getOpportunities({ posterId: userId }).catch((): Opportunity[] => []),
    getProfessionalCareers(userId).catch((): string[] => []),
    getServices({ ownerId: userId }).catch((): Service[] => []),
    getCollaborationRecord(userId).catch(() => null),
  ]);

  if (!person) {
    return (
      <WorkspaceShell active="explore" title="Profile">
        <section className="mx-auto max-w-md px-4 py-24 text-center">
          <p className="font-serif text-4xl italic">Hmm.</p>
          <h1 className="mt-4 text-xl font-semibold">
            We couldn&apos;t find that person
          </h1>
          <p className="mt-2 text-sm text-ink-2">
            The link may be incomplete, or the account may be gone.
          </p>
          <Link href="/explore" className="btn btn-primary mt-6">
            See who&apos;s here
          </Link>
        </section>
      </WorkspaceShell>
    );
  }

  const typedSkills = skills as Skill[];
  const name = person.fullName;
  const role = normalizeRole(person.role);
  const builder = role === "MEMBER" || role === "EXPERT";
  const work = [...(proofs as ProfileProof[])].sort(
    (a, b) =>
      Number(b.reviewStatus === "VERIFIED") -
      Number(a.reviewStatus === "VERIFIED"),
  );
  const verified = work.filter(
    (proof) => proof.reviewStatus === "VERIFIED",
  ).length;
  const reviews = work.reduce(
    (sum, proof) => sum + (proof.reviewCount || 0),
    0,
  );
  const rated = Boolean(reputation?.ratingCount && reputation.overall !== null);
  const activityDates = [
    ...work.map((p) => p.createdAt),
    ...typedSkills.map((s) => s.createdAt),
  ];

  const openings = [
    ...challenges
      .filter((c) => c.creatorId === userId && c.open)
      .map((c) => ({
        key: c.id,
        kind: "Challenge",
        title: c.title,
        detail: categoryLabel(c.careerCategory),
        href: `/challenges/${c.id}`,
      })),
    ...services
      .filter((service) => service.active)
      .map((service) => ({
        key: service.id,
        kind: "Service",
        title: service.title,
        detail: `${formatPrice(service.price, service.currency)} · ${categoryLabel(service.career)}`,
        href: `/services/${service.id}`,
      })),
    ...opportunities
      .filter((o) => o.open)
      .map((o) => ({
        key: o.id,
        kind: opportunityTypeLabel(o.type),
        title: o.title,
        detail: o.location || categoryLabel(o.careerCategory),
        href: `/opportunities/${o.id}`,
      })),
  ];

  const meta = [
    ...professionalCareers.map(
      (career) => `Professional in ${categoryLabel(career)}`,
    ),
    role !== "MEMBER" ? ROLE_LABELS[role] : null,
    profile?.location,
    profile?.availability,
  ].filter(Boolean);
  const worked = Boolean(
    record &&
    (record.completedProjects > 0 ||
      record.tasksDone > 0 ||
      record.activeProjects > 0),
  );
  const hasSide = typedSkills.length > 0 || rated || worked;
  const hasMain = Boolean(
    profile?.story ||
    profile?.buildingNow ||
    work.length ||
    projects.length ||
    openings.length,
  );

  return (
    <WorkspaceShell active="explore" title={name}>
      <ViewBeacon kind="PROFILE" objectId={userId} ownerId={userId} />
      <CraftPatterns />
      <div className="page-detail">
        <header className="flex flex-col gap-5 sm:flex-row sm:items-start sm:justify-between">
          <div className="flex min-w-0 items-center gap-5">
            <Avatar name={name} size={80} />
            <div className="min-w-0">
              <h1 className="font-serif text-4xl leading-tight tracking-tight md:text-5xl">
                {name}
              </h1>
              {profile?.headline && (
                <p className="mt-1 text-ink-2">{profile.headline}</p>
              )}
              {meta.length > 0 && (
                <p className="mt-1 text-sm text-ink-3">{meta.join(" · ")}</p>
              )}
            </div>
          </div>
          <div className="flex shrink-0 flex-col items-start gap-2 sm:items-end">
            <div className="flex flex-wrap justify-end gap-2">
              <EditOwnProfile userId={userId} />
              <MessageButton userId={userId} name={name} />
              <SaveButton kind="PERSON" targetId={userId} title={name} />
              <ShareProfile />
            </div>
            <Link href={`/verify/${userId}`} className="text-xs text-ink-3 hover:text-ink">
              Verified record
            </Link>
            <ReportButton
              targetType="PERSON"
              targetId={userId}
              targetTitle={name}
            />
          </div>
        </header>

        {(verified > 0 || reviews > 0 || rated || projects.length > 0) && (
          <dl className="mt-8 flex flex-wrap gap-x-12 gap-y-5 border-y border-line py-5">
            {verified > 0 && (
              <Figure
                value={verified}
                label={verified === 1 ? "verified proof" : "verified proofs"}
              />
            )}
            {reviews > 0 && (
              <Figure
                value={reviews}
                label={
                  reviews === 1 ? "review from peers" : "reviews from peers"
                }
              />
            )}
            {rated && (
              <Figure
                value={reputation!.overall!.toFixed(1)}
                label="rating from teammates"
              />
            )}
            {projects.length > 0 && (
              <Figure
                value={projects.length}
                label={projects.length === 1 ? "team project" : "team projects"}
              />
            )}
          </dl>
        )}

        <div
          className={`mt-10 grid gap-x-16 gap-y-12 ${hasSide ? "lg:grid-cols-[minmax(0,1fr)_280px]" : ""}`}
        >
          <div className="min-w-0 space-y-12">
            {!hasMain && (
              <p className="text-ink-2">
                {builder
                  ? `${firstName(name) || "They"} just joined. Their work will show up here as they share it.`
                  : `${name} just joined. What they offer will show up here.`}
              </p>
            )}

            {(profile?.story || profile?.buildingNow) && (
              <section>
                {profile?.story && (
                  <p className="max-w-2xl font-serif text-2xl leading-snug whitespace-pre-line">
                    {profile.story}
                  </p>
                )}
                {profile?.buildingNow && (
                  <p className="mt-4 max-w-2xl text-sm leading-6 text-ink-2">
                    <span className="text-ink-3">Building now: </span>
                    {profile.buildingNow}
                  </p>
                )}
              </section>
            )}

            {openings.length > 0 && (
              <section>
                <Heading>Open with {name}</Heading>
                <ul className="mt-2 divide-y divide-line">
                  {openings.map((opening) => (
                    <li key={opening.key}>
                      <Link
                        href={opening.href}
                        className="group flex items-baseline gap-3 py-3"
                      >
                        <span className="w-24 shrink-0 text-xs text-ink-3">
                          {opening.kind}
                        </span>
                        <span className="min-w-0">
                          <span className="block truncate text-sm font-medium group-hover:underline">
                            {opening.title}
                          </span>
                          <span className="block truncate text-xs text-ink-3">
                            {opening.detail}
                          </span>
                        </span>
                      </Link>
                    </li>
                  ))}
                </ul>
              </section>
            )}

            {work.length > 0 && (
              <section>
                <Heading>Work</Heading>
                <ul className="mt-4 grid gap-4 sm:grid-cols-2">
                  {work.map((proof) => (
                    <WorkCard
                      key={proof.id}
                      proof={proof}
                      ownerName={name}
                      hideOwner
                    />
                  ))}
                </ul>
              </section>
            )}

            {projects.length > 0 && (
              <section>
                <Heading>Built with others</Heading>
                <ul className="card mt-3 divide-y divide-line overflow-hidden">
                  {projects.map((project) => (
                    <ProjectRow key={project.id} project={project} />
                  ))}
                </ul>
              </section>
            )}

            {work.length > 0 && (
              <section>
                <Heading>Activity</Heading>
                <div className="mt-3">
                  <ActivityGraph dates={activityDates} weeks={52} />
                </div>
              </section>
            )}
          </div>

          {hasSide && (
            <aside className="space-y-8 text-sm">
              {typedSkills.length > 0 && (
                <section>
                  <h2 className="text-sm font-semibold">Skills</h2>
                  {skillReport ? (
                    <ul className="mt-3 space-y-2">
                      {[...skillReport.skills]
                        .sort(
                          (a, b) =>
                            LEVEL_ORDER.indexOf(a.level) -
                            LEVEL_ORDER.indexOf(b.level),
                        )
                        .map((check) => (
                          <li
                            key={check.skill}
                            className="flex items-center justify-between gap-2"
                          >
                            <span className="min-w-0 truncate text-[13px]">
                              {check.skill}
                            </span>
                            <span title={SKILL_LEVELS[check.level].detail}>
                              <Badge tone={SKILL_LEVELS[check.level].tone}>
                                {SKILL_LEVELS[check.level].label}
                              </Badge>
                            </span>
                          </li>
                        ))}
                    </ul>
                  ) : (
                    <div className="mt-3 flex flex-wrap gap-1.5">
                      {typedSkills.map((skill) => (
                        <span
                          key={skill.id}
                          className="rounded-md bg-paper-2 px-2 py-1 text-[13px]"
                        >
                          {skill.skillName}
                        </span>
                      ))}
                    </div>
                  )}
                </section>
              )}

              {(rated || worked) && (
                <section
                  className={
                    typedSkills.length > 0 ? "border-t border-line pt-6" : ""
                  }
                >
                  <h2 className="text-sm font-semibold">
                    How they work with others
                  </h2>
                  <ReputationCard reputation={reputation} />
                  {record && (
                    <CollaborationRecordCard
                      record={record}
                      firstName={firstName(name) || "they"}
                    />
                  )}
                </section>
              )}
            </aside>
          )}
        </div>
      </div>
    </WorkspaceShell>
  );
}
