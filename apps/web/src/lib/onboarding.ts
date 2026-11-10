import { categoryLabel } from "./format";
import type { Role } from "./roles";
import type { Suggestion } from "./suggest";

export type Choice = { value: string; label: string; detail: string };

/** Fields, in the words people use for their own work. */
export const FIELDS: Choice[] = [
  { value: "SOFTWARE_ENGINEERING", label: "I engineer software", detail: "Systems, backends, infrastructure, data" },
  { value: "WEB_MOBILE_DEVELOPMENT", label: "I build web and mobile apps", detail: "Websites, Android, iOS, the interfaces people use" },
  { value: "CREATIVE_DESIGN", label: "I design", detail: "Products, interfaces, visual and creative direction" },
  { value: "GRAPHIC_DESIGN", label: "I do graphic design", detail: "Brands, logos, posters, print" },
  { value: "FILM_MAKING", label: "I make films", detail: "Directing, shooting, editing, documentary" },
  { value: "ANIMATION", label: "I animate", detail: "2D, 3D, characters, storyboards" },
  { value: "MOTION_DESIGN", label: "I do motion design", detail: "Motion graphics, titles, explainers" },
  { value: "TECH_SCIENCE", label: "I work in science and technology", detail: "Research, hardware, AI, new inventions" },
];

/** A starting list, so nobody faces an empty box. They can always add their own. */
export const SKILLS_BY_FIELD: Record<string, string[]> = {
  SOFTWARE_ENGINEERING: ["Java", "Python", "Go", "C++", "SQL", "APIs", "System Design", "Cloud", "Docker", "Git"],
  WEB_MOBILE_DEVELOPMENT: ["JavaScript", "TypeScript", "React", "Next.js", "Node.js", "Flutter", "React Native", "Kotlin", "Swift", "HTML & CSS"],
  CREATIVE_DESIGN: ["Figma", "UI Design", "UX Research", "Prototyping", "Design Systems", "Art Direction", "Illustration"],
  GRAPHIC_DESIGN: ["Illustrator", "Photoshop", "InDesign", "Branding", "Typography", "Logo Design", "Print Design", "Layout"],
  FILM_MAKING: ["Directing", "Cinematography", "Video Editing", "Premiere Pro", "DaVinci Resolve", "Sound", "Screenwriting", "Colour Grading"],
  ANIMATION: ["2D Animation", "3D Animation", "Blender", "Maya", "Character Design", "Storyboarding", "Rigging", "Toon Boom"],
  MOTION_DESIGN: ["After Effects", "Cinema 4D", "Motion Graphics", "Kinetic Typography", "Lottie", "Compositing", "Sound Design"],
  TECH_SCIENCE: ["Research", "Machine Learning", "Data Science", "Python", "Electronics", "Robotics", "IoT", "Prototyping"],
};

const ROLE_NOUN: Record<string, string> = {
  SOFTWARE_ENGINEERING: "Software engineer",
  WEB_MOBILE_DEVELOPMENT: "Developer",
  CREATIVE_DESIGN: "Designer",
  GRAPHIC_DESIGN: "Graphic designer",
  FILM_MAKING: "Film maker",
  ANIMATION: "Animator",
  MOTION_DESIGN: "Motion designer",
  TECH_SCIENCE: "Technology scientist",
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
export function bestOpening(goal: string, suggestions: Suggestion[], career?: string): FirstMove | null {
  const order = WANTS[goal] || WANTS.GET_HIRED;
  const ranked = [...suggestions].sort((a, b) => order.indexOf(a.kind) - order.indexOf(b.kind) || b.score - a.score);
  // Something from another career is no first step: sharing your own work is.
  const pick = career ? ranked.find((s) => s.inField) : ranked[0];
  if (!pick && career) {
    return {
      title: "Share your first piece of work",
      href: "/dashboard?new=proof",
      reason: `Two pieces of ${categoryLabel(career)} work, written up in full, start your way to becoming a Professional.`,
    };
  }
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
