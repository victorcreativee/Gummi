"use client";

import Link from "next/link";
import WorkspaceShell from "../../../../components/workspace/WorkspaceShell";
import PathForm from "../../../../components/learn/PathForm";
import { ArrowLeftIcon } from "../../../../components/ui/Icons";
import { canTeach, useStoredUser } from "../../../../lib/session";

export default function NewPathPage() {
  const user = useStoredUser();
  const crumb = (
    <span>
      <Link href="/learn/paths" className="text-ink-3 hover:text-ink">
        Paths
      </Link>
      <span className="text-ink-3"> / </span>New
    </span>
  );

  if (!user || !canTeach(user.role)) {
    return (
      <WorkspaceShell active="learn" title={crumb}>
        <main className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">Paths are made by Experts</h1>
          <p className="mt-2 text-sm text-ink-2">
            Experts have proven themselves in their field, so their route through it is worth following.
          </p>
          <Link href="/learn/paths" className="btn btn-primary mt-6">
            Browse paths
          </Link>
        </main>
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <main className="page-form">
        <Link href="/learn/paths" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All paths
        </Link>
        <h1 className="mt-6 text-3xl font-semibold tracking-tight">Make a learning path</h1>
        <p className="mt-2 text-sm text-ink-2">
          Lay out the route you&apos;d give someone starting in your field: what to do, in what order. It stays a draft
          until you publish it.
        </p>
        <PathForm />
      </main>
    </WorkspaceShell>
  );
}
