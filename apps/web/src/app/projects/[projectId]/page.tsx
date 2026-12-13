import Link from "next/link";
import SaveButton from "../../../components/ui/SaveButton";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import {
  DetailCrumb,
  DetailMissing,
  DetailTitle,
  PersonLink,
  Property,
  SectionTitle,
} from "../../../components/ui/Detail";
import ProjectJump from "../../../components/project/ProjectJump";
import TeamSeats from "../../../components/project/TeamSeats";
import ProjectPanel from "../../../components/project/ProjectPanel";
import ProjectStatusBadge from "../../../components/project/ProjectStatusBadge";
import Avatar from "../../../components/ui/Avatar";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import {
  getProject,
  getProjectMembers,
  getPeople,
  getProjectRatings,
  type PersonCard,
  type ProjectMember,
  type RatingPair,
} from "../../../lib/api";
import { categoryLabel, formatDate, splitList } from "../../../lib/format";
import { namedMembers, namedProject } from "../../../lib/names";
import { ROLE_LABELS, normalizeRole } from "../../../lib/roles";

type ProjectPageProps = {
  params: Promise<{ projectId: string }>;
};

export default async function ProjectPage({ params }: ProjectPageProps) {
  const { projectId } = await params;
  const [found, foundMembers, ratings, people] = await Promise.all([
    getProject(projectId).catch(() => null),
    getProjectMembers(projectId).catch((): ProjectMember[] => []),
    getProjectRatings(projectId).catch((): RatingPair[] => []),
    getPeople().catch((): PersonCard[] => []),
  ]);
  const project = found && namedProject(found, people);
  const members = namedMembers(foundMembers, people);

  const crumb = (
    <DetailCrumb href="/projects" section="Projects" title={project?.title} />
  );

  if (!project) {
    return (
      <WorkspaceShell active="projects" title={crumb}>
        <DetailMissing thing="project" href="/projects" back="All projects" />
      </WorkspaceShell>
    );
  }

  const team = members.filter((m) => m.status === "ACCEPTED");
  const roles = splitList(project.neededRoles);

  return (
    <WorkspaceShell active="projects" title={crumb}>
      <article className="page-detail">
        <div className="flex items-center justify-between gap-3">
          <Link href="/projects" className="btn btn-ghost btn-sm -ml-2.5">
            <ArrowLeftIcon size={14} /> All projects
          </Link>
          <SaveButton
            kind="PROJECT"
            targetId={project.id}
            title={project.title}
          />
        </div>

        <div className="detail-grid mt-10">
          <DetailTitle>{project.title}</DetailTitle>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <dl className="border-y border-line py-3">
                <Property label="Status">
                  <ProjectStatusBadge status={project.status} />
                </Property>
                <Property label="Led by">
                  <PersonLink
                    id={project.ownerId}
                    name={project.ownerName || "Gummi member"}
                    detail={
                      project.ownerRole
                        ? ROLE_LABELS[normalizeRole(project.ownerRole)]
                        : undefined
                    }
                  />
                </Property>
                <Property label="Team">
                  <span className="flex flex-wrap items-center gap-x-2 gap-y-1 tabular-nums">
                    {project.memberCount} of {project.teamSize} people
                    <TeamSeats
                      taken={project.memberCount}
                      size={project.teamSize}
                    />
                  </span>
                </Property>
                {roles.length > 0 &&
                  project.status === "LOOKING_FOR_MEMBERS" && (
                    <Property label="Looking for">
                      <span className="flex flex-wrap gap-1.5">
                        {roles.map((role) => (
                          <span
                            key={role}
                            className="rounded-md bg-paper-2 px-1.5 py-0.5 text-xs text-ink-2"
                          >
                            {role}
                          </span>
                        ))}
                      </span>
                    </Property>
                  )}
                {(project.careers?.length ?? 0) > 0 && (
                  <Property label="Fields">
                    {project.careers!.map(categoryLabel).join(", ")}
                  </Property>
                )}
                {project.createdAt && (
                  <Property label="Started">
                    {formatDate(project.createdAt)}
                  </Property>
                )}
                {project.completedAt && (
                  <Property label="Completed">
                    {formatDate(project.completedAt)}
                  </Property>
                )}
              </dl>
              {project.status === "LOOKING_FOR_MEMBERS" &&
                project.memberCount < project.teamSize && (
                  <ProjectJump
                    projectId={project.id}
                    excludeIds={[
                      project.ownerId,
                      ...members.map((m) => m.userId),
                    ]}
                  />
                )}
            </div>
          </aside>

          <div className="min-w-0">
            {project.description && (
              <p className="mt-8 text-[17px] leading-8 whitespace-pre-line text-ink">
                {project.description}
              </p>
            )}

            <section
              id="team"
              className="mt-16 scroll-mt-20 border-t border-line pt-10"
            >
              <SectionTitle count={team.length}>Team</SectionTitle>
              <ul className="mt-4 divide-y divide-line rounded-lg border border-line">
                {team.map((member) => (
                  <li key={member.id}>
                    <Link
                      href={`/profile/${member.userId}`}
                      className="flex items-center gap-3 px-4 py-3 hover:bg-paper"
                    >
                      <Avatar name={member.name || undefined} size={28} />
                      <div className="min-w-0 flex-1">
                        <p className="truncate text-sm font-medium">
                          {member.name || "Gummi member"}
                        </p>
                        <p className="text-xs text-ink-3">{member.teamRole}</p>
                      </div>
                      {member.userRole && (
                        <span className="text-xs text-ink-3">
                          {ROLE_LABELS[normalizeRole(member.userRole)]}
                        </span>
                      )}
                    </Link>
                  </li>
                ))}
              </ul>

              <div id="join" className="mt-6 scroll-mt-20">
                <ProjectPanel
                  project={project}
                  members={members}
                  ratings={ratings}
                />
              </div>
            </section>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}
