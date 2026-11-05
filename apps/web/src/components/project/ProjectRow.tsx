import Link from "next/link";
import ProjectStatusBadge from "./ProjectStatusBadge";
import type { Project } from "../../lib/api";
import { splitList } from "../../lib/format";

export default function ProjectRow({ project }: { project: Project }) {
  const roles = project.status === "LOOKING_FOR_MEMBERS" ? splitList(project.neededRoles) : [];
  return (
    <li>
      <Link href={`/projects/${project.id}`} className="block px-4 py-4 hover:bg-paper">
        <div className="flex items-start justify-between gap-4">
          <div className="min-w-0">
            <p className="font-medium">{project.title}</p>
            {project.description && (
              <p className="mt-1 line-clamp-2 text-sm text-ink-2">{project.description}</p>
            )}
          </div>
          <ProjectStatusBadge status={project.status} />
        </div>
        {roles.length > 0 && (
          <div className="mt-2.5 flex flex-wrap gap-1.5">
            {roles.map((role) => (
              <span key={role} className="rounded-md bg-paper-2 px-1.5 py-0.5 text-xs text-ink-2">
                {role}
              </span>
            ))}
          </div>
        )}
        <p className="mt-2 text-xs text-ink-3 tabular-nums">
          {project.memberCount} of {project.teamSize} people · Led by{" "}
          {project.ownerName || "Gummi member"}
        </p>
      </Link>
    </li>
  );
}
