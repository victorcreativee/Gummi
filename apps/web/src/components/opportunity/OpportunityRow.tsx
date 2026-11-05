import Link from "next/link";
import UnlockStrip from "./UnlockStrip";
import type { Opportunity } from "../../lib/api";
import { categoryLabel, formatDay, opportunityTypeLabel } from "../../lib/format";

export default function OpportunityRow({ opportunity }: { opportunity: Opportunity }) {
  const heading = [
    opportunityTypeLabel(opportunity.type),
    categoryLabel(opportunity.careerCategory),
    opportunity.closesOn && `Closes ${formatDay(opportunity.closesOn)}`,
  ].filter(Boolean);
  return (
    <li>
      <Link href={`/opportunities/${opportunity.id}`} className="flex h-full flex-col hover:bg-paper">
        <div className="flex flex-1 items-start justify-between gap-4 px-4 py-4">
          <div className="min-w-0">
            <p className="text-xs text-ink-3">{heading.join(" · ")}</p>
            <p className="mt-1.5 font-medium">{opportunity.title}</p>
            <p className="mt-0.5 text-sm text-ink-2">
              {opportunity.posterName}
              {opportunity.location && <span className="text-ink-3"> · {opportunity.location}</span>}
            </p>
          </div>
          {opportunity.compensation && (
            <p className="max-w-[40%] shrink-0 text-right text-sm font-semibold tabular-nums">
              {opportunity.compensation}
            </p>
          )}
        </div>
        <UnlockStrip opportunity={opportunity} />
      </Link>
    </li>
  );
}
