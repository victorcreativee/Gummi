"use client";

import Link from "next/link";
import { PlusIcon } from "../ui/Icons";
import { useAccess } from "../../lib/access";

/** Experts and Members with enough verified work teach; everyone else sees no button. */
export default function HostSessionButton() {
  const { canTeach } = useAccess();
  if (!canTeach) return null;

  return (
    <Link href="/learn/new" className="btn btn-primary btn-sm shrink-0">
      <PlusIcon size={14} />
      Host a session
    </Link>
  );
}
