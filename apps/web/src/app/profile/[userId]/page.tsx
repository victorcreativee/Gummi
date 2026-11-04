import Link from "next/link";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import { EditOwnProfile } from "../../../components/profile/ViewerLinks";
import ActivityGraph from "../../../components/workspace/ActivityGraph";
import ProofCard, { type Proof } from "../../../components/proof/ProofCard";
import ProjectRow from "../../../components/project/ProjectRow";
import ReputationCard from "../../../components/project/ReputationCard";
import Avatar from "../../../components/ui/Avatar";
import Badge from "../../../components/ui/Badge";
import { ROLE_LABELS, normalizeRole } from "../../../lib/roles";
import {
  ArrowLeftIcon,
  ClockIcon,
  LedgerIcon,
  PinIcon,
  SparkIcon,
} from "../../../components/ui/Icons";
import {
  getBuilderSkills,
  getSkillReport,
  getPerson,
  getReputation,
  getUserProfile,
  getUserProjects,
  getUserProofs,
  type Project,
  type SkillLevel,
} from "../../../lib/api";
import { SKILL_LEVELS } from "../../../lib/format";

// The strongest evidence comes first.
const LEVEL_ORDER: SkillLevel[] = ["PROVEN", "VERIFIED", "REVIEWED", "SHOWN", "CLAIMED"];

type PublicProfilePageProps = {
  params: Promise<{
    userId: string;
  }>;
};

type Skill = { id: string; skillName: string; createdAt?: string };

export default async function PublicProfilePage({
  params,
}: PublicProfilePageProps) {
  const { userId } = await params;

  const [person, profile, skills, proofs, projects, reputation, skillReport] = await Promise.all([
    getPerson(userId).catch(() => null),
    getUserProfile(userId).catch(() => null),
    getBuilderSkills(userId).catch(() => [] as Skill[]),
    getUserProofs(userId).catch(() => [] as Proof[]),
    getUserProjects(userId).catch((): Project[] => []),
    getReputation(userId).catch(() => null),
    getSkillReport(userId).catch(() => null),
  ]);

  const typedSkills = skills as Skill[];
  const typedProofs = proofs as Proof[];
  const name = person?.fullName || "GUMMI member";
  const role = normalizeRole(person?.role);
  const activityDates = [
    ...typedProofs.map((p) => p.createdAt),
    ...typedSkills.map((s) => s.createdAt),
  ];

  return (
    <WorkspaceShell active="explore" title={name}>
      <div className="page-detail">
        <Link href="/explore" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> Explore people
        </Link>

        <div className="mt-6 grid gap-10 md:grid-cols-[260px_minmax(0,1fr)] lg:gap-14">
          {/* Identity column (GitHub-style) */}
          <aside className="text-sm">
            <Avatar name={person?.fullName} size={96} />
            <h1 className="mt-5 text-2xl leading-tight font-semibold tracking-tight">{name}</h1>
            {role !== "MEMBER" && (
              <p className="mt-2">
                <Badge tone="brand">{ROLE_LABELS[role]}</Badge>
              </p>
            )}
            {profile?.headline && <p className="mt-2 text-[15px] leading-6 text-ink-2">{profile.headline}</p>}

            <ul className="mt-4 space-y-2 text-ink-2">
              <li className="flex items-center gap-2">
                <PinIcon size={15} className="text-ink-3" />
                {profile?.location || "Location not added"}
              </li>
              <li className="flex items-center gap-2">
                <ClockIcon size={15} className="text-ink-3" />
                {profile?.availability || "Availability not added"}
              </li>
              <li className="flex items-center gap-2">
                <LedgerIcon size={15} className="text-ink-3" />
                <span>
                  <span className="font-medium text-ink">{typedProofs.length}</span>{" "}
                  proofs ·{" "}
                  <span className="font-medium text-ink">{typedSkills.length}</span>{" "}
                  skills
                </span>
              </li>
            </ul>

            <EditOwnProfile userId={userId} />

            <div className="mt-6 rounded-lg border border-line bg-paper p-4">
              <p className="eyebrow flex items-center gap-1.5">
                <SparkIcon size={13} /> Building now
              </p>
              <p className="mt-2 leading-6 text-ink">
                {profile?.buildingNow || "Nothing shared yet."}
              </p>
            </div>

            <div className="mt-6 border-t border-line pt-6">
              <p className="eyebrow">Skills</p>
              {typedSkills.length === 0 ? (
                <p className="mt-3 text-ink-3">No skills added yet.</p>
              ) : skillReport ? (
                <ul className="mt-3 space-y-2">
                  {[...skillReport.skills]
                    .sort((a, b) => LEVEL_ORDER.indexOf(a.level) - LEVEL_ORDER.indexOf(b.level))
                    .map((check) => (
                      <li key={check.skill} className="flex items-center justify-between gap-2">
                        <span className="min-w-0 truncate text-[13px]">{check.skill}</span>
                        <span title={SKILL_LEVELS[check.level].detail}>
                          <Badge tone={SKILL_LEVELS[check.level].tone}>{SKILL_LEVELS[check.level].label}</Badge>
                        </span>
                      </li>
                    ))}
                </ul>
              ) : (
                <div className="mt-3 flex flex-wrap gap-1.5">
                  {typedSkills.map((skill) => (
                    <span key={skill.id} className="rounded-md bg-paper-2 px-2 py-1 text-[13px]">
                      {skill.skillName}
                    </span>
                  ))}
                </div>
              )}
            </div>

            <div className="mt-6 border-t border-line pt-6">
              <p className="eyebrow">Collaboration</p>
              <ReputationCard reputation={reputation} />
            </div>
          </aside>

          {/* Content column */}
          <div className="min-w-0 space-y-10">
            <section className="card overflow-hidden">
              <div className="border-b border-line bg-paper px-5 py-2.5 font-mono text-xs text-ink-3">
                story.md
              </div>
              <div className="px-5 py-6 md:px-7">
                {profile?.story ? (
                  <p className="font-serif text-[22px] leading-relaxed whitespace-pre-line text-ink">
                    {profile.story}
                  </p>
                ) : (
                  <p className="text-sm text-ink-3">
                    This person hasn&apos;t shared their story yet.
                  </p>
                )}
              </div>
            </section>

            <section>
              <h2 className="text-sm font-semibold">Activity</h2>
              <div className="card mt-3 p-5">
                <ActivityGraph dates={activityDates} weeks={52} />
              </div>
            </section>

            <section>
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold">Proof</h2>
                <span className="text-xs text-ink-3">
                  {typedProofs.length} {typedProofs.length === 1 ? "item" : "items"}
                </span>
              </div>

              <div className="card mt-3 divide-y divide-line overflow-hidden">
                {typedProofs.length === 0 ? (
                  <div className="px-6 py-10 text-center">
                    <p className="text-sm font-semibold">No proof yet</p>
                    <p className="mx-auto mt-1 max-w-sm text-sm leading-6 text-ink-2">
                      Projects, case studies and portfolio links will appear
                      here as they&apos;re shared.
                    </p>
                  </div>
                ) : (
                  typedProofs.map((proof) => <ProofCard key={proof.id} proof={proof} />)
                )}
              </div>
            </section>

            <section>
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold">Projects</h2>
                <span className="text-xs text-ink-3">
                  {projects.length} {projects.length === 1 ? "team" : "teams"}
                </span>
              </div>

              {projects.length === 0 ? (
                <div className="card mt-3 px-6 py-10 text-center">
                  <p className="text-sm font-semibold">No teams yet</p>
                  <p className="mx-auto mt-1 max-w-sm text-sm leading-6 text-ink-2">
                    Projects this person builds with others will appear here.
                  </p>
                </div>
              ) : (
                <ul className="card mt-3 divide-y divide-line overflow-hidden">
                  {projects.map((project) => (
                    <ProjectRow key={project.id} project={project} />
                  ))}
                </ul>
              )}
            </section>
          </div>
        </div>
      </div>
    </WorkspaceShell>
  );
}
