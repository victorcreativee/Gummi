"use client";

import Link from "next/link";
import { canBuild, useStoredUser } from "../../lib/session";

type JumpActionProps = {
  label: string;
  /** The id of the form further down the page. */
  target: string;
  loginLabel: string;
  /** People this action isn't for, such as the lead or anyone already in. */
  excludeIds: string[];
};

/** Keeps the main action in view beside the details; the form itself sits lower down. */
export default function JumpAction({ label, target, loginLabel, excludeIds }: JumpActionProps) {
  const user = useStoredUser();
  if (!user) {
    return (
      <Link href="/login" className="btn btn-secondary mt-4 w-full">
        {loginLabel}
      </Link>
    );
  }
  if (!canBuild(user.role) || excludeIds.includes(user.id)) return null;
  return (
    <a href={`#${target}`} className="btn btn-primary mt-4 w-full">
      {label}
    </a>
  );
}
