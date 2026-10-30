import Link from "next/link";
import type { ReactNode } from "react";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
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
import { formatDate, splitList } from "../../../lib/format";
import { namedMembers, namedProject } from "../../../lib/names";
import { ROLE_LABELS, normalizeRole } from "../../../lib/roles";

type ProjectPageProps = {
  params: Promise<{ projectId: string }>;
};

function Property({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="grid grid-cols-[120px_1fr] items-start gap-3 py-1.5 text-sm sm:grid-cols-[160px_1fr] lg:grid-cols-[96px_1fr]">
      <dt className="pt-0.5 text-ink-3">{label}</dt>
      <dd className="min-w-0 text-ink">{children}</dd>
    </div>
  );
}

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
    <span>
      <Link href="/projects" className="text-ink-3 hover:text-ink">
        Projects
      </Link>
      {project && (
        <>
          <span className="text-ink-3"> / </span>
          {project.title}
        </>
      )}
    </span>
  );

  if (!project) {
    return (
      <WorkspaceShell active="projects" title={crumb}>
        <section className="mx-auto max-w-md px-4 py-24 text-center">
          <p className="font-serif text-4xl italic">Hmm.</p>
          <h1 className="mt-4 text-xl font-semibold">We couldn&apos;t find that project</h1>
          <p className="mt-2 text-sm text-ink-2">The link may be incomplete.</p>
          <Link href="/projects" className="btn btn-primary mt-6">
            All projects
          </Link>
        </section>
      </WorkspaceShell>
    );
  }

  const team = members.filter((m) => m.status === "ACCEPTED");
  const roles = splitList(project.neededRoles);

  return (
    <WorkspaceShell active="projects" title={crumb}>
      <article className="page-detail">
        <Link href="/projects" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All projects
        </Link>

        <div className="detail-grid mt-10">
          <header className="min-w-0">
            <h1 className="text-4xl leading-tight font-semibold tracking-tight md:text-[44px]">
              {project.title}
            </h1>
          </header>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <dl className="border-y border-line py-3">
                <Property label="Status">
                  <ProjectStatusBadge status={project.status} />
                </Property>
                <Property label="Led by">
                  {project.ownerName || "GUMMI member"}
                  {project.ownerRole && (
                    <span className="text-ink-3"> · {ROLE_LABELS[normalizeRole(project.ownerRole)]}</span>
                  )}
                </Property>
                <Property label="Team">
                  <span className="tabular-nums">
                    {project.memberCount} of {project.teamSize} people
                  </span>
                </Property>
                {roles.length > 0 && project.status === "LOOKING_FOR_MEMBERS" && (
                  <Property label="Looking for">
                    <span className="flex flex-wrap gap-1.5">
                      {roles.map((role) => (
                        <span key={role} className="rounded-md bg-paper-2 px-1.5 py-0.5 text-xs text-ink-2">
                          {role}
                        </span>
                      ))}
                    </span>
                  </Property>
                )}
                {project.createdAt && <Property label="Started">{formatDate(project.createdAt)}</Property>}
                {project.completedAt && (
                  <Property label="Completed">{formatDate(project.completedAt)}</Property>
                )}
              </dl>
            </div>
          </aside>

          <div className="min-w-0">
            {project.description && (
              <p className="mt-10 text-[17px] leading-8 whitespace-pre-line text-ink">
                {project.description}
              </p>
            )}

            <section id="team" className="mt-16 scroll-mt-20 border-t border-line pt-10">
              <h2 className="text-lg font-semibold tracking-tight">
                Team <span className="font-normal text-ink-3">{team.length}</span>
              </h2>
              <ul className="mt-4 divide-y divide-line rounded-lg border border-line">
                {team.map((member) => (
                  <li key={member.id}>
                    <Link
                      href={`/profile/${member.userId}`}
                      className="flex items-center gap-3 px-4 py-3 hover:bg-paper"
                    >
                      <Avatar name={member.name || undefined} size={28} />
                      <div className="min-w-0 flex-1">
                        <p className="truncate text-sm font-medium">{member.name || "GUMMI member"}</p>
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

              <div className="mt-6">
                <ProjectPanel project={project} members={members} ratings={ratings} />
              </div>
            </section>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}
