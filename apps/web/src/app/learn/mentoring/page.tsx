import Link from "next/link";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import PageIntro from "../../../components/ui/PageIntro";
import MyMentoring from "../../../components/mentoring/MyMentoring";

export default function MentoringPage() {
  const crumb = (
    <span>
      <Link href="/learn" className="text-ink-3 hover:text-ink">
        Learn
      </Link>
      <span className="text-ink-3"> / </span>Your mentoring
    </span>
  );
  return (
    <WorkspaceShell active="learn" title={crumb}>
      <main className="page">
        <PageIntro
          title="Your mentoring"
          action={
            <Link href="/learn/mentors" className="btn btn-secondary">
              Browse mentors
            </Link>
          }
        >
          Who&apos;s guiding you, who you&apos;re guiding, and the notes you keep together. Only the two people in a
          mentorship see what&apos;s in it.
        </PageIntro>
        <MyMentoring />
      </main>
    </WorkspaceShell>
  );
}
