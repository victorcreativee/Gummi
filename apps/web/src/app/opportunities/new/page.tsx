"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { createOpportunity } from "../../../lib/api";
import OpportunityForm from "../../../components/opportunity/OpportunityForm";
import { canOffer, useStoredUser } from "../../../lib/session";

export default function NewOpportunityPage() {
  const router = useRouter();
  const user = useStoredUser();

  const crumb = (
    <span>
      <Link href="/opportunities" className="text-ink-3 hover:text-ink">
        Opportunities
      </Link>
      <span className="text-ink-3"> / </span>New
    </span>
  );

  if (!user || !canOffer(user.role)) {
    return (
      <WorkspaceShell active="opportunities" title={crumb}>
        <main className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">
            Opportunities are offered by Organizations, Partners and Experts
          </h1>
          <p className="mt-2 text-sm text-ink-2">
            {user
              ? "Members earn them. Build proof and work well with teams, and they unlock."
              : "Log in to offer one."}
          </p>
          <Link href={user ? "/opportunities" : "/login"} className="btn btn-primary mt-6">
            {user ? "Browse opportunities" : "Log in"}
          </Link>
        </main>
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="opportunities" title={crumb}>
      <main className="page-form">
        <Link href="/opportunities" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All opportunities
        </Link>

        <h1 className="mt-6 text-3xl font-semibold tracking-tight">Offer an opportunity</h1>
        <p className="mt-2 text-sm text-ink-2">
          Say what it is and what unlocks it. Applicants come with their verified proof and
          teammate ratings, not a CV.
        </p>

        <OpportunityForm
          submitLabel="Post opportunity"
          submittingLabel="Posting…"
          cancelHref="/opportunities"
          onSubmit={async (values) => {
            const opportunity = await createOpportunity(values);
            router.push(`/opportunities/${opportunity.id}`);
          }}
        />
      </main>
    </WorkspaceShell>
  );
}
