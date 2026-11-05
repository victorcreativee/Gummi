"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import SessionForm from "../../../components/learn/SessionForm";
import { createLearningSession } from "../../../lib/api";
import { useStoredUser } from "../../../lib/session";
import { useAccess } from "../../../lib/access";

export default function NewSessionPage() {
  const router = useRouter();
  const user = useStoredUser();
  const { ready, canTeach } = useAccess();

  const crumb = (
    <span>
      <Link href="/learn" className="text-ink-3 hover:text-ink">
        Learn
      </Link>
      <span className="text-ink-3"> / </span>New session
    </span>
  );

  if (!user || (ready && !canTeach)) {
    return (
      <WorkspaceShell active="learn" title={crumb}>
        <main className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">Teaching is for Professionals</h1>
          <p className="mt-2 text-sm text-ink-2">
            {user
              ? user.role === "MEMBER"
                ? "Pass the three checks in a career, and you can teach it."
                : "Sessions are taught by Experts and Professionals."
              : "Log in to host a session."}
          </p>
          <Link href={user ? "/professional" : "/login"} className="btn btn-primary mt-6">
            {user ? "Get evaluated" : "Log in"}
          </Link>
        </main>
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <main className="page-form">
        <Link href="/learn" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All sessions
        </Link>

        <h1 className="mt-6 text-3xl font-semibold tracking-tight">Host a session</h1>
        <p className="mt-2 text-sm text-ink-2">
          Teach something you do for real. Keep it practical and affordable, and give people
          something to build afterwards.
        </p>

        <SessionForm
          hostId={user.id}
          submitLabel="Publish session"
          submittingLabel="Publishing…"
          cancelHref="/learn"
          onSubmit={async (values) => {
            const session = await createLearningSession(values);
            router.push(`/learn/${session.id}`);
          }}
        />
      </main>
    </WorkspaceShell>
  );
}
