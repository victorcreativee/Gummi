import Link from "next/link";
import type { ReactNode } from "react";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import OpportunityPanel from "../../../components/opportunity/OpportunityPanel";
import Badge from "../../../components/ui/Badge";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { getOpportunity } from "../../../lib/api";
import {
  categoryLabel,
  formatDate,
  formatDay,
  opportunityTypeLabel,
  requirementsLabel,
} from "../../../lib/format";
import { ROLE_LABELS, normalizeRole } from "../../../lib/roles";

type OpportunityPageProps = {
  params: Promise<{ opportunityId: string }>;
};

function Property({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="grid grid-cols-[120px_1fr] items-start gap-3 py-1.5 text-sm sm:grid-cols-[160px_1fr] lg:grid-cols-[96px_1fr]">
      <dt className="pt-0.5 text-ink-3">{label}</dt>
      <dd className="min-w-0 text-ink">{children}</dd>
    </div>
  );
}

export default async function OpportunityPage({ params }: OpportunityPageProps) {
  const { opportunityId } = await params;
  const opportunity = await getOpportunity(opportunityId).catch(() => null);

  const crumb = (
    <span>
      <Link href="/opportunities" className="text-ink-3 hover:text-ink">
        Opportunities
      </Link>
      {opportunity && (
        <>
          <span className="text-ink-3"> / </span>
          {opportunity.title}
        </>
      )}
    </span>
  );

  if (!opportunity) {
    return (
      <WorkspaceShell active="opportunities" title={crumb}>
        <section className="mx-auto max-w-md px-4 py-24 text-center">
          <p className="font-serif text-4xl italic">Hmm.</p>
          <h1 className="mt-4 text-xl font-semibold">We couldn&apos;t find that opportunity</h1>
          <p className="mt-2 text-sm text-ink-2">The link may be incomplete.</p>
          <Link href="/opportunities" className="btn btn-primary mt-6">
            All opportunities
          </Link>
        </section>
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="opportunities" title={crumb}>
      <article className="page-detail">
        <Link href="/opportunities" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All opportunities
        </Link>

        <div className="detail-grid mt-10">
          <header className="min-w-0">
            <p className="eyebrow">
              {opportunityTypeLabel(opportunity.type)} / {categoryLabel(opportunity.careerCategory)}
            </p>
            <h1 className="mt-2 text-4xl leading-tight font-semibold tracking-tight md:text-[44px]">
              {opportunity.title}
            </h1>
          </header>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <dl className="border-y border-line py-3">
                <Property label="Offered by">
                  {opportunity.posterName}
                  <span className="text-ink-3"> · {ROLE_LABELS[normalizeRole(opportunity.posterRole)]}</span>
                </Property>
                <Property label="Status">
                  {opportunity.open ? (
                    <Badge tone="ok" dot>
                      Open
                    </Badge>
                  ) : (
                    <Badge>Closed</Badge>
                  )}
                </Property>
                {opportunity.location && <Property label="Location">{opportunity.location}</Property>}
                {opportunity.compensation && <Property label="Pay or amount">{opportunity.compensation}</Property>}
                <Property label="Unlocks with">{requirementsLabel(opportunity)}</Property>
                {opportunity.closesOn && <Property label="Closes">{formatDay(opportunity.closesOn)}</Property>}
                <Property label="Posted">{formatDate(opportunity.createdAt)}</Property>
              </dl>
            </div>
          </aside>

          <div className="min-w-0">
            <p className="mt-10 text-[17px] leading-8 whitespace-pre-line text-ink">{opportunity.description}</p>

            <section className="mt-16 border-t border-line pt-10">
              <OpportunityPanel opportunity={opportunity} />
            </section>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}
