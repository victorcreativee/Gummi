"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { PlusIcon } from "../ui/Icons";
import CommunityRow from "./CommunityRow";
import { communities, type Community } from "../../lib/api";
import { useAccess } from "../../lib/access";
import { useStoredUser } from "../../lib/session";

/** Professionals, Experts and Organizations can start one. */
export function StartCommunityButton() {
  const user = useStoredUser();
  const { member, careers } = useAccess();
  const allowed = user && !user.admin && (user.role === "EXPERT" || user.role === "ORGANIZATION" || (member && careers.length > 0));
  if (!allowed) return null;
  return (
    <Link href="/communities/new" className="btn btn-primary btn-sm shrink-0">
      <PlusIcon size={14} />
      Start a community
    </Link>
  );
}

export function MyCommunities() {
  const user = useStoredUser();
  const [mine, setMine] = useState<Community[]>([]);
  useEffect(() => {
    if (user?.id) communities.mine().then(setMine).catch(() => setMine([]));
  }, [user?.id]);
  if (mine.length === 0) return null;
  return (
    <section className="mt-8">
      <h2 className="text-sm font-semibold">Your communities</h2>
      <ul className="card-list mt-3">
        {mine.map((community) => (
          <CommunityRow key={community.id} community={community} />
        ))}
      </ul>
    </section>
  );
}
