"use client";

import Link from "next/link";
import { PlusIcon } from "../ui/Icons";
import { canBuild, useStoredUser } from "../../lib/session";

/** Members and Experts launch ventures from their completed projects. */
export default function LaunchVentureButton() {
  const user = useStoredUser();
  if (!user || !canBuild(user.role)) return null;
  return (
    <Link href="/ventures/new" className="btn btn-secondary">
      <PlusIcon size={14} /> Launch a venture
    </Link>
  );
}
