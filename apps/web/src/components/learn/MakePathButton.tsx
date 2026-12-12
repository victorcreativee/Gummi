"use client";

import Link from "next/link";
import { PlusIcon } from "../ui/Icons";
import { canTeach, useStoredUser } from "../../lib/session";

/** Only Experts make paths, so only they see the button. */
export default function MakePathButton() {
  const user = useStoredUser();
  if (!user || !canTeach(user.role)) return null;
  return (
    <Link href="/learn/paths/new" className="btn btn-secondary">
      <PlusIcon size={14} /> Make a path
    </Link>
  );
}
