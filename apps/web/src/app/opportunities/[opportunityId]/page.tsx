import Link from "next/link";
import SaveButton from "../../../components/ui/SaveButton";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import {
  DetailCrumb,
  DetailMissing,
  DetailTitle,
  PersonLink,
  Property,
} from "../../../components/ui/Detail";
import UnlockPanel from "../../../components/opportunity/UnlockPanel";
import OpportunityPanel from "../../../components/opportunity/OpportunityPanel";
import Badge from "../../../components/ui/Badge";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { getOpportunity } from "../../../lib/api";
import {
  categoryLabel,
  formatDate,
  formatDay,
  opportunityTypeLabel,
} from "../../../lib/format";
import { ROLE_LABELS, normalizeRole } from "../../../lib/roles";

type OpportunityPageProps = {
  params: Promise<{ opportunityId: string }>;
};

export default async function OpportunityPage({
  params,
}: OpportunityPageProps) {
  const { opportunityId } = await params;
  const opportunity = await getOpportunity(opportunityId).catch(() => null);

  const crumb = (
    <DetailCrumb
      href="/opportunities"
      section="Opportunities"
      title={opportunity?.title}
    />
  );

  if (!opportunity) {
    return (
      <WorkspaceShell active="opportunities" title={crumb}>
        <DetailMissing
          thing="opportunity"
          href="/opportunities"
          back="All opportunities"
        />
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="opportunities" title={crumb}>
      <article className="page-detail">
        <div className="flex items-center justify-between gap-3">
          <Link href="/opportunities" className="btn btn-ghost btn-sm -ml-2.5">
            <ArrowLeftIcon size={14} /> All opportunities
          </Link>
          <SaveButton
            kind="OPPORTUNITY"
            targetId={opportunity.id}
            title={opportunity.title}
          />
        </div>

        <div className="detail-grid mt-10">
          <DetailTitle
            eyebrow={`${opportunityTypeLabel(opportunity.type)} / ${categoryLabel(opportunity.careerCategory)}`}
          >
            {opportunity.title}
          </DetailTitle>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <UnlockPanel opportunity={opportunity} />
              <dl className="mt-4 border-y border-line py-3">
                <Property label="Offered by">
                  <PersonLink
                    id={opportunity.posterId}
                    name={opportunity.posterName}
                    detail={ROLE_LABELS[normalizeRole(opportunity.posterRole)]}
                  />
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
                {opportunity.location && (
                  <Property label="Location">{opportunity.location}</Property>
                )}
                {opportunity.compensation && (
                  <Property label="Pay or amount">
                    <span className="font-semibold">
                      {opportunity.compensation}
                    </span>
                  </Property>
                )}
                {opportunity.closesOn && (
                  <Property label="Closes">
                    {formatDay(opportunity.closesOn)}
                  </Property>
                )}
                <Property label="Posted">
                  {formatDate(opportunity.createdAt)}
                </Property>
              </dl>
            </div>
          </aside>

          <div className="min-w-0">
            <p className="mt-8 text-[17px] leading-8 whitespace-pre-line text-ink">
              {opportunity.description}
            </p>

            <section
              id="apply"
              className="mt-16 scroll-mt-20 border-t border-line pt-10"
            >
              <OpportunityPanel opportunity={opportunity} />
            </section>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}
