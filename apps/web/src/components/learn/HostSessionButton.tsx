"use client";

import Link from "next/link";
import { PlusIcon } from "../ui/Icons";
import { canTeach, useStoredUser } from "../../lib/session";

/** Experts teach; everyone else sees no button. */
export default function HostSessionButton() {
  const user = useStoredUser();
  if (!user || !canTeach(user.role)) return null;

  return (
    <Link href="/learn/new" className="btn btn-primary btn-sm shrink-0">
      <PlusIcon size={14} />
      Host a session
    </Link>
  );
}
