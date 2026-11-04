"use client";

import Link from "next/link";
import { use, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../../components/workspace/WorkspaceShell";
import OpportunityForm from "../../../../components/opportunity/OpportunityForm";
import { ArrowLeftIcon } from "../../../../components/ui/Icons";
import { getOpportunity, updateOpportunity, type Opportunity } from "../../../../lib/api";
import { useStoredUser } from "../../../../lib/session";

type Loaded = { opportunity: Opportunity } | { error: string };

export default function EditOpportunityPage({ params }: { params: Promise<{ opportunityId: string }> }) {
  const { opportunityId } = use(params);
  const router = useRouter();
  const user = useStoredUser();
  const [loaded, setLoaded] = useState<Loaded | null>(null);

  useEffect(() => {
    getOpportunity(opportunityId)
      .then((opportunity) => setLoaded({ opportunity }))
      .catch((error) =>
        setLoaded({ error: error instanceof Error ? error.message : "Could not load the opportunity" })
      );
  }, [opportunityId]);

  const crumb = (
    <span>
      <Link href="/opportunities" className="text-ink-3 hover:text-ink">
        Opportunities
      </Link>
      <span className="text-ink-3"> / </span>Edit
    </span>
  );

  const opportunity = loaded && "opportunity" in loaded ? loaded.opportunity : null;
  const problem = !user
    ? "Log in as the poster to edit this opportunity."
    : loaded && "error" in loaded
      ? loaded.error
      : opportunity && opportunity.posterId !== user.id
        ? "Only the person who posted this can edit it."
        : opportunity && !opportunity.open
          ? "This opportunity has closed, so it can't be edited."
          : null;

  if (problem) {
    return (
      <WorkspaceShell active="opportunities" title={crumb}>
        <main className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">{problem}</h1>
          <Link href={`/opportunities/${opportunityId}`} className="btn btn-primary mt-6">
            Back to the opportunity
          </Link>
        </main>
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="opportunities" title={crumb}>
      <main className="page-form">
        <Link href={`/opportunities/${opportunityId}`} className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> Back to the opportunity
        </Link>

        <h1 className="mt-6 text-3xl font-semibold tracking-tight">Edit opportunity</h1>
        <p className="mt-2 text-sm text-ink-2">You can edit until it closes.</p>

        {opportunity ? (
          <OpportunityForm
            initial={{
              type: opportunity.type,
              title: opportunity.title,
              description: opportunity.description,
              careerCategory: opportunity.careerCategory,
              location: opportunity.location || undefined,
              compensation: opportunity.compensation || undefined,
              minVerifiedProofs: opportunity.minVerifiedProofs,
              minCollaborationScore: opportunity.minCollaborationScore ?? undefined,
              closesOn: opportunity.closesOn || undefined,
            }}
            rulesLocked={opportunity.applicationCount > 0}
            submitLabel="Save changes"
            submittingLabel="Saving…"
            cancelHref={`/opportunities/${opportunityId}`}
            onSubmit={async (values) => {
              await updateOpportunity(opportunityId, values);
              router.push(`/opportunities/${opportunityId}`);
              router.refresh();
            }}
          />
        ) : (
          <p className="mt-8 text-sm text-ink-3">Loading…</p>
        )}
      </main>
    </WorkspaceShell>
  );
}
