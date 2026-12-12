"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import {
  getBuilderSkills,
  getChallenges,
  getLearningSessions,
  getMyApplications,
  getOpportunities,
  getProfessionalCareers,
  getProjects,
  getTrust,
  getUserLearning,
  getUserProjects,
  getReviewQueue,
  getUserProfile,
  getUserProofs,
} from "../../lib/api";
import { categoryLabel, firstName, greeting } from "../../lib/format";
import { suggestFor, type Suggestion } from "../../lib/suggest";
import { Role, normalizeRole } from "../../lib/roles";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import {
  ArrowRightIcon,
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
  professionalCount: number;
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
    href: "/welcome",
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
      { label: "Scout active teams", detail: "Ventures ranked by what their teams delivered.", done: false, live: true, href: "/ventures" },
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
      detail: "A real problem set by an Expert or Organization. Or share work you've already made.",
      // A challenge is one way to a first proof; someone who already has proof is past this.
      done: s.challengeSubmissionCount > 0 || s.proofCount > 0,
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
      href: "/dashboard?new=proof",
    },
    {
      label: "Become a Professional",
      detail: "Explain your work, show it's yours and pass a timed test. It opens teams, paid work and teaching.",
      done: s.professionalCount > 0 || role === "EXPERT",
      live: true,
      href: "/professional",
    },
    {
      label: "Receive feedback",
      detail: "Share your proof's link. Experts and peers review it.",
      done: s.reviewedCount > 0,
      live: true,
      href: "/dashboard#ledger",
    },
    {
      label: "Join a team and build",
      detail: "For Professionals. Teammates rate each other at the end.",
      done: s.projectCount > 0,
      live: true,
      href: "/projects",
    },
    {
      label: "Learn from people who've proved it",
      detail: "Short, practical sessions for $1 to $10, or free.",
      done: s.seatCount > 0,
      live: true,
      href: "/learn",
    },
    {
      label: "Teach what you know",
      detail:
        role === "EXPERT"
          ? "Host a workshop, critique or mentorship session."
          : "For Professionals. Host a workshop, critique or mentorship session in your career.",
      done: s.hostedCount > 0,
      live: role === "EXPERT" || s.professionalCount > 0,
      href: "/learn/new",
    },
    {
      label: "Unlock opportunities",
      detail: "Work, teams and funding that follow trust. Done when you get an offer.",
      done: s.offersCount > 0,
      live: true,
      href: "/opportunities",
    },
  ];
}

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
    if ((parsedUser as { admin?: boolean }).admin) {
      router.replace("/admin");
      return;
    }
    const currentUserId = parsedUser.id || parsedUser.userId || "";

    Promise.all([
      getBuilderSkills(currentUserId).catch(() => []),
      getUserProfile(currentUserId).catch(() => null),
      getUserProofs(currentUserId).catch(() => []),
      getReviewQueue(currentUserId).catch(() => []),
      getChallenges().catch(() => []),
      getUserProjects(currentUserId).catch(() => []),
      getUserLearning(currentUserId).catch(() => []),
      ["MEMBER", "EXPERT"].includes(normalizeRole(parsedUser.role))
        ? getLearningSessions({ hostId: currentUserId }).catch(() => [])
        : Promise.resolve([]),
      ["MEMBER", "EXPERT"].includes(normalizeRole(parsedUser.role))
        ? getMyApplications().catch(() => [])
        : Promise.resolve([]),
      normalizeRole(parsedUser.role) !== "MEMBER"
        ? getOpportunities({ posterId: currentUserId }).catch(() => [])
        : Promise.resolve([]),
      getProfessionalCareers(currentUserId).catch(() => []),
    ]).then(([skills, profile, proofs, queued, challenges, projects, learning, hosted, applications, posted, careers]) => {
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
        professionalCount: careers.length,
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
              // The field chosen at welcome counts before any proof exists.
              fields: [
                ...new Set<string>(
                  [profile?.careerCategory, ...proofs.map((p: { careerCategory: string }) => p.careerCategory)].filter(Boolean)
                ),
              ],
              trust,
              doneIds,
              professionalCareers: careers,
            },
            { challenges, sessions, projects: openProjects, opportunities }
          ).filter((suggestion) => suggestion.inField || !profile?.careerCategory)
        );
      });
    });
  }, [router]);


  if (!user || !snapshot) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-canvas">
        <div className="flex items-center gap-3 text-sm text-ink-3">
          One moment…
        </div>
      </main>
    );
  }

  const role = normalizeRole(user.role);
  const steps = journeyFor(role, snapshot);
  const next = steps.find((step) => !step.done && step.live);
  const doneCount = steps.filter((step) => step.done).length;
  const isBuilder = role === "MEMBER" || role === "EXPERT";
  const name = isBuilder ? firstName(user.fullName) : user.fullName;
  const plural = (count: number, word: string) => `${count} ${word}${count === 1 ? "" : "s"}`;
  const summary = !isBuilder
    ? "See who's building, and what you could do together."
    : snapshot.proofCount === 0
      ? "Your profile is ready. Now let's put some work on it."
      : snapshot.verifiedCount > 0
        ? `${plural(snapshot.proofCount, "proof")} shared, ${snapshot.verifiedCount} verified.`
        : `${plural(snapshot.proofCount, "proof")} shared. Reviews make them count.`;

  return (
    <WorkspaceShell active="home" title="Home">

        <main className="page">
          <header>
            <h1 className="font-serif text-4xl tracking-tight md:text-5xl">
              {greeting()}
              {name ? `, ${name}` : ""}.
            </h1>
            <p className="mt-2 text-ink-2">{summary}</p>
          </header>

          {next && (
            <section className="mt-8 flex flex-col gap-4 rounded-lg bg-paper p-5 sm:flex-row sm:items-center sm:justify-between">
              <div>
                <p className="font-medium">{next.label}</p>
                <p className="mt-0.5 text-sm text-ink-2">{next.detail}</p>
              </div>
              {next.href && (
                <a href={next.href} className="btn btn-primary btn-sm shrink-0">
                  Do this next
                  <ArrowRightIcon size={14} />
                </a>
              )}
            </section>
          )}

          <div className="mt-12 grid gap-x-16 gap-y-12 lg:grid-cols-2">
            {suggestions.length > 0 && (
              <section>
                <h2 className="text-sm font-semibold">Worth a look</h2>
                <ul className="mt-2 divide-y divide-line">
                  {suggestions.slice(0, 3).map((suggestion) => (
                    <li key={suggestion.href}>
                      <a href={suggestion.href} className="group block py-3">
                        <p className="truncate text-sm font-medium group-hover:underline">{suggestion.title}</p>
                        <p className="mt-0.5 truncate text-xs text-ink-3">
                          {suggestion.kind} · {suggestion.detail}
                        </p>
                        <p className="mt-1 text-xs text-ink-2">{suggestion.reason}</p>
                      </a>
                    </li>
                  ))}
                </ul>
              </section>
            )}

            {isBuilder && queue.length > 0 && (
              <section>
                <h2 className="text-sm font-semibold">Someone&apos;s waiting on a review</h2>
                <ul className="mt-2 divide-y divide-line">
                  {queue.slice(0, 3).map((proof) => (
                    <li key={proof.id}>
                      <a href={`/proofs/${proof.id}#feedback`} className="group block py-3">
                        <p className="truncate text-sm font-medium group-hover:underline">{proof.title}</p>
                        <p className="mt-0.5 text-xs text-ink-3">
                          {categoryLabel(proof.careerCategory)} ·{" "}
                          {proof.reviewCount
                            ? `${proof.reviewCount} ${proof.reviewCount === 1 ? "review" : "reviews"} so far`
                            : "Nobody's reviewed it yet"}
                        </p>
                      </a>
                    </li>
                  ))}
                </ul>
              </section>
            )}
          </div>

          <details className="group mt-12 border-t border-line pt-4" open={!isBuilder}>
            <summary className="flex cursor-pointer list-none items-center justify-between gap-4 text-sm text-ink-2 hover:text-ink">
              <span>Where you are on Gummi</span>
              <span className="text-xs text-ink-3 tabular-nums">
                {doneCount} of {steps.length} done
              </span>
            </summary>
            <ol className="mt-5 grid gap-x-16 gap-y-4 lg:grid-cols-2">
              {steps.map((step) => (
                <li key={step.label} className="flex gap-3">
                  <span
                    className={`mt-1.5 h-2 w-2 shrink-0 rotate-45 border ${
                      step.done ? "border-clay bg-clay" : step === next ? "border-clay" : "border-line-2"
                    }`}
                  />
                  <div className="min-w-0">
                    <p className={`text-sm ${step.done ? "text-ink-3" : "text-ink"}`}>
                      {step.href && !step.done ? (
                        <a href={step.href} className="hover:underline">
                          {step.label}
                        </a>
                      ) : (
                        step.label
                      )}
                    </p>
                    {!step.done && <p className="mt-0.5 text-xs text-ink-3">{step.detail}</p>}
                  </div>
                </li>
              ))}
            </ol>
          </details>
        </main>
    </WorkspaceShell>
  );
}
