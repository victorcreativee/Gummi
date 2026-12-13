import Link from "next/link";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import PageIntro from "../../../components/ui/PageIntro";
import WatchingList from "../../../components/scout/WatchingList";

export default function WatchingPage() {
  const crumb = (
    <span>
      <Link href="/ventures" className="text-ink-3 hover:text-ink">
        Ventures
      </Link>
      <span className="text-ink-3"> / </span>Watching
    </span>
  );
  return (
    <WorkspaceShell active="opportunities" title={crumb}>
      <main className="page">
        <PageIntro title="Ventures you're watching">
          Their latest progress, with anything new since you last looked at the
          top. Founders see how many people watch, never who.
        </PageIntro>
        <WatchingList />
      </main>
    </WorkspaceShell>
  );
}
