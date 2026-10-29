"use client";

import Link from "next/link";
import { PlusIcon } from "../ui/Icons";
import { canSetChallenges, useStoredUser } from "../../lib/session";

/** Only Experts and Organizations set challenges. */
export default function SetChallengeButton() {
  const user = useStoredUser();
  if (!user || !canSetChallenges(user.role)) return null;

  return (
    <Link href="/challenges/new" className="btn btn-primary btn-sm shrink-0">
      <PlusIcon size={14} />
      Set a challenge
    </Link>
  );
}
