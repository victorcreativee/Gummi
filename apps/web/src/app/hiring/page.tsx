import Link from "next/link";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import HiringDeskView from "../../components/hiring/HiringDeskView";

export default function HiringDeskPage() {
  const crumb = (
    <span>
      <Link href="/opportunities" className="text-ink-3 hover:text-ink">
        Opportunities
      </Link>
      <span className="text-ink-3"> / </span>Hiring desk
    </span>
  );
  return (
    <WorkspaceShell active="opportunities" title={crumb}>
      <main className="page">
        <PageIntro title="Your hiring desk">
          Every role you&apos;re hiring for, who is at each step, and who has
          waited too long for an answer. Only you see this.
        </PageIntro>
        <HiringDeskView />
      </main>
    </WorkspaceShell>
  );
}
