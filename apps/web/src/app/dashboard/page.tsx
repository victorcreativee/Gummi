"use client";

import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import {
  addBuilderSkill,
  getBuilderSkills,
  getUserProfile,
  saveUserProfile,
  createProof,
  getUserProofs,
} from "../../lib/api";
import { firstName, greeting } from "../../lib/format";
import WorkspaceSidebar from "../../components/workspace/WorkspaceSidebar";
import AccountChip from "../../components/workspace/AccountChip";
import ActivityGraph from "../../components/workspace/ActivityGraph";
import ProofCard from "../../components/proof/ProofCard";
import Avatar from "../../components/ui/Avatar";
import Logo from "../../components/ui/Logo";
import Modal from "../../components/ui/Modal";
import {
  CheckIcon,
  ClockIcon,
  ExternalIcon,
  LedgerIcon,
  LogoutIcon,
  PencilIcon,
  PinIcon,
  PlusIcon,
} from "../../components/ui/Icons";

type GummiUser = {
  id?: string;
  userId?: string;
  fullName: string;
  email: string;
  role: string;
  token: string;
};

type BuilderSkill = {
  id: string;
  userId: string;
  skillName: string;
  status: string;
  createdAt: string;
};
type ProofSubmission = {
  id: string;
  userId: string;
  title: string;
  careerCategory: string;
  proofType: string;
  description: string;
  proofLink?: string;
  mediaUrl?: string;
  toolsUsed?: string;
  status: string;
  verificationScore: number;
  reviewCount?: number;
  createdAt: string;
  reviewStatus?: string;
  reviewNotes?: string;
  reviewedBy?: string;
  reviewedAt?: string;
  challenge?: string;
  process?: string;
  outcome?: string;
};
export default function DashboardPage() {
  const router = useRouter();

  const [user, setUser] = useState<GummiUser | null>(null);
  const [checkingAuth, setCheckingAuth] = useState(true);

  const [skills, setSkills] = useState<BuilderSkill[]>([]);
  const [skillMessage, setSkillMessage] = useState("");
  const [savingSkill, setSavingSkill] = useState(false);
  const [customSkill, setCustomSkill] = useState("");

  const [headline, setHeadline] = useState("");
  const [location, setLocation] = useState("");
  const [availability, setAvailability] = useState("");
  const [buildingNow, setBuildingNow] = useState("");
  const [story, setStory] = useState("");
  const [profileMessage, setProfileMessage] = useState("");
  const [savingProfile, setSavingProfile] = useState(false);
  const [profileSaved, setProfileSaved] = useState(false);
  const [editingProfile, setEditingProfile] = useState(false);
  const [proofs, setProofs] = useState<ProofSubmission[]>([]);
  const [showProofForm, setShowProofForm] = useState(false);
  const [savingProof, setSavingProof] = useState(false);
  const [proofMessage, setProofMessage] = useState("");

  const [proofTitle, setProofTitle] = useState("");
  const [careerCategory, setCareerCategory] = useState("TECH_BUILDER");
  const [proofType, setProofType] = useState("PROJECT");
  const [proofDescription, setProofDescription] = useState("");
  const [challenge, setChallenge] = useState("");
  const [process, setProcess] = useState("");
  const [outcome, setOutcome] = useState("");
  const [proofLink, setProofLink] = useState("");
  const [toolsUsed, setToolsUsed] = useState("");

  function getCurrentUserId() {
    return user?.id || user?.userId;
  }

  useEffect(() => {
    const token = localStorage.getItem("gummi_token");
    const storedUser = localStorage.getItem("gummi_user");

    if (!token || !storedUser) {
      router.push("/login");
      return;
    }

    const parsedUser = JSON.parse(storedUser);
    const currentUserId = parsedUser.id || parsedUser.userId;

    Promise.all([
      getBuilderSkills(currentUserId).catch(() => []),
      getUserProfile(currentUserId).catch(() => null),
      getUserProofs(currentUserId).catch(() => []),
    ])
      .then(([loadedSkills, loadedProfile, loadedProofs]) => {
        setUser(parsedUser);
        setSkills(loadedSkills);
        setProofs(loadedProofs);

        if (loadedProfile) {
          setHeadline(loadedProfile.headline || "");
          setLocation(loadedProfile.location || "");
          setAvailability(loadedProfile.availability || "");
          setBuildingNow(loadedProfile.buildingNow || "");
          setStory(loadedProfile.story || "");
          setProfileSaved(true);
          setEditingProfile(false);
        } else {
          setEditingProfile(true);
        }
      })
      .finally(() => setCheckingAuth(false));
  }, [router]);

  async function handleAddSkill(skillName: string) {
    const currentUserId = getCurrentUserId();

    if (!currentUserId) {
      setSkillMessage("Your session is missing. Please login again.");
      return;
    }

    setSavingSkill(true);
    setSkillMessage("");

    try {
      const savedSkill = await addBuilderSkill({
        userId: currentUserId,
        skillName,
      });

      setSkills((currentSkills) => [savedSkill, ...currentSkills]);
      setSkillMessage(`${skillName} added to your profile.`);
    } catch (error) {
      setSkillMessage(
        error instanceof Error ? error.message : "Could not add skill"
      );
    } finally {
      setSavingSkill(false);
    }
  }

  async function handleCustomSkillSubmit(event: FormEvent) {
    event.preventDefault();

    const cleanSkill = customSkill.trim();

    if (!cleanSkill) {
      setSkillMessage("Write a skill first.");
      return;
    }

    await handleAddSkill(cleanSkill);
    setCustomSkill("");
  }

  async function handleSaveProfile(event: FormEvent) {
    event.preventDefault();

    const currentUserId = getCurrentUserId();

    if (!currentUserId) {
      setProfileMessage("Your session is missing. Please login again.");
      return;
    }

    setSavingProfile(true);
    setProfileMessage("");

    try {
      await saveUserProfile({
        userId: currentUserId,
        headline,
        location,
        availability,
        buildingNow,
        story,
      });

      setProfileMessage("");
      setProfileSaved(true);
      setEditingProfile(false);
    } catch (error) {
      setProfileMessage(
        error instanceof Error ? error.message : "Could not save profile"
      );
    } finally {
      setSavingProfile(false);
    }
  }
  async function handleCreateProof(event: FormEvent) {
    event.preventDefault();

    const currentUserId = getCurrentUserId();

    if (!currentUserId) {
      setProofMessage("Your session is missing. Please login again.");
      return;
    }

    setSavingProof(true);
    setProofMessage("");

    try {
      const savedProof = await createProof({
        userId: currentUserId,
        title: proofTitle,
        careerCategory,
        proofType,
        description: proofDescription,
        challenge,
        process,
        outcome,
        proofLink,
        toolsUsed,
      });

      setProofs((currentProofs) => [savedProof, ...currentProofs]);
      setProofMessage("Proof added — your profile has one more real signal.");

      setProofTitle("");
      setCareerCategory("TECH_BUILDER");
      setProofType("PROJECT");
      setProofDescription("");
      setChallenge("");
      setProcess("");
      setOutcome("");
      setProofLink("");
      setToolsUsed("");
      setShowProofForm(false);
    } catch (error) {
      setProofMessage(
        error instanceof Error ? error.message : "Could not submit proof"
      );
    } finally {
      setSavingProof(false);
    }
  }
  function handleLogout() {
    localStorage.removeItem("gummi_token");
    localStorage.removeItem("gummi_user");
    router.push("/login");
  }

  function openProofForm() {
    setProofMessage("");
    setShowProofForm(true);
  }

  if (checkingAuth) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-canvas">
        <div className="flex items-center gap-3 text-sm text-ink-3">
          <span className="h-4 w-4 animate-spin rounded-full border-2 border-line border-t-brand" />
          Opening your workspace…
        </div>
      </main>
    );
  }

  const userId = getCurrentUserId();
  const name = user?.fullName || "GUMMI member";
  const activityDates = [
    ...proofs.map((p) => p.createdAt),
    ...skills.map((s) => s.createdAt),
  ];

  const checklist = [
    {
      label: "Tell people who you are",
      done: profileSaved && Boolean(headline),
      action: () => setEditingProfile(true),
    },
    {
      label: "Add at least 3 skills",
      done: skills.length >= 3,
      action: () => document.getElementById("skill-input")?.focus(),
    },
    {
      label: "Submit your first proof",
      done: proofs.length > 0,
      action: openProofForm,
    },
  ];
  const doneCount = checklist.filter((c) => c.done).length;

  return (
    <div className="flex min-h-screen bg-canvas text-ink">
      <WorkspaceSidebar
        active="journey"
        onNewProof={openProofForm}
        onLogout={handleLogout}
      />

      <div className="min-w-0 flex-1">
        {/* Top bar */}
        <div className="sticky top-0 z-20 flex h-12 items-center justify-between gap-3 border-b border-line bg-canvas/85 px-4 backdrop-blur md:px-6">
          <div className="flex items-center gap-3">
            <span className="lg:hidden">
              <Logo href="/home" />
            </span>
            <p className="hidden text-sm text-ink-3 lg:block">
              <span className="text-ink">My Journey</span>
            </p>
          </div>
          <div className="flex items-center gap-1">
            {userId && (
              <a href={`/profile/${userId}`} className="btn btn-ghost btn-sm">
                <ExternalIcon size={14} />
                <span className="hidden sm:inline">Public profile</span>
              </a>
            )}
            <button
              onClick={() => setEditingProfile(true)}
              className="btn btn-ghost btn-sm"
            >
              <PencilIcon size={14} />
              <span className="hidden sm:inline">Edit</span>
            </button>
            <button
              onClick={handleLogout}
              aria-label="Log out"
              className="btn btn-ghost btn-sm lg:hidden"
            >
              <LogoutIcon size={14} />
            </button>
            <AccountChip fullName={user?.fullName} role={user?.role} />
          </div>
        </div>

        <main className="mx-auto max-w-5xl px-4 pt-10 pb-24 md:px-8 md:pt-14">
          {/* Page header */}
          <header>
            <p className="font-serif text-xl text-ink-2 italic">
              {greeting()}
              {firstName(user?.fullName) ? `, ${firstName(user?.fullName)}` : ""}.
            </p>

            <div className="mt-5 flex items-start gap-5">
              <Avatar name={name} size={64} />
              <div className="min-w-0">
                <h1 className="text-3xl font-semibold tracking-tight">{name}</h1>
                <p className="mt-1 text-[15px] text-ink-2">
                  {headline || (
                    <button
                      onClick={() => setEditingProfile(true)}
                      className="text-ink-3 hover:text-ink-2"
                    >
                      Add a headline…
                    </button>
                  )}
                </p>
                <div className="mt-3 flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-ink-3">
                  <span className="inline-flex items-center gap-1.5">
                    <PinIcon size={14} />
                    {location || "No location"}
                  </span>
                  <span className="inline-flex items-center gap-1.5">
                    <ClockIcon size={14} />
                    {availability || "Availability not set"}
                  </span>
                  <span className="inline-flex items-center gap-1.5">
                    <LedgerIcon size={14} />
                    <span className="text-ink">{proofs.length}</span> proofs ·{" "}
                    <span className="text-ink">{skills.length}</span> skills
                  </span>
                </div>
              </div>
            </div>
          </header>

          {/* Getting started */}
          {doneCount < checklist.length && (
            <section className="mt-10 rounded-lg border border-line bg-paper p-5">
              <div className="flex items-center justify-between gap-4">
                <div>
                  <h2 className="text-sm font-semibold">Getting started</h2>
                  <p className="mt-0.5 text-sm text-ink-2">
                    Three small steps to a profile people trust.
                  </p>
                </div>
                <span className="text-xs text-ink-3">
                  {doneCount} of {checklist.length}
                </span>
              </div>
              <div className="mt-3 h-1 overflow-hidden rounded-full bg-paper-2">
                <div
                  className="h-full rounded-full bg-brand transition-all"
                  style={{ width: `${(doneCount / checklist.length) * 100}%` }}
                />
              </div>
              <ul className="mt-4 space-y-1">
                {checklist.map((item) => (
                  <li key={item.label}>
                    <button
                      type="button"
                      onClick={item.action}
                      disabled={item.done}
                      className="flex w-full items-center gap-3 rounded-md px-2 py-1.5 text-left text-sm hover:bg-paper-2 disabled:hover:bg-transparent"
                    >
                      <span
                        className={`grid h-4 w-4 place-items-center rounded border ${
                          item.done
                            ? "border-brand bg-brand text-white"
                            : "border-line-2 bg-canvas"
                        }`}
                      >
                        {item.done && <CheckIcon size={11} strokeWidth={3} />}
                      </span>
                      <span
                        className={item.done ? "text-ink-3 line-through" : "text-ink"}
                      >
                        {item.label}
                      </span>
                    </button>
                  </li>
                ))}
              </ul>
            </section>
          )}

          <div className="mt-12 grid gap-12 lg:grid-cols-[minmax(0,1fr)_260px]">
            {/* Main column */}
            <div className="min-w-0 space-y-12">
              <section>
                <h2 className="text-sm font-semibold">Activity</h2>
                <div className="card mt-3 p-5">
                  <ActivityGraph dates={activityDates} />
                </div>
              </section>

              <section id="ledger" className="scroll-mt-16">
                <div className="flex items-end justify-between gap-4">
                  <div>
                    <h2 className="text-sm font-semibold">Proof ledger</h2>
                    <p className="mt-0.5 text-sm text-ink-2">
                      Work you&apos;ve shared as evidence of real skill.
                    </p>
                  </div>
                  <button onClick={openProofForm} className="btn btn-primary btn-sm">
                    <PlusIcon size={14} /> New proof
                  </button>
                </div>

                {proofMessage && !showProofForm && (
                  <p className="mt-3 flex items-center gap-2 text-sm text-ok">
                    <CheckIcon size={14} /> {proofMessage}
                  </p>
                )}

                <div className="card mt-3 divide-y divide-line overflow-hidden">
                  {proofs.length === 0 ? (
                    <div className="px-6 py-12 text-center">
                      <div className="mx-auto grid h-10 w-10 place-items-center rounded-full bg-paper text-ink-3">
                        <LedgerIcon size={18} />
                      </div>
                      <h3 className="mt-4 text-sm font-semibold">
                        Your ledger is empty — for now
                      </h3>
                      <p className="mx-auto mt-1 max-w-sm text-sm leading-6 text-ink-2">
                        Start with one real thing you&apos;ve built, designed,
                        filmed, written or marketed. Small is fine.
                      </p>
                      <button
                        onClick={openProofForm}
                        className="btn btn-secondary btn-sm mt-5"
                      >
                        <PlusIcon size={14} /> Add your first proof
                      </button>
                    </div>
                  ) : (
                    proofs.map((proof) => <ProofCard key={proof.id} proof={proof} />)
                  )}
                </div>
              </section>
            </div>

            {/* Side column */}
            <aside className="space-y-8 text-sm">
              <section>
                <h2 className="eyebrow">Building now</h2>
                <p className="mt-2 leading-6 text-ink">
                  {buildingNow || (
                    <span className="text-ink-3">
                      Tell people what you&apos;re working on.
                    </span>
                  )}
                </p>
              </section>

              <section className="border-t border-line pt-6">
                <h2 className="eyebrow">Story</h2>
                <p className="mt-2 leading-6 whitespace-pre-line text-ink-2">
                  {story || (
                    <span className="text-ink-3">
                      A few honest lines about your direction and ambition.
                    </span>
                  )}
                </p>
              </section>

              <section className="border-t border-line pt-6">
                <div className="flex items-center justify-between">
                  <h2 className="eyebrow">Skills</h2>
                  <span className="text-xs text-ink-3">{skills.length}</span>
                </div>

                <div className="mt-3 flex flex-wrap gap-1.5">
                  {skills.length === 0 ? (
                    <p className="text-ink-3">No skills yet.</p>
                  ) : (
                    skills.map((skill) => (
                      <span
                        key={skill.id}
                        className="rounded-md bg-paper-2 px-2 py-1 text-[13px] text-ink"
                      >
                        {skill.skillName}
                      </span>
                    ))
                  )}
                </div>

                <form onSubmit={handleCustomSkillSubmit} className="mt-3 flex gap-1.5">
                  <input
                    id="skill-input"
                    value={customSkill}
                    onChange={(e) => setCustomSkill(e.target.value)}
                    placeholder="Add a skill…"
                    className="input h-8 min-w-0 flex-1"
                  />
                  <button
                    disabled={savingSkill}
                    className="btn btn-secondary btn-sm"
                    aria-label="Add skill"
                  >
                    <PlusIcon size={14} />
                  </button>
                </form>

                {skillMessage && (
                  <p className="mt-2 text-xs text-ink-3">{skillMessage}</p>
                )}
              </section>
            </aside>
          </div>
        </main>
      </div>

      {/* New proof */}
      <Modal
        open={showProofForm}
        onClose={() => setShowProofForm(false)}
        title="New proof"
        description="What did you build, design, shoot, edit or publish? Links beat claims."
        width="max-w-2xl"
      >
        <form onSubmit={handleCreateProof} className="space-y-4">
          <div>
            <label htmlFor="proofTitle" className="label">
              Title
            </label>
            <input
              id="proofTitle"
              value={proofTitle}
              onChange={(e) => setProofTitle(e.target.value)}
              required
              placeholder="e.g. Portfolio website for a photographer"
              className="input"
            />
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="careerCategory" className="label">
                Career family
              </label>
              <select
                id="careerCategory"
                value={careerCategory}
                onChange={(e) => setCareerCategory(e.target.value)}
                className="input"
              >
                <option value="TECH_BUILDER">Tech Builder</option>
                <option value="CREATIVE_DESIGNER">Creative Designer</option>
                <option value="VISUAL_MEDIA_CREATOR">Visual Media Creator</option>
                <option value="CONTENT_DIGITAL_MARKETER">
                  Content & Digital Marketer
                </option>
              </select>
            </div>
            <div>
              <label htmlFor="proofType" className="label">
                Type
              </label>
              <select
                id="proofType"
                value={proofType}
                onChange={(e) => setProofType(e.target.value)}
                className="input"
              >
                <option value="PROJECT">Project</option>
                <option value="CASE_STUDY">Case Study</option>
                <option value="PORTFOLIO_LINK">Portfolio Link</option>
                <option value="CHALLENGE_SUBMISSION">Challenge Submission</option>
                <option value="COLLABORATION_WORK">Collaboration Work</option>
              </select>
            </div>
          </div>

          <div>
            <label htmlFor="proofDescription" className="label">
              Summary
            </label>
            <textarea
              id="proofDescription"
              value={proofDescription}
              onChange={(e) => setProofDescription(e.target.value)}
              required
              rows={3}
              placeholder="In a few sentences: the problem, what you did, and what changed."
              className="textarea"
            />
          </div>

          <details className="group rounded-md border border-line">
            <summary className="flex cursor-pointer list-none items-center justify-between px-3 py-2 text-sm font-medium">
              Tell the full story
              <span className="text-xs font-normal text-ink-3 group-open:hidden">
                Challenge · Process · Outcome (optional)
              </span>
            </summary>
            <div className="space-y-4 border-t border-line p-3">
              <div>
                <label htmlFor="challenge" className="label">
                  Challenge
                </label>
                <textarea
                  id="challenge"
                  value={challenge}
                  onChange={(e) => setChallenge(e.target.value)}
                  rows={2}
                  placeholder="What problem, need or creative goal were you solving?"
                  className="textarea"
                />
              </div>
              <div>
                <label htmlFor="process" className="label">
                  Process
                </label>
                <textarea
                  id="process"
                  value={process}
                  onChange={(e) => setProcess(e.target.value)}
                  rows={3}
                  placeholder="How did you approach it? What decisions did you make?"
                  className="textarea"
                />
              </div>
              <div>
                <label htmlFor="outcome" className="label">
                  Outcome
                </label>
                <textarea
                  id="outcome"
                  value={outcome}
                  onChange={(e) => setOutcome(e.target.value)}
                  rows={2}
                  placeholder="What shipped, improved or got delivered?"
                  className="textarea"
                />
              </div>
            </div>
          </details>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="proofLink" className="label">
                Link
              </label>
              <input
                id="proofLink"
                value={proofLink}
                onChange={(e) => setProofLink(e.target.value)}
                placeholder="GitHub, Behance, YouTube, live site…"
                className="input"
              />
            </div>
            <div>
              <label htmlFor="toolsUsed" className="label">
                Tools used
              </label>
              <input
                id="toolsUsed"
                value={toolsUsed}
                onChange={(e) => setToolsUsed(e.target.value)}
                placeholder="Figma, Next.js, Premiere Pro"
                className="input"
              />
              <p className="hint">Separate with commas.</p>
            </div>
          </div>

          {proofMessage && (
            <p className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
              {proofMessage}
            </p>
          )}

          <div className="flex justify-end gap-2 border-t border-line pt-4">
            <button
              type="button"
              onClick={() => setShowProofForm(false)}
              className="btn btn-ghost"
            >
              Cancel
            </button>
            <button disabled={savingProof} className="btn btn-primary">
              {savingProof ? "Submitting…" : "Submit proof"}
            </button>
          </div>
        </form>
      </Modal>

      {/* Edit profile */}
      <Modal
        open={editingProfile}
        onClose={() => setEditingProfile(false)}
        title={profileSaved ? "Edit profile" : "Set up your profile"}
        description="This is what people see first. Keep it human and specific."
      >
        <form onSubmit={handleSaveProfile} className="space-y-4">
          <div>
            <label htmlFor="headline" className="label">
              Headline
            </label>
            <input
              id="headline"
              value={headline}
              onChange={(e) => setHeadline(e.target.value)}
              placeholder="Product designer focused on fintech"
              className="input"
            />
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="location" className="label">
                Location
              </label>
              <input
                id="location"
                value={location}
                onChange={(e) => setLocation(e.target.value)}
                placeholder="Kigali, Rwanda"
                className="input"
              />
            </div>
            <div>
              <label htmlFor="availability" className="label">
                Availability
              </label>
              <input
                id="availability"
                value={availability}
                onChange={(e) => setAvailability(e.target.value)}
                placeholder="Open to collaborate"
                className="input"
              />
            </div>
          </div>

          <div>
            <label htmlFor="buildingNow" className="label">
              What are you building right now?
            </label>
            <textarea
              id="buildingNow"
              value={buildingNow}
              onChange={(e) => setBuildingNow(e.target.value)}
              rows={2}
              placeholder="A booking app for local salons"
              className="textarea"
            />
          </div>

          <div>
            <label htmlFor="story" className="label">
              Your story
            </label>
            <textarea
              id="story"
              value={story}
              onChange={(e) => setStory(e.target.value)}
              rows={4}
              placeholder="Where you started, what you care about, where you're heading."
              className="textarea"
            />
          </div>

          {profileMessage && (
            <p className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
              {profileMessage}
            </p>
          )}

          <div className="flex justify-end gap-2 border-t border-line pt-4">
            <button
              type="button"
              onClick={() => setEditingProfile(false)}
              className="btn btn-ghost"
            >
              {profileSaved ? "Cancel" : "Later"}
            </button>
            <button disabled={savingProfile} className="btn btn-primary">
              {savingProfile ? "Saving…" : "Save profile"}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
