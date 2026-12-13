import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import PageIntro from "../../../components/ui/PageIntro";
import AccountSecurity from "../../../components/workspace/AccountSecurity";

export default function AccountSettingsPage() {
  return (
    <WorkspaceShell active="home" title="Account">
      <main className="page max-w-2xl">
        <PageIntro title="Account">
          Your sign-in details. Changing your password, or signing out
          everywhere, ends every other session; this device stays signed in.
        </PageIntro>
        <AccountSecurity />
      </main>
    </WorkspaceShell>
  );
}
