"use client";

import Link from "next/link";
import { ArrowLeftIcon, PencilIcon } from "../ui/Icons";
import { useStoredUser } from "../../lib/session";

/** Back from a proof: to My Journey for its owner, to the owner's profile for everyone else. */
export function BackToOwner({ ownerId, ownerName }: { ownerId: string; ownerName?: string | null }) {
  const user = useStoredUser();
  const mine = user?.id === ownerId;
  return (
    <Link href={mine ? "/dashboard#ledger" : `/profile/${ownerId}`} className="btn btn-ghost btn-sm -ml-2.5">
      <ArrowLeftIcon size={14} />
      {mine ? "My Journey" : ownerName ? `${ownerName}'s profile` : "Their profile"}
    </Link>
  );
}

/** On your own public profile, the way to change it. */
export function EditOwnProfile({ userId }: { userId: string }) {
  const user = useStoredUser();
  if (user?.id !== userId) return null;
  return (
    <Link href="/dashboard?edit=profile" className="btn btn-secondary btn-sm mt-5 w-full">
      <PencilIcon size={14} />
      Edit profile
    </Link>
  );
}
