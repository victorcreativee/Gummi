"use client";

import Link from "next/link";
import { useStoredUser } from "../../lib/session";

/** The way into someone's own mentoring, from either side. Hidden when logged out. */
export default function MentoringLink() {
  const user = useStoredUser();
  if (!user) return null;
  return (
    <Link href="/learn/mentoring" className="btn btn-secondary">
      Your mentoring
    </Link>
  );
}
