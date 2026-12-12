import Link from "next/link";
import WorkspaceShell from "../../../../components/workspace/WorkspaceShell";
import { ArrowLeftIcon } from "../../../../components/ui/Icons";
import MentorshipRoom from "../../../../components/mentoring/MentorshipRoom";

export default async function MentorshipPage({ params }: { params: Promise<{ mentorshipId: string }> }) {
  const { mentorshipId } = await params;
  const crumb = (
    <span>
      <Link href="/learn/mentoring" className="text-ink-3 hover:text-ink">
        Your mentoring
      </Link>
      <span className="text-ink-3"> / </span>Mentorship
    </span>
  );
  return (
    <WorkspaceShell active="learn" title={crumb}>
      <main className="page-detail">
        <Link href="/learn/mentoring" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> Your mentoring
        </Link>
        <MentorshipRoom id={mentorshipId} />
      </main>
    </WorkspaceShell>
  );
}
