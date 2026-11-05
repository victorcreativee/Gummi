import type { Role } from "./roles";
import type { Suggestion } from "./suggest";

export type Choice = { value: string; label: string; detail: string };

/** Fields, in the words people use for their own work. */
export const FIELDS: Choice[] = [
  { value: "TECH_BUILDER", label: "I build software", detail: "Websites, apps, data, the systems behind them" },
  { value: "CREATIVE_DESIGNER", label: "I design", detail: "Products, brands, interfaces, print" },
  { value: "VISUAL_MEDIA_CREATOR", label: "I make visual media", detail: "Photo, video, motion, illustration" },
  { value: "CONTENT_DIGITAL_MARKETER", label: "I write and market", detail: "Copy, social, campaigns, growth" },
];

/** A starting list, so nobody faces an empty box. They can always add their own. */
export const SKILLS_BY_FIELD: Record<string, string[]> = {
  TECH_BUILDER: ["JavaScript", "TypeScript", "React", "Python", "Java", "Node.js", "SQL", "Flutter", "APIs", "Git"],
  CREATIVE_DESIGNER: ["Figma", "UI Design", "UX Research", "Branding", "Typography", "Illustrator", "Photoshop", "Prototyping", "Design Systems"],
  VISUAL_MEDIA_CREATOR: ["Photography", "Video Editing", "Premiere Pro", "After Effects", "Motion Graphics", "Lightroom", "Illustration", "Storytelling"],
  CONTENT_DIGITAL_MARKETER: ["Copywriting", "Social Media", "SEO", "Content Strategy", "Email Marketing", "Google Analytics", "Paid Ads", "Community"],
};

const ROLE_NOUN: Record<string, string> = {
  TECH_BUILDER: "Developer",
  CREATIVE_DESIGNER: "Designer",
  VISUAL_MEDIA_CREATOR: "Visual creator",
  CONTENT_DIGITAL_MARKETER: "Marketer",
};

function list(items: string[]) {
  return items.length < 2 ? items.join("") : `${items.slice(0, -1).join(", ")} and ${items[items.length - 1]}`;
}

/** Ready-made first lines, written from their own answers. They can change every word. */
export function headlineDrafts(field: string, skills: string[], location: string) {
  const noun = ROLE_NOUN[field] || "Maker";
  const place = location.trim().split(",")[0];
  const [first, second] = skills;
  const drafts = [
    first && second ? `${noun} working with ${list([first, second])}` : first ? `${noun} working with ${first}` : "",
    place ? `${noun} based in ${place}` : "",
    first ? `${first} is my craft. Here's the proof.` : "",
  ];
  return drafts.filter(Boolean).filter((draft) => draft.length <= 120);
}

export const AVAILABILITY = ["Open to work", "Taking freelance projects", "Open to collaborate", "Just building for now"];

export const GOALS: Record<"BUILDER" | "ORGANIZATION" | "PARTNER", Choice[]> = {
  BUILDER: [
    { value: "GET_HIRED", label: "Find a job", detail: "Be seen by people who are hiring" },
    { value: "FIND_WORK", label: "Win freelance work", detail: "Paid projects and gigs" },
    { value: "FIND_TEAM", label: "Build with a team", detail: "Join people making something real" },
    { value: "LEARN", label: "Get better at my craft", detail: "Learn from people who do the work" },
  ],
  ORGANIZATION: [
    { value: "HIRE", label: "Hire someone", detail: "Find people by what they've proven" },
    { value: "SET_CHALLENGE", label: "Solve a real problem", detail: "Post a challenge and see who answers" },
    { value: "BUILD_TEAM", label: "Put a team together", detail: "Start a project and choose who joins" },
    { value: "LOOK_AROUND", label: "Just look around", detail: "See the talent here first" },
  ],
  PARTNER: [
    { value: "BACK_TALENT", label: "Back promising people", detail: "Find talent worth supporting" },
    { value: "FUND", label: "Offer funding or a programme", detail: "Post an opportunity people earn their way into" },
    { value: "LOOK_AROUND", label: "Just look around", detail: "See who's building what" },
  ],
};

export function goalsFor(role: Role) {
  return role === "ORGANIZATION" || role === "PARTNER" ? GOALS[role] : GOALS.BUILDER;
}

export type FirstMove = { title: string; href: string; reason: string; detail?: string; kind?: string };

/** Which kinds of opening best serve each goal, best first. */
const WANTS: Record<string, Suggestion["kind"][]> = {
  GET_HIRED: ["Opportunity", "Challenge", "Project", "Session"],
  FIND_WORK: ["Opportunity", "Project", "Challenge", "Session"],
  FIND_TEAM: ["Project", "Challenge", "Session", "Opportunity"],
  LEARN: ["Session", "Challenge", "Project", "Opportunity"],
};

const WHY: Record<string, string> = {
  GET_HIRED: "Employers here look at proof first, and this gets you some.",
  FIND_WORK: "Clients here look at proof first, and this gets you some.",
  FIND_TEAM: "Teams choose people by their work, and this is a good way in.",
  LEARN: "It's the quickest way to get better at something real.",
};

/** The one thing to do first, chosen from what's really open on Gummi today. */
export function bestOpening(goal: string, suggestions: Suggestion[]): FirstMove | null {
  const order = WANTS[goal] || WANTS.GET_HIRED;
  const ranked = [...suggestions].sort((a, b) => order.indexOf(a.kind) - order.indexOf(b.kind) || b.score - a.score);
  const pick = ranked[0];
  if (!pick) return null;
  return { title: pick.title, href: pick.href, detail: pick.detail, kind: pick.kind, reason: `${pick.reason}. ${WHY[goal] || WHY.GET_HIRED}` };
}

/** What people who aren't building should do first. */
export function organizationMove(goal: string): FirstMove {
  switch (goal) {
    case "SET_CHALLENGE":
      return { title: "Post your first challenge", href: "/challenges/new", reason: "Describe a real problem. The answers show you who can do the work." };
    case "HIRE":
      return { title: "Post an opportunity", href: "/opportunities/new", reason: "Say what the role needs. Applicants arrive with verified work, not a CV." };
    case "BUILD_TEAM":
      return { title: "Start a project", href: "/projects/new", reason: "Say what you're building and who you need. You choose who joins." };
    case "FUND":
      return { title: "Post an opportunity", href: "/opportunities/new", reason: "Say what it takes to qualify. People earn their way in with real work." };
    default:
      return { title: "See who's here", href: "/explore", reason: "Browse people by what they've proven, not who they know." };
  }
}
