import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import SavedList from "../../components/workspace/SavedList";

export default function SavedPage() {
  return (
    <WorkspaceShell active="journey" title="Saved">
      <main className="page max-w-3xl">
        <PageIntro title="Saved">
          Things you want to come back to. Only you can see this list. Save
          anything with the Save button on its page. If a saved opportunity or
          challenge is about to close and you haven&apos;t applied or submitted,
          we&apos;ll remind you two days before.
        </PageIntro>
        <SavedList />
      </main>
    </WorkspaceShell>
  );
}
