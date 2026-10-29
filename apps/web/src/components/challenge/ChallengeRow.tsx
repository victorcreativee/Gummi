import Link from "next/link";
import ChallengeMeta from "./ChallengeMeta";
import Badge from "../ui/Badge";
import type { Challenge } from "../../lib/api";

export default function ChallengeRow({ challenge }: { challenge: Challenge }) {
  return (
    <li>
      <Link href={`/challenges/${challenge.id}`} className="block px-4 py-4 hover:bg-paper">
        <div className="flex items-start justify-between gap-4">
          <div className="min-w-0">
            <p className="font-medium">{challenge.title}</p>
            <p className="mt-1 line-clamp-2 text-sm text-ink-2">{challenge.brief}</p>
          </div>
          {!challenge.open && <Badge>Closed</Badge>}
        </div>
        <p className="mt-2 text-xs text-ink-3">
          <ChallengeMeta challenge={challenge} />
          <span> · Set by {challenge.creatorName}</span>
        </p>
      </Link>
    </li>
  );
}
