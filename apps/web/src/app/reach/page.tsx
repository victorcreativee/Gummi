import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import ReachView from "../../components/reach/ReachView";

export default function ReachPage() {
  return (
    <WorkspaceShell active="journey" title="Your reach">
      <main className="page">
        <PageIntro title="Your reach">
          Who has been looking at your profile and proofs, and how often people
          hiring save you. Counts only, never names, and only you see them.
        </PageIntro>
        <ReachView />
      </main>
    </WorkspaceShell>
  );
}
