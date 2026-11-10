"use client";

import Link from "next/link";
import { PlusIcon } from "../ui/Icons";
import { useAccess } from "../../lib/access";
import { useStoredUser } from "../../lib/session";

/** Shown to people who can offer: Professionals and Experts. */
export default function OfferServiceButton() {
  const user = useStoredUser();
  const { member, careers } = useAccess();
  if (!user || (user.role !== "EXPERT" && !(member && careers.length > 0))) return null;
  return (
    <Link href="/services/new" className="btn btn-primary btn-sm shrink-0">
      <PlusIcon size={14} />
      Offer a service
    </Link>
  );
}
