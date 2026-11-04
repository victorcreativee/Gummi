"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Badge from "../ui/Badge";
import { getOpportunities, type Opportunity } from "../../lib/api";
import { opportunityTypeLabel } from "../../lib/format";
import { canOffer, useStoredUser } from "../../lib/session";

/** What the signed-in poster has offered, open and closed, with how many have applied. */
export default function MyPostings() {
  const user = useStoredUser();
  const posterId = user && canOffer(user.role) ? user.id : undefined;
  const [mine, setMine] = useState<Opportunity[]>([]);

  useEffect(() => {
    if (!posterId) return;
    getOpportunities({ posterId })
      .then(setMine)
      .catch(() => setMine([]));
  }, [posterId]);

  if (mine.length === 0) return null;

  return (
    <section className="mt-8">
      <h2 className="text-sm font-semibold">Your postings</h2>
      <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
        {mine.map((opportunity) => (
          <li key={opportunity.id}>
            <Link
              href={`/opportunities/${opportunity.id}`}
              className="flex items-center gap-4 px-4 py-3 hover:bg-paper"
            >
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium">{opportunity.title}</p>
                <p className="mt-0.5 text-xs text-ink-3">
                  {opportunityTypeLabel(opportunity.type)} · {opportunity.applicationCount}{" "}
                  {opportunity.applicationCount === 1 ? "application" : "applications"}
                </p>
              </div>
              {opportunity.open ? <Badge tone="ok" dot>Open</Badge> : <Badge>Closed</Badge>}
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}
