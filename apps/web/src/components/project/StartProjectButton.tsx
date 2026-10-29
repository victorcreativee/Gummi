"use client";

import Link from "next/link";
import { PlusIcon } from "../ui/Icons";
import { canStartProjects, useStoredUser } from "../../lib/session";

export default function StartProjectButton() {
  const user = useStoredUser();
  if (!user || !canStartProjects(user.role)) return null;

  return (
    <Link href="/projects/new" className="btn btn-primary btn-sm shrink-0">
      <PlusIcon size={14} />
      Start a project
    </Link>
  );
}
