import Link from "next/link";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import StartProjectButton from "../../components/project/StartProjectButton";
import ProjectRow from "../../components/project/ProjectRow";
import { getPeople, getProjects, type PersonCard, type Project, type ProjectStatus } from "../../lib/api";
import { PROJECT_STATUS_LABELS } from "../../lib/format";
import { namedProject } from "../../lib/names";

type ProjectsPageProps = {
  searchParams: Promise<{ status?: string }>;
};

const TABS: { value?: ProjectStatus; label: string }[] = [
  { value: "LOOKING_FOR_MEMBERS", label: "Recruiting" },
  { value: "IN_PROGRESS", label: "In progress" },
  { value: "COMPLETED", label: "Completed" },
  { value: undefined, label: "All" },
];

export default async function ProjectsPage({ searchParams }: ProjectsPageProps) {
  const { status } = await searchParams;
  // Recruiting is the default view: it's where someone can act.
  const selected =
    status === "ALL"
      ? undefined
      : status && status in PROJECT_STATUS_LABELS
        ? (status as ProjectStatus)
        : "LOOKING_FOR_MEMBERS";
  const [found, people] = await Promise.all([
    getProjects(selected).catch((): Project[] => []),
    getPeople().catch((): PersonCard[] => []),
  ]);
  const projects = found.map((project) => namedProject(project, people));

  return (
    <WorkspaceShell active="projects" title="Projects">
      <main className="page">
        <header className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h1 className="text-3xl font-semibold tracking-tight">Projects</h1>
            <p className="mt-2 max-w-xl text-sm text-ink-2">
              Real teams building real things. When a project is completed, teammates rate each
              other on reliability, contribution, communication and delivery.
            </p>
          </div>
          <StartProjectButton />
        </header>

        <nav className="mt-8 flex flex-wrap gap-1.5" aria-label="Filter by status">
          {TABS.map(({ value, label }) => {
            const active = value === selected;
            return (
              <Link
                key={label}
                href={`/projects?status=${value || "ALL"}`}
                aria-current={active ? "page" : undefined}
                className={`rounded-md border px-2.5 py-1 text-sm ${
                  active ? "border-ink bg-ink text-canvas" : "border-line text-ink-2 hover:bg-paper-2"
                }`}
              >
                {label}
              </Link>
            );
          })}
        </nav>

        {projects.length > 0 ? (
          <ul className="card-list mt-6">
            {projects.map((project) => (
              <ProjectRow key={project.id} project={project} />
            ))}
          </ul>
        ) : (
          <div className="mt-6 rounded-lg border border-dashed border-line-2 px-6 py-12 text-center">
            <p className="font-medium">
              {selected === "LOOKING_FOR_MEMBERS"
                ? "No teams are recruiting right now"
                : "Nothing to show here yet"}
            </p>
            <p className="mt-1 text-sm text-ink-2">
              Members, Experts and Organizations can start a project and invite people in.
            </p>
          </div>
        )}
      </main>
    </WorkspaceShell>
  );
}
