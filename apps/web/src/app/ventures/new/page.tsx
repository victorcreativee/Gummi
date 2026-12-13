"use client";

import Link from "next/link";
import { use } from "react";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import VentureForm from "../../../components/venture/VentureForm";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { canBuild, useStoredUser } from "../../../lib/session";

export default function NewVenturePage({
  searchParams,
}: {
  searchParams: Promise<{ project?: string }>;
}) {
  const { project } = use(searchParams);
  const user = useStoredUser();
  const crumb = (
    <span>
      <Link href="/ventures" className="text-ink-3 hover:text-ink">
        Ventures
      </Link>
      <span className="text-ink-3"> / </span>Launch
    </span>
  );

  return (
    <WorkspaceShell active="opportunities" title={crumb}>
      <main className="page-form">
        <Link href="/ventures" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All ventures
        </Link>
        <h1 className="mt-6 text-3xl font-semibold tracking-tight">
          Launch a venture
        </h1>
        <p className="mt-2 text-sm text-ink-2">
          Turn a project your team delivered into a startup or organization.
          Partners see what you built together and what your teammates said
          about each other, so you don&apos;t need to know anyone to be taken
          seriously.
        </p>
        {!user ? (
          <p className="mt-8 text-sm">
            <Link href="/login" className="link font-medium">
              Log in
            </Link>{" "}
            to launch a venture.
          </p>
        ) : !canBuild(user.role) ? (
          <p className="mt-8 text-sm text-ink-2">
            Ventures grow out of projects built by Members and Experts.
          </p>
        ) : (
          <VentureForm projectId={project} />
        )}
      </main>
    </WorkspaceShell>
  );
}
