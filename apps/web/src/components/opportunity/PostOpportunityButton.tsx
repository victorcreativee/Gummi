"use client";

import Link from "next/link";
import { PlusIcon } from "../ui/Icons";
import { canOffer, useStoredUser } from "../../lib/session";

export default function PostOpportunityButton() {
  const user = useStoredUser();
  if (!user || !canOffer(user.role)) return null;

  return (
    <Link href="/opportunities/new" className="btn btn-primary btn-sm shrink-0">
      <PlusIcon size={14} />
      Offer an opportunity
    </Link>
  );
}
