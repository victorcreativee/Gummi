"use client";

import { useEffect, useState } from "react";
import { getProfessionalCareers } from "./api";
import { useStoredUser } from "./session";

// One request per page view, shared by every component that asks.
const cache = new Map<string, Promise<string[] | null>>();

/** After an evaluation passes, so the next page sees it. */
export function forgetProfessionalCareers(userId: string) {
  cache.delete(userId);
}

/**
 * What the viewer can do. Joining Gummi is free; Members become Professionals through the
 * evaluator, one career at a time. The services enforce this; here it only decides what to show.
 */
export function useAccess() {
  const user = useStoredUser();
  const userId = user?.role === "MEMBER" ? user.id : undefined;
  const [careers, setCareers] = useState<string[] | null>(null);

  useEffect(() => {
    if (!userId) return;
    if (!cache.has(userId)) {
      cache.set(userId, getProfessionalCareers(userId).catch(() => null));
    }
    let live = true;
    cache.get(userId)!.then((value) => {
      if (live) setCareers(value);
    });
    return () => {
      live = false;
    };
  }, [userId]);

  const member = Boolean(userId);
  const expert = user?.role === "EXPERT";
  const mine = careers ?? [];
  return {
    ready: !member || careers !== null,
    member,
    careers: mine,
    /** Can join teams and start projects. */
    professional: !member || mine.length > 0,
    /** Can apply for work, and teach, in this career. */
    professionalIn: (career: string) => !member || mine.includes(career),
    canTeach: expert || mine.length > 0,
  };
}
