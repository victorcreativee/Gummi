import Link from "next/link";
import ProjectStatusBadge from "./ProjectStatusBadge";
import TeamSeats from "./TeamSeats";
import type { Project } from "../../lib/api";
import { splitList } from "../../lib/format";

type ProjectRowProps = {
  project: Project;
  /** For a list that is already filtered to one status. */
  hideStatus?: boolean;
};

export default function ProjectRow({ project, hideStatus = false }: ProjectRowProps) {
  const roles = project.status === "LOOKING_FOR_MEMBERS" ? splitList(project.neededRoles) : [];
  return (
    <li>
      <Link href={`/projects/${project.id}`} className="flex h-full flex-col px-4 py-4 hover:bg-paper">
        <div className="flex items-start justify-between gap-4">
          <div className="min-w-0">
            <p className="font-medium">{project.title}</p>
            {project.description && (
              <p className="mt-1 line-clamp-2 text-sm text-ink-2">{project.description}</p>
            )}
          </div>
          {!hideStatus && <ProjectStatusBadge status={project.status} />}
        </div>
        {roles.length > 0 && (
          <div className="mt-3 flex flex-wrap items-center gap-1.5">
            <span className="text-xs text-ink-3">Needs</span>
            {roles.map((role) => (
              <span key={role} className="rounded-md bg-paper-2 px-1.5 py-0.5 text-xs text-ink-2">
                {role}
              </span>
            ))}
          </div>
        )}
        <div className="mt-auto flex flex-wrap items-center justify-between gap-x-4 gap-y-1 pt-3 text-xs text-ink-3">
          <span className="flex items-center gap-2 tabular-nums">
            <TeamSeats taken={project.memberCount} size={project.teamSize} />
            {project.memberCount} of {project.teamSize} people
          </span>
          <span>Led by {project.ownerName || "Gummi member"}</span>
        </div>
      </Link>
    </li>
  );
}
