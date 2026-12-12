"use client";

import { useSyncExternalStore } from "react";
import { Role, normalizeRole } from "./roles";

export type SessionUser = {
  id: string;
  fullName: string;
  role: Role;
  /** Runs Gummi. The server decides; the browser only uses it to show the dashboard link. */
  admin: boolean;
};

// The signed-in user lives in localStorage; read it without a setState-in-effect.
function subscribe(onChange: () => void) {
  window.addEventListener("storage", onChange);
  return () => window.removeEventListener("storage", onChange);
}

/** The signed-in user, or null when signed out (and during server render). */
export function useStoredUser(): SessionUser | null {
  const raw = useSyncExternalStore(
    subscribe,
    () => localStorage.getItem("gummi_user"),
    () => null
  );
  if (!raw) return null;
  try {
    const user = JSON.parse(raw);
    return {
      id: String(user.id || user.userId || ""),
      fullName: user.fullName || "",
      role: normalizeRole(user.role),
      admin: user.admin === true,
    };
  } catch {
    return null;
  }
}

export function signOut() {
  localStorage.removeItem("gummi_token");
  localStorage.removeItem("gummi_user");
}

export const canSetChallenges = (role: Role) => role === "EXPERT" || role === "ORGANIZATION";
export const canStartProjects = (role: Role) => role !== "PARTNER";
export const canTeach = (role: Role) => role === "EXPERT";
export const canOffer = (role: Role) => role !== "MEMBER";
export const canBuild = (role: Role) => role === "MEMBER" || role === "EXPERT";
