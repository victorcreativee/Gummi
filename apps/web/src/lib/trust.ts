"use client";

import { useEffect, useState } from "react";
import { getTrust, type Trust } from "./api";

// One request per page view, shared by every component that asks.
const cache = new Map<string, Promise<Trust | null>>();

/** The signed-in person's trust, or null while loading or signed out. */
export function useTrust(userId?: string) {
  const [trust, setTrust] = useState<Trust | null>(null);

  useEffect(() => {
    if (!userId) return;
    if (!cache.has(userId)) {
      cache.set(userId, getTrust(userId).catch(() => null));
    }
    let live = true;
    cache.get(userId)!.then((value) => {
      if (live) setTrust(value);
    });
    return () => {
      live = false;
    };
  }, [userId]);

  return userId ? trust : null;
}

export function meetsRequirements(
  trust: Trust,
  o: { minVerifiedProofs: number; minCollaborationScore?: number | null }
) {
  if (trust.verifiedProofs < o.minVerifiedProofs) return false;
  if (o.minCollaborationScore == null) return true;
  return trust.collaborationScore != null && trust.collaborationScore >= o.minCollaborationScore;
}
