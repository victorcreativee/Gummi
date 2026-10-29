"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import {
  getBuilderSkills,
  getChallenges,
  getLearningSessions,
  getMyApplications,
  getOpportunities,
  getProjects,
  getTrust,
  getUserLearning,
  getUserProjects,
  getReviewQueue,
  getUserProfile,
  getUserProofs,
} from "../../lib/api";
import { firstName, greeting, humanize } from "../../lib/format";
import { suggestFor, type Suggestion } from "../../lib/suggest";
import { ROLE_LABELS, Role, normalizeRole } from "../../lib/roles";
import WorkspaceSidebar from "../../components/workspace/WorkspaceSidebar";
import AccountChip from "../../components/workspace/AccountChip";
import Badge from "../../components/ui/Badge";
import Logo from "../../components/ui/Logo";
import {
  ArrowRightIcon,
  BookIcon,
  BriefcaseIcon,
  CheckIcon,
  CompassIcon,
  FolderIcon,
  LogoutIcon,
  RouteIcon,
  TargetIcon,
} from "../../components/ui/Icons";

type GummiUser = {
  id?: string;
  userId?: string;
  fullName: string;
  email: string;
  role: string;
};

type Snapshot = {
  hasHeadline: boolean;
  skillCount: number;
  proofCount: number;
  reviewedCount: number;
  verifiedCount: number;
  challengeSubmissionCount: number;
  challengesSetCount: number;
  projectCount: number;
  seatCount: number;
  hostedCount: number;
  offersCount: number;
  postedCount: number;
};

type QueuedProof = {
  id: string;
  title: string;
  careerCategory: string;
  proofType: string;
  reviewCount?: number;
};

type Step = {
  label: string;
  detail: string;
  done: boolean;
  /** Steps whose feature doesn't exist yet are shown, but can't be acted on. */
  live: boolean;
  href?: string;
};

function journeyFor(role: Role, s: Snapshot): Step[] {
  const profileStep: Step = {
    label: role === "MEMBER" || role === "EXPERT" ? "Tell people who you are" : "Describe what you do",
    detail:
      role === "MEMBER" || role === "EXPERT"
        ? "A headline and a short story about what you're building."
        : "Members and teams should know who you are and what you care about.",
    done: s.hasHeadline,
    live: true,
    href: "/dashboard",
  };

  if (role === "ORGANIZATION") {
    return [
      { label: "Join GUMMI", detail: "Your organization account is ready.", done: true, live: true },
      profileStep,
      {
        label: "Launch a practical challenge",
        detail: "Set a real task and see who can actually do it.",
        done: s.challengesSetCount > 0,
        live: true,
        href: "/challenges/new",
      },
      {
        label: "Discover verified talent",
        detail: "Find people by their proof of work, not their CV.",
        done: false,
        live: true,
        href: "/explore?verified=1",
      },
      {
        label: "Offer an opportunity",
        detail: "Jobs, freelance work or a place on your team, unlocked by proven trust.",
        done: s.postedCount > 0,
        live: true,
        href: "/opportunities/new",
      },
    ];
  }

  if (role === "PARTNER") {
    return [
      { label: "Join GUMMI", detail: "Your partner account is ready.", done: true, live: true },
      profileStep,
      { label: "Scout active teams", detail: "Watch real collaboration and execution history.", done: false, live: true, href: "/explore?tab=projects" },
      {
        label: "Back a promising team",
        detail: "Offer funding or a programme seat to people with a track record.",
        done: s.postedCount > 0,
        live: true,
        href: "/opportunities/new",
      },
    ];
  }

  return [
    { label: "Become a Member", detail: "You're in. Everyone starts here.", done: true, live: true },
    profileStep,
    {
      label: "Take on a practical challenge",
      detail: "A real problem set by an Expert or Organization.",
      done: s.challengeSubmissionCount > 0,
      live: true,
      href: "/challenges",
    },
    {
      label: "Name at least 3 skills",
      detail: "Claims are a starting point. Proof comes next.",
      done: s.skillCount >= 3,
      live: true,
      href: "/dashboard",
    },
    {
      label: "Build your first proof of work",
      detail: "Share something you made: the challenge, your process, the outcome.",
      done: s.proofCount > 0,
      live: true,
      href: "/dashboard#ledger",
    },
    {
      label: "Receive feedback",
      detail: "Share your proof's link. Experts and peers review it.",
      done: s.reviewedCount > 0,
      live: true,
      href: "/dashboard#ledger",
    },
    {
      label: "Gain verification",
      detail: "One Expert review, or three peer reviews, averaging 3.5 or more.",
      done: s.verifiedCount > 0,
      live: true,
      href: "/dashboard#ledger",
    },
    {
      label: "Join a team and build",
      detail: "Real projects with real teammates, who rate each other at the end.",
      done: s.projectCount > 0,
      live: true,
      href: "/projects",
    },
    {
      label: "Learn from Experts",
      detail: "Short, practical sessions for $1 to $10, or free.",
      done: s.seatCount > 0,
      live: true,
      href: "/learn",
    },
    ...(role === "EXPERT"
      ? [
          {
            label: "Teach what you know",
            detail: "Host a workshop, critique or mentorship session.",
            done: s.hostedCount > 0,
            live: true,
            href: "/learn/new",
          },
        ]
      : []),
    {
      label: "Unlock opportunities",
      detail: "Work, teams and funding that follow trust. Done when you get an offer.",
      done: s.offersCount > 0,
      live: true,
      href: "/opportunities",
    },
  ];
}

const SECTIONS: { label: string; icon: typeof CompassIcon; href?: string; copy: Record<Role, string> }[] = [
  {
    label: "Explore",
    icon: CompassIcon,
    href: "/explore",
    copy: {
      MEMBER: "Find Experts, teams and organizations worth learning from.",
      EXPERT: "Find Members whose work shows real potential.",
      ORGANIZATION: "Search talent by verified proof of work.",
      PARTNER: "Discover underrated builders and active teams.",
    },
  },
  {
    label: "Learn",
    icon: BookIcon,
    href: "/learn",
    copy: {
      MEMBER: "Short, affordable sessions taught by people doing the work.",
      EXPERT: "Run workshops and live critiques for a small fee.",
      ORGANIZATION: "Sponsor learning in the skills you hire for.",
      PARTNER: "Fund programmes that grow the next builders.",
    },
  },
  {
    label: "Challenges",
    icon: TargetIcon,
    href: "/challenges",
    copy: {
      MEMBER: "Practical tasks that turn into proof of work.",
      EXPERT: "Create challenges and review submissions.",
      ORGANIZATION: "Post real industry problems to the community.",
      PARTNER: "See who rises to the hardest problems.",
    },
  },
  {
    label: "Projects",
    icon: FolderIcon,
    href: "/projects",
    copy: {
      MEMBER: "Join teams, build together, earn teammate ratings.",
      EXPERT: "Mentor teams or start one of your own.",
      ORGANIZATION: "Sponsor projects and recruit whole teams.",
      PARTNER: "Observe teams by how they actually deliver.",
    },
  },
  {
    label: "Opportunities",
    icon: BriefcaseIcon,
    href: "/opportunities",
    copy: {
      MEMBER: "Jobs, freelance work and startup seats unlocked by trust.",
      EXPERT: "Advisory, teaching and founding opportunities.",
      ORGANIZATION: "Offer roles to people who've proven themselves.",
      PARTNER: "Funding and programme seats for promising teams.",
    },
  },
];

export default function HomePage() {
  const router = useRouter();
  const [user, setUser] = useState<GummiUser | null>(null);
  const [snapshot, setSnapshot] = useState<Snapshot | null>(null);
  const [queue, setQueue] = useState<QueuedProof[]>([]);
  const [suggestions, setSuggestions] = useState<Suggestion[]>([]);

  useEffect(() => {
    const token = localStorage.getItem("gummi_token");
    const storedUser = localStorage.getItem("gummi_user");

    if (!token || !storedUser) {
      router.push("/login");
      return;
    }

    const parsedUser: GummiUser = JSON.parse(storedUser);
    const currentUserId = parsedUser.id || parsedUser.userId || "";

    Promise.all([
      getBuilderSkills(currentUserId).catch(() => []),
      getUserProfile(currentUserId).catch(() => null),
      getUserProofs(currentUserId).catch(() => []),
      getReviewQueue(currentUserId).catch(() => []),
      getChallenges().catch(() => []),
      getUserProjects(currentUserId).catch(() => []),
      getUserLearning(currentUserId).catch(() => []),
      normalizeRole(parsedUser.role) === "EXPERT"
        ? getLearningSessions({ hostId: currentUserId }).catch(() => [])
        : Promise.resolve([]),
      ["MEMBER", "EXPERT"].includes(normalizeRole(parsedUser.role))
        ? getMyApplications().catch(() => [])
        : Promise.resolve([]),
      normalizeRole(parsedUser.role) !== "MEMBER"
        ? getOpportunities({ posterId: currentUserId }).catch(() => [])
        : Promise.resolve([]),
    ]).then(([skills, profile, proofs, queued, challenges, projects, learning, hosted, applications, posted]) => {
      setUser(parsedUser);
      setQueue(queued);
      setSnapshot({
        hasHeadline: Boolean(profile?.headline),
        skillCount: skills.length,
        proofCount: proofs.length,
        reviewedCount: proofs.filter(
          (p: { reviewCount?: number }) => (p.reviewCount || 0) > 0
        ).length,
        verifiedCount: proofs.filter(
          (p: { reviewStatus?: string }) => p.reviewStatus === "VERIFIED"
        ).length,
        challengeSubmissionCount: proofs.filter(
          (p: { challengeId?: string }) => Boolean(p.challengeId)
        ).length,
        challengesSetCount: challenges.filter((c) => c.creatorId === currentUserId).length,
        projectCount: projects.length,
        seatCount: learning.length,
        hostedCount: hosted.length,
        offersCount: applications.filter((a) =>
          ["OFFERED", "ACCEPTED"].includes(a.application.status)
        ).length,
        postedCount: posted.length,
      });

      if (!["MEMBER", "EXPERT"].includes(normalizeRole(parsedUser.role))) return;
      // Suggestions come second so the journey shows without waiting on them.
      Promise.all([
        getLearningSessions().catch(() => []),
        getProjects("LOOKING_FOR_MEMBERS").catch(() => []),
        getOpportunities().catch(() => []),
        getTrust(currentUserId).catch(() => null),
      ]).then(([sessions, openProjects, opportunities, trust]) => {
        const doneIds = new Set<string>([
          ...proofs.map((p: { challengeId?: string }) => p.challengeId).filter(Boolean),
          ...projects.map((p) => p.id),
          ...learning.map((session) => session.id),
          ...applications.map((a) => a.application.opportunityId),
        ]);
        setSuggestions(
          suggestFor(
            {
              userId: currentUserId,
              skills: skills.map((skill: { skillName: string }) => skill.skillName),
              fields: [...new Set<string>(proofs.map((p: { careerCategory: string }) => p.careerCategory))],
              trust,
              doneIds,
            },
            { challenges, sessions, projects: openProjects, opportunities }
          )
        );
      });
    });
  }, [router]);

  function handleLogout() {
    localStorage.removeItem("gummi_token");
    localStorage.removeItem("gummi_user");
    router.push("/login");
  }

  if (!user || !snapshot) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-canvas">
        <div className="flex items-center gap-3 text-sm text-ink-3">
          <span className="h-4 w-4 animate-spin rounded-full border-2 border-line border-t-brand" />
          Opening GUMMI…
        </div>
      </main>
    );
  }

  const role = normalizeRole(user.role);
  const steps = journeyFor(role, snapshot);
  const next = steps.find((step) => !step.done && step.live);
  const doneCount = steps.filter((step) => step.done).length;
  const isBuilder = role === "MEMBER" || role === "EXPERT";

  return (
    <div className="flex min-h-screen bg-canvas text-ink">
      <WorkspaceSidebar
        active="home"
        onNewProof={isBuilder ? () => router.push("/dashboard#ledger") : undefined}
        onLogout={handleLogout}
      />

      <div className="min-w-0 flex-1">
        <div className="sticky top-0 z-20 flex h-12 items-center justify-between gap-3 border-b border-line bg-canvas/85 px-4 backdrop-blur md:px-6">
          <div className="flex items-center gap-3">
            <span className="lg:hidden">
              <Logo href="/home" />
            </span>
            <p className="hidden text-sm text-ink lg:block">Home</p>
          </div>
          <div className="flex items-center gap-1">
            <a href="/dashboard" className="btn btn-ghost btn-sm lg:hidden">
              <RouteIcon size={14} />
              My Journey
            </a>
            <button
              onClick={handleLogout}
              aria-label="Log out"
              className="btn btn-ghost btn-sm lg:hidden"
            >
              <LogoutIcon size={14} />
            </button>
            <AccountChip fullName={user.fullName} role={user.role} />
          </div>
        </div>

        <main className="mx-auto max-w-5xl px-4 pt-10 pb-24 md:px-8 md:pt-14">
          <header>
            <p className="font-serif text-xl text-ink-2 italic">
              {greeting()}
              {firstName(user.fullName) ? `, ${firstName(user.fullName)}` : ""}.
            </p>
            <div className="mt-3 flex flex-wrap items-center gap-3">
              <h1 className="text-3xl font-semibold tracking-tight">
                {isBuilder ? "Your work, moving forward" : "Welcome to GUMMI"}
              </h1>
              <Badge tone="brand">{ROLE_LABELS[role]}</Badge>
            </div>
          </header>

          {next && (
            <section className="mt-8 flex flex-col gap-4 rounded-lg border border-line bg-paper p-5 sm:flex-row sm:items-center sm:justify-between">
              <div>
                <p className="text-xs font-medium text-ink-3">Next step</p>
                <p className="mt-1 font-semibold">{next.label}</p>
                <p className="mt-0.5 text-sm text-ink-2">{next.detail}</p>
              </div>
              {next.href && (
                <a href={next.href} className="btn btn-primary btn-sm shrink-0">
                  Continue
                  <ArrowRightIcon size={14} />
                </a>
              )}
            </section>
          )}

          {isBuilder && (
            <dl className="mt-8 grid grid-cols-3 divide-x divide-line rounded-lg border border-line">
              {[
                ["Proofs", snapshot.proofCount],
                ["Skills", snapshot.skillCount],
                ["Verified", snapshot.verifiedCount],
              ].map(([label, value]) => (
                <div key={label} className="px-4 py-3">
                  <dt className="text-xs text-ink-3">{label}</dt>
                  <dd className="mt-1 text-xl font-semibold tabular-nums">{value}</dd>
                </div>
              ))}
            </dl>
          )}

          <div className="mt-12 grid gap-12 lg:grid-cols-[minmax(0,1fr)_300px]">
            <section>
              <div className="flex items-end justify-between gap-4">
                <div>
                  <h2 className="text-sm font-semibold">Your journey</h2>
                  <p className="mt-0.5 text-sm text-ink-2">
                    Challenge, proof, trust, opportunity. One step at a time.
                  </p>
                </div>
                <span className="text-xs text-ink-3">
                  {doneCount} of {steps.length}
                </span>
              </div>

              <ol className="mt-4">
                {steps.map((step, index) => {
                  const isNext = step === next;
                  return (
                    <li key={step.label} className="relative flex gap-4 pb-5 last:pb-0">
                      {index < steps.length - 1 && (
                        <span className="absolute top-6 bottom-0 left-[9px] w-px bg-line" />
                      )}
                      <span
                        className={`relative mt-0.5 grid h-5 w-5 shrink-0 place-items-center rounded-full border text-[10px] ${
                          step.done
                            ? "border-brand bg-brand text-white"
                            : isNext
                              ? "border-brand bg-canvas text-brand"
                              : "border-line-2 bg-canvas text-ink-3"
                        }`}
                      >
                        {step.done ? <CheckIcon size={11} strokeWidth={3} /> : index + 1}
                      </span>
                      <div className="min-w-0">
                        <div className="flex flex-wrap items-center gap-2">
                          <p
                            className={`text-sm ${
                              step.done ? "text-ink-3" : step.live ? "font-medium text-ink" : "text-ink-2"
                            }`}
                          >
                            {step.label}
                          </p>
                          {!step.live && !step.done && <Badge>Soon</Badge>}
                        </div>
                        <p className="mt-0.5 text-sm text-ink-3">{step.detail}</p>
                      </div>
                    </li>
                  );
                })}
              </ol>
            </section>

            <aside>
              {suggestions.length > 0 && (
                <div className="mb-10">
                  <h2 className="text-sm font-semibold">Suggested for you</h2>
                  <p className="mt-0.5 text-sm text-ink-2">Picked from your skills and the work you&apos;ve shown.</p>
                  <ul className="mt-4 divide-y divide-line rounded-lg border border-line">
                    {suggestions.map((suggestion) => (
                      <li key={suggestion.href}>
                        <a href={suggestion.href} className="block px-4 py-3 hover:bg-paper">
                          <p className="text-xs text-ink-3">{suggestion.kind}</p>
                          <p className="mt-0.5 truncate text-sm font-medium">{suggestion.title}</p>
                          <p className="mt-0.5 truncate text-xs text-ink-3">{suggestion.detail}</p>
                          <p className="mt-1.5 text-xs text-brand">{suggestion.reason}</p>
                        </a>
                      </li>
                    ))}
                  </ul>
                </div>
              )}

              {isBuilder && queue.length > 0 && (
                <div className="mb-10">
                  <h2 className="text-sm font-semibold">Give feedback</h2>
                  <p className="mt-0.5 text-sm text-ink-2">
                    Work from others waiting for an honest review.
                  </p>
                  <ul className="mt-4 divide-y divide-line rounded-lg border border-line">
                    {queue.map((proof) => (
                      <li key={proof.id}>
                        <a
                          href={`/proofs/${proof.id}#feedback`}
                          className="block px-4 py-3 hover:bg-paper"
                        >
                          <p className="truncate text-sm font-medium">{proof.title}</p>
                          <p className="mt-0.5 text-xs text-ink-3">
                            {humanize(proof.careerCategory)} ·{" "}
                            {proof.reviewCount
                              ? `${proof.reviewCount} ${proof.reviewCount === 1 ? "review" : "reviews"}`
                              : "No reviews yet"}
                          </p>
                        </a>
                      </li>
                    ))}
                  </ul>
                </div>
              )}

              <h2 className="text-sm font-semibold">Across GUMMI</h2>
              <p className="mt-0.5 text-sm text-ink-2">Where the work happens.</p>
              <ul className="mt-4 divide-y divide-line rounded-lg border border-line">
                {SECTIONS.map(({ label, icon: Icon, href, copy }) => {
                  const body = (
                    <>
                      <Icon size={16} className="mt-0.5 shrink-0 text-ink-3" />
                      <div className="min-w-0 flex-1">
                        <p className="text-sm font-medium">{label}</p>
                        <p className="mt-0.5 text-sm text-ink-2">{copy[role]}</p>
                      </div>
                      {href ? (
                        <ArrowRightIcon size={14} className="mt-1 shrink-0 text-ink-3" />
                      ) : (
                        <span className="shrink-0 text-xs text-ink-3">Soon</span>
                      )}
                    </>
                  );
                  return (
                    <li key={label}>
                      {href ? (
                        <a href={href} className="flex gap-3 px-4 py-3 hover:bg-paper">
                          {body}
                        </a>
                      ) : (
                        <div className="flex gap-3 px-4 py-3">{body}</div>
                      )}
                    </li>
                  );
                })}
              </ul>
            </aside>
          </div>
        </main>
      </div>
    </div>
  );
}
