"use client";

import Badge from "../ui/Badge";
import type { Opportunity } from "../../lib/api";
import { canBuild, useStoredUser } from "../../lib/session";
import { meetsRequirements, useTrust } from "../../lib/trust";

/** For Members and Experts: whether their trust unlocks this opportunity yet. */
export default function UnlockBadge({ opportunity }: { opportunity: Opportunity }) {
  const user = useStoredUser();
  const builder = user && canBuild(user.role) && user.id !== opportunity.posterId;
  const trust = useTrust(builder ? user.id : undefined);
  if (!builder || !trust) return null;

  return meetsRequirements(trust, opportunity) ? (
    <Badge tone="ok" dot>
      You qualify
    </Badge>
  ) : (
    <Badge>Locked</Badge>
  );
}
