export type Role = "MEMBER" | "EXPERT" | "ORGANIZATION" | "PARTNER";

/** Roles someone can pick at signup. Expert is earned through verified work. */
export const SIGNUP_ROLES: { value: Role; label: string; description: string }[] = [
  {
    value: "MEMBER",
    label: "Member",
    description: "Learn by doing, build proof of work and earn opportunities.",
  },
  {
    value: "ORGANIZATION",
    label: "Organization",
    description: "Discover talent, launch challenges and recruit teams.",
  },
  {
    value: "PARTNER",
    label: "Partner",
    description: "Back promising builders and teams by their real work history.",
  },
];

export const ROLE_LABELS: Record<Role, string> = {
  MEMBER: "Member",
  EXPERT: "Expert",
  ORGANIZATION: "Organization",
  PARTNER: "Partner",
};

/** Accounts created before roles existed come back as BUILDER. */
export function normalizeRole(role?: string | null): Role {
  const value = (role || "").toUpperCase();
  return value in ROLE_LABELS ? (value as Role) : "MEMBER";
}
