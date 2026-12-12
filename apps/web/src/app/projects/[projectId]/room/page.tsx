import Link from "next/link";
import WorkspaceShell from "../../../../components/workspace/WorkspaceShell";
import TeamRoomView from "../../../../components/room/TeamRoomView";

type RoomPageProps = { params: Promise<{ projectId: string }> };

export default async function RoomPage({ params }: RoomPageProps) {
  const { projectId } = await params;
  const crumb = (
    <span>
      <Link href="/projects" className="text-ink-3 hover:text-ink">
        Projects
      </Link>
      <span className="text-ink-3"> / </span>
      <Link
        href={`/projects/${projectId}`}
        className="text-ink-3 hover:text-ink"
      >
        Project
      </Link>
      <span className="text-ink-3"> / </span>Team room
    </span>
  );
  return (
    <WorkspaceShell active="projects" title={crumb}>
      <main className="page">
        <TeamRoomView projectId={projectId} />
      </main>
    </WorkspaceShell>
  );
}
