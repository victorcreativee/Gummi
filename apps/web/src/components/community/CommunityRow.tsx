import Link from "next/link";
import type { Community } from "../../lib/api";
import { categoryLabel } from "../../lib/format";

export default function CommunityRow({ community }: { community: Community }) {
  const where = [community.career && categoryLabel(community.career), community.city].filter(Boolean);
  return (
    <li>
      <Link href={`/communities/${community.id}`} className="flex h-full flex-col px-4 py-4 hover:bg-paper">
        <p className="text-xs text-ink-3">
          {where.length ? where.join(" · ") : "Open to every career"}
          {!community.open && " · Ask to join"}
        </p>
        <p className="mt-1.5 font-medium">{community.name}</p>
        <p className="mt-1 line-clamp-2 text-sm text-ink-2">{community.description}</p>
        <div className="mt-auto flex flex-wrap justify-between gap-x-4 gap-y-1 pt-3 text-xs text-ink-3 tabular-nums">
          <span>
            {community.memberCount} {community.memberCount === 1 ? "member" : "members"} · {community.postCount}{" "}
            {community.postCount === 1 ? "post" : "posts"}
          </span>
          <span>Started by {community.ownerName}</span>
        </div>
      </Link>
    </li>
  );
}
