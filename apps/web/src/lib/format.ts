/** "PENDING_REVIEW" -> "Pending review" */
export function humanize(value?: string | null) {
  if (!value) return "";
  const text = value.replaceAll("_", " ").toLowerCase();
  return text.charAt(0).toUpperCase() + text.slice(1);
}

export function formatDate(iso?: string | null) {
  if (!iso) return "";
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleDateString("en-US", {
    month: "short",
    day: "numeric",
    year: "numeric",
  });
}

export function greeting(date = new Date()) {
  const hour = date.getHours();
  if (hour < 12) return "Good morning";
  if (hour < 18) return "Good afternoon";
  return "Good evening";
}

export function firstName(fullName?: string | null) {
  return fullName?.trim().split(/\s+/)[0] || "";
}

export type BadgeTone = "neutral" | "brand" | "ok" | "warn" | "danger";

export function statusTone(value?: string | null): BadgeTone {
  const v = (value || "").toUpperCase();
  if (/(APPROVED|VERIFIED|ACCEPTED|PUBLISHED)/.test(v)) return "ok";
  if (/(REJECTED|DECLINED|FAILED)/.test(v)) return "danger";
  if (/(PENDING|REVIEW|CHANGES)/.test(v)) return "warn";
  if (/(SUBMITTED|ACTIVE)/.test(v)) return "brand";
  return "neutral";
}

export const CAREER_CATEGORIES: { value: string; label: string }[] = [
  { value: "SOFTWARE_ENGINEERING", label: "Software Engineering" },
  { value: "WEB_MOBILE_DEVELOPMENT", label: "Web & Mobile Development" },
  { value: "CREATIVE_DESIGN", label: "Creative & Visual Design" },
  { value: "GRAPHIC_DESIGN", label: "Graphic Design" },
  { value: "FILM_MAKING", label: "Film Making" },
  { value: "ANIMATION", label: "Animation" },
  { value: "MOTION_DESIGN", label: "Motion Design" },
  { value: "TECH_SCIENCE", label: "Science & Technology Innovation" },
];

export function categoryLabel(value?: string | null) {
  return CAREER_CATEGORIES.find((c) => c.value === value)?.label || humanize(value);
}

export const CHALLENGE_LEVELS: { value: string; label: string; detail: string }[] = [
  { value: "BEGINNER", label: "Beginner", detail: "Doable with the basics." },
  { value: "INTERMEDIATE", label: "Intermediate", detail: "Needs some real experience." },
  { value: "ADVANCED", label: "Advanced", detail: "A stretch for professionals." },
];

/** "2026-11-30" -> "Nov 30, 2026", without the timezone shifting the day. */
export function formatDay(day?: string | null) {
  return day ? formatDate(`${day}T12:00:00`) : "";
}

/** Whole days from today to "2026-11-30": 0 is today. */
export function daysUntil(day: string) {
  const today = new Date();
  const start = Date.UTC(today.getFullYear(), today.getMonth(), today.getDate());
  return Math.round((Date.parse(`${day}T00:00:00Z`) - start) / 86400000);
}

/** A challenge's deadline in the words someone would use, close up. */
export function deadlineText({ open, deadline }: { open: boolean; deadline?: string | null }) {
  if (!open) return deadline ? `Closed ${formatDay(deadline)}` : "Closed";
  if (!deadline) return "No deadline";
  const days = daysUntil(deadline);
  if (days <= 0) return "Closes today";
  if (days === 1) return "Closes tomorrow";
  return days <= 7 ? `${days} days left` : `Closes ${formatDay(deadline)}`;
}

export const SERVICE_REQUEST_LABELS: Record<string, string> = {
  REQUESTED: "Waiting for a reply",
  ACCEPTED: "In progress",
  DELIVERED: "Delivered",
  COMPLETED: "Complete",
  DECLINED: "Declined",
  CANCELLED: "Cancelled",
};

export function serviceRequestTone(status: string) {
  return status === "COMPLETED" ? "ok" : status === "DELIVERED" ? "warn" : status === "ACCEPTED" ? "brand" : "neutral";
}

export function formatDays(days: number) {
  return `${days} ${days === 1 ? "day" : "days"}`;
}

export const PROJECT_STATUS_LABELS: Record<string, string> = {
  LOOKING_FOR_MEMBERS: "Recruiting",
  IN_PROGRESS: "In progress",
  COMPLETED: "Completed",
};

/** "UI Designer, Backend Developer" -> ["UI Designer", "Backend Developer"] */
export function splitList(value?: string | null) {
  return (value || "")
    .split(",")
    .map((item) => item.trim())
    .filter(Boolean);
}

export const SESSION_FORMATS: { value: string; label: string; detail: string }[] = [
  { value: "WORKSHOP", label: "Workshop", detail: "Teach one practical skill, hands-on." },
  { value: "MINI_BOOTCAMP", label: "Mini bootcamp", detail: "A short, intensive run at one topic." },
  { value: "LIVE_CRITIQUE", label: "Live critique", detail: "Review learners' work together, live." },
  { value: "PROJECT_ROOM", label: "Project room", detail: "Build something together while you guide." },
  { value: "MENTORSHIP", label: "Mentorship", detail: "Small-group guidance and questions." },
];

export function sessionFormatLabel(value?: string | null) {
  return SESSION_FORMATS.find((f) => f.value === value)?.label || humanize(value);
}

export type Currency = "USD" | "RWF";

export const CURRENCIES: { value: Currency; label: string }[] = [
  { value: "RWF", label: "Rwandan francs (RWF)" },
  { value: "USD", label: "US dollars (USD)" },
];

/** A price in whole units: "$5", "15,000 RWF", or "Free". */
export function formatPrice(amount: number, currency: string = "USD") {
  if (amount === 0) return "Free";
  return currency === "RWF" ? `${amount.toLocaleString("en-US")} RWF` : `$${amount.toLocaleString("en-US")}`;
}

/** An amount in the currency's smallest unit: cents for dollars, francs for francs. */
export function formatCents(minor: number, currency: string = "USD") {
  return currency === "RWF" ? `${Math.round(minor).toLocaleString("en-US")} RWF` : `$${(minor / 100).toFixed(2)}`;
}

export function minorUnits(currency: string) {
  return currency === "RWF" ? 1 : 100;
}

/** 90 -> "1 h 30 min" */
export function formatDuration(minutes: number) {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return [h ? `${h} h` : "", m ? `${m} min` : ""].filter(Boolean).join(" ");
}

export const OPPORTUNITY_TYPES: { value: string; label: string; detail: string }[] = [
  { value: "JOB", label: "Job", detail: "A salaried role." },
  { value: "FREELANCE", label: "Freelance", detail: "Paid work with a clear scope." },
  { value: "INTERNSHIP", label: "Internship", detail: "Learn on the job, for a set time." },
  { value: "STARTUP_SEAT", label: "Startup seat", detail: "A founding or early-team place." },
  { value: "FUNDING", label: "Funding", detail: "A grant or investment for a team." },
  { value: "PROGRAMME", label: "Programme", detail: "An accelerator, fellowship or cohort place." },
];

export function opportunityTypeLabel(value?: string | null) {
  return OPPORTUNITY_TYPES.find((t) => t.value === value)?.label || humanize(value);
}

/** "1 verified proof · 4.0+ collaboration" or "Open to everyone" */
export function requirementsLabel(o: { minVerifiedProofs: number; minCollaborationScore?: number | null }) {
  const parts = [
    o.minVerifiedProofs > 0
      ? `${o.minVerifiedProofs} verified ${o.minVerifiedProofs === 1 ? "proof" : "proofs"}`
      : "",
    o.minCollaborationScore ? `${o.minCollaborationScore.toFixed(1)}+ collaboration` : "",
  ].filter(Boolean);
  return parts.length ? parts.join(" · ") : "Open to everyone";
}

export const APPLICATION_STATUS_LABELS: Record<string, string> = {
  APPLIED: "Applied",
  SHORTLISTED: "Shortlisted",
  OFFERED: "Offer made",
  ACCEPTED: "Accepted",
  DECLINED: "Not this time",
  WITHDRAWN: "Withdrawn",
};

/** The proof types someone can choose; challenge submissions come from a challenge's page. */
export const PROOF_TYPES: { value: string; label: string }[] = [
  { value: "PROJECT", label: "Project" },
  { value: "CASE_STUDY", label: "Case study" },
  { value: "PORTFOLIO_LINK", label: "Portfolio link" },
  { value: "COLLABORATION_WORK", label: "Collaboration work" },
];

/** One plain status for a proof, instead of separate submission and review badges. */
export function proofStatus(proof: { reviewStatus?: string | null; reviewCount?: number | null }): {
  label: string;
  tone: BadgeTone;
} {
  const reviews = proof.reviewCount || 0;
  if (proof.reviewStatus === "VERIFIED") return { label: "Verified", tone: "ok" };
  if (reviews > 0) return { label: `In review · ${reviews} ${reviews === 1 ? "review" : "reviews"}`, tone: "warn" };
  return { label: "Waiting for review", tone: "neutral" };
}

/** Only web links are shown as links; anything else (older data) is left out. */
export function safeLink(link?: string | null) {
  return link && /^https?:\/\//i.test(link.trim()) ? link.trim() : undefined;
}

/** "just now", "5m", "3h", "2d", then a date. */
export function timeAgo(iso: string, now = Date.now()) {
  const minutes = Math.floor((now - new Date(iso).getTime()) / 60000);
  if (minutes < 1) return "just now";
  if (minutes < 60) return `${minutes}m`;
  if (minutes < 60 * 24) return `${Math.floor(minutes / 60)}h`;
  if (minutes < 60 * 24 * 7) return `${Math.floor(minutes / (60 * 24))}d`;
  return new Date(iso).toLocaleDateString(undefined, { day: "numeric", month: "short" });
}

/** How far a skill is backed by evidence, weakest first. */
export const SKILL_LEVELS = {
  CLAIMED: { label: "Claimed", tone: "neutral", detail: "Listed, but no proof shows it yet" },
  SHOWN: { label: "Shown in work", tone: "neutral", detail: "In shared work nobody has reviewed yet" },
  REVIEWED: { label: "Reviewed", tone: "brand", detail: "In work that people have reviewed" },
  VERIFIED: { label: "Verified", tone: "ok", detail: "In a verified proof" },
  PROVEN: { label: "Proven", tone: "ok", detail: "In two or more verified proofs" },
} as const;

/** A venture always grows from a finished project, so it starts at prototype, never at idea. */
export const VENTURE_STAGES: { value: "PROTOTYPE" | "LAUNCHED" | "GROWING"; label: string; detail: string }[] = [
  { value: "PROTOTYPE", label: "Prototype", detail: "It works, and a few people have used it." },
  { value: "LAUNCHED", label: "Launched", detail: "It's out, and people use it without you there." },
  { value: "GROWING", label: "Growing", detail: "More people every month, and some revenue or funding." },
];

/** Mentors are Experts, or members who are Professionals in the field they mentor in. */
export function mentorTitle(role?: string | null) {
  return role === "EXPERT" ? "Expert" : "Professional";
}

/** "Mentored 3 · 2 said it helped", or nothing for someone new to it. */
export function mentorRecord(mentored: number, helped: number) {
  if (mentored === 0) return "New mentor";
  return `Mentored ${mentored}${helped > 0 ? ` · ${helped} said it helped` : ""}`;
}
