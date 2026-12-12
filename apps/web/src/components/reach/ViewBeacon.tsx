"use client";

import { useEffect } from "react";
import { recordView } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

/** Counts a signed-in person's look at someone else's profile or proof. Renders nothing. */
export default function ViewBeacon({
  kind,
  objectId,
  ownerId,
}: {
  kind: "PROFILE" | "PROOF";
  objectId: string;
  ownerId?: string | null;
}) {
  const user = useStoredUser();
  const viewerId = user?.id;
  useEffect(() => {
    if (!viewerId || viewerId === ownerId) return;
    recordView(kind, objectId);
  }, [viewerId, kind, objectId, ownerId]);
  return null;
}
