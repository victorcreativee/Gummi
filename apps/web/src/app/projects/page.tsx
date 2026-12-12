import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import FilterChips from "../../components/ui/FilterChips";
import EmptyPanel from "../../components/ui/EmptyPanel";
import StartProjectButton from "../../components/project/StartProjectButton";
import ProjectRow from "../../components/project/ProjectRow";
import TeamsForYou from "../../components/project/TeamsForYou";
import {
  getPeople,
  getProjects,
  type PersonCard,
  type Project,
  type ProjectStatus,
} from "../../lib/api";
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

export default async function ProjectsPage({
  searchParams,
}: ProjectsPageProps) {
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
        <PageIntro
          title="Build something real, together."
          action={<StartProjectButton />}
        >
          Join a team or start one. Leads can invite proven people Gummi
          suggests. When a project is done, teammates rate each other on
          reliability, contribution, communication and delivery.
        </PageIntro>

        <TeamsForYou />

        <FilterChips
          label="Filter by status"
          items={TABS.map(({ value, label }) => ({
            label,
            href: `/projects?status=${value || "ALL"}`,
            active: value === selected,
          }))}
        />

        {projects.length > 0 ? (
          <ul className="card-list mt-6">
            {projects.map((project) => (
              <ProjectRow
                key={project.id}
                project={project}
                hideStatus={selected !== undefined}
              />
            ))}
          </ul>
        ) : (
          <EmptyPanel
            title={
              selected === "LOOKING_FOR_MEMBERS"
                ? "No teams are recruiting right now"
                : "Nothing to show here yet"
            }
          >
            Professionals can start one, or join a team.
          </EmptyPanel>
        )}
      </main>
    </WorkspaceShell>
  );
}
