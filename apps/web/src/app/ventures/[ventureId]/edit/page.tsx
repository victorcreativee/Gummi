"use client";

import Link from "next/link";
import { use, useEffect, useState } from "react";
import WorkspaceShell from "../../../../components/workspace/WorkspaceShell";
import VentureForm from "../../../../components/venture/VentureForm";
import { ArrowLeftIcon } from "../../../../components/ui/Icons";
import { getVenture, type VentureCard } from "../../../../lib/api";
import { useStoredUser } from "../../../../lib/session";

export default function EditVenturePage({
  params,
}: {
  params: Promise<{ ventureId: string }>;
}) {
  const { ventureId } = use(params);
  const user = useStoredUser();
  const [card, setCard] = useState<VentureCard | null>(null);
  const [missing, setMissing] = useState(false);

  useEffect(() => {
    getVenture(ventureId)
      .then(setCard)
      .catch(() => setMissing(true));
  }, [ventureId]);

  const v = card?.venture;
  return (
    <WorkspaceShell
      active="opportunities"
      title={
        <span>
          <Link
            href={`/ventures/${ventureId}`}
            className="text-ink-3 hover:text-ink"
          >
            {v?.name ?? "Venture"}
          </Link>
          <span className="text-ink-3"> / </span>Edit
        </span>
      }
    >
      <main className="page-form">
        <Link
          href={`/ventures/${ventureId}`}
          className="btn btn-ghost btn-sm -ml-2.5"
        >
          <ArrowLeftIcon size={14} /> Back to the venture
        </Link>
        {missing ? (
          <p className="mt-8 text-sm text-ink-2">
            We couldn&apos;t find that venture.
          </p>
        ) : !v ? (
          <p className="mt-8 text-sm text-ink-3">Loading…</p>
        ) : user?.id !== v.founderId ? (
          <p className="mt-8 text-sm text-ink-2">
            Only the founder can change this venture.
          </p>
        ) : (
          <>
            <h1 className="mt-6 text-3xl font-semibold tracking-tight">
              Edit venture
            </h1>
            <VentureForm
              ventureId={ventureId}
              initial={{
                name: v.name,
                tagline: v.tagline,
                story: v.story,
                careers: v.careers,
                stage: v.stage,
                website: v.website ?? undefined,
                lookingFor: v.lookingFor ?? undefined,
                seekingFunding: v.seekingFunding,
                fundingAmount: v.fundingAmount ?? undefined,
                fundingCurrency: v.fundingCurrency ?? undefined,
                fundingUse: v.fundingUse ?? undefined,
              }}
            />
          </>
        )}
      </main>
    </WorkspaceShell>
  );
}
