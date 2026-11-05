import Link from "next/link";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import type { ExploreProof } from "../../lib/api";
import { categoryLabel, proofStatus } from "../../lib/format";

/** Each field gets its own craft pattern and colour, so work is recognisable before anyone reads. */
const COVERS: Record<string, string> = {
  SOFTWARE_ENGINEERING: "craft-weave",
  WEB_MOBILE_DEVELOPMENT: "craft-rows",
  CREATIVE_DESIGN: "craft-diamond",
  GRAPHIC_DESIGN: "craft-diamond",
  FILM_MAKING: "craft-zigzag",
  ANIMATION: "craft-zigzag",
  MOTION_DESIGN: "craft-zigzag",
  TECH_SCIENCE: "craft-weave",
};

/** Drawn once per page; the covers below refer to them by name. */
export function CraftPatterns() {
  return (
    <svg width="0" height="0" className="absolute" aria-hidden="true">
      <defs>
        <pattern id="craft-zigzag" width="40" height="20" patternUnits="userSpaceOnUse">
          <path d="M0 20 L10 0 L20 20 L30 0 L40 20" fill="none" stroke="var(--warn)" strokeWidth="1.5" />
        </pattern>
        <pattern id="craft-diamond" width="36" height="36" patternUnits="userSpaceOnUse">
          <path d="M18 2 L34 18 L18 34 L2 18 Z" fill="none" stroke="var(--clay)" strokeWidth="1.2" />
          <path d="M18 10 L26 18 L18 26 L10 18 Z" fill="none" stroke="var(--clay)" strokeWidth="1.2" />
        </pattern>
        <pattern id="craft-weave" width="16" height="16" patternUnits="userSpaceOnUse">
          <path d="M0 4h8M8 12h8" stroke="var(--brand)" strokeWidth="2" />
          <path d="M12 0v8M4 8v8" stroke="var(--brand)" strokeWidth="2" />
        </pattern>
        <pattern id="craft-rows" width="24" height="12" patternUnits="userSpaceOnUse">
          <path d="M0 3h14M18 3h6M0 9h4M8 9h16" stroke="var(--ok)" strokeWidth="1.5" />
        </pattern>
      </defs>
    </svg>
  );
}

export default function WorkCard({
  proof,
  ownerName,
  hideOwner = false,
}: {
  proof: ExploreProof;
  ownerName: string;
  /** On someone's own profile, their name on every card is just noise. */
  hideOwner?: boolean;
}) {
  const cover = COVERS[proof.careerCategory] || COVERS.CREATIVE_DESIGN;
  const status = proofStatus(proof);

  return (
    <li className="group overflow-hidden rounded-lg border border-line bg-canvas transition-colors hover:border-line-2">
      <Link href={`/proofs/${proof.id}`} className="flex h-full flex-col">
        <div className="relative h-24 bg-paper">
          <svg aria-hidden="true" className="absolute inset-0 h-full w-full opacity-40">
            <rect width="100%" height="100%" fill={`url(#${cover})`} />
          </svg>
          <span className="absolute top-2.5 left-3 rounded bg-canvas/90 px-1.5 py-0.5 text-xs text-ink-2">
            {categoryLabel(proof.careerCategory)}
          </span>
        </div>
        <div className="flex flex-1 flex-col p-4">
          <p className="font-medium group-hover:underline">{proof.title}</p>
          <p className="mt-1 line-clamp-2 flex-1 text-sm leading-6 text-ink-2">{proof.description}</p>
          <div className="mt-3 flex items-center justify-between gap-2">
            {hideOwner ? (
              <span />
            ) : (
              <span className="flex min-w-0 items-center gap-2 text-xs text-ink-2">
                <Avatar name={ownerName} size={20} />
                <span className="truncate">{ownerName}</span>
              </span>
            )}
            <Badge tone={status.tone}>
              {proof.reviewStatus === "VERIFIED" && proof.verificationScore
                ? `Verified · ${proof.verificationScore}`
                : status.label}
            </Badge>
          </div>
        </div>
      </Link>
    </li>
  );
}
