import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import PageIntro from "../../../components/ui/PageIntro";
import NotificationSettingsForm from "../../../components/workspace/NotificationSettingsForm";

export default function NotificationSettingsPage() {
  return (
    <WorkspaceShell active="home" title="Notification settings">
      <main className="page max-w-2xl">
        <PageIntro title="Notifications">
          Choose what counts as new. Anything you switch off still lands in your
          list, already read, so nothing is lost. Payments and notices about
          your account always come through.
        </PageIntro>
        <NotificationSettingsForm />
      </main>
    </WorkspaceShell>
  );
}
