"use client";

import Link from "next/link";
import { FormEvent, ReactNode, useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Logo from "../ui/Logo";
import { ArrowLeftIcon, ArrowRightIcon, CheckIcon, PlusIcon } from "../ui/Icons";
import ProfilePreview from "./ProfilePreview";
import {
  addBuilderSkill,
  getBuilderSkills,
  getChallenges,
  getLearningSessions,
  getOpportunities,
  getProjects,
  getTrust,
  getUserProfile,
  removeSkill,
  saveUserProfile,
} from "../../lib/api";
import { firstName } from "../../lib/format";
import {
  AVAILABILITY,
  FIELDS,
  SKILLS_BY_FIELD,
  bestOpening,
  goalsFor,
  headlineDrafts,
  organizationMove,
  type Choice,
  type FirstMove,
} from "../../lib/onboarding";
import { ROLE_LABELS } from "../../lib/roles";
import { canBuild, useStoredUser } from "../../lib/session";
import { suggestFor } from "../../lib/suggest";

type Step = "hello" | "field" | "skills" | "intro" | "goal" | "start";

const BUILDER_STEPS: Step[] = ["hello", "field", "skills", "intro", "goal", "start"];
const OTHER_STEPS: Step[] = ["hello", "intro", "goal", "start"];
const MAX_SKILLS = 12;

type SavedSkill = { id: string; skillName: string };

/** Progress as a row of Imigongo diamonds: filled when answered. */
function Diamonds({ done, total }: { done: number; total: number }) {
  return (
    <div role="img" aria-label={`Step ${done + 1} of ${total}`} className="flex items-center gap-1.5">
      {Array.from({ length: total }, (_, i) => (
        <span
          key={i}
          className={`h-2 w-2 rotate-45 border transition-colors ${
            i < done ? "border-clay bg-clay" : i === done ? "border-clay" : "border-line-2"
          }`}
        />
      ))}
    </div>
  );
}

function Cards({
  options,
  value,
  onPick,
}: {
  options: Choice[];
  value: string;
  onPick: (value: string) => void;
}) {
  return (
    <div className="mt-8 grid gap-2">
      {options.map((option) => (
        <button
          key={option.value}
          type="button"
          aria-pressed={value === option.value}
          onClick={() => onPick(option.value)}
          className={`flex items-center justify-between gap-4 rounded-lg border px-4 py-3.5 text-left transition-colors ${
            value === option.value ? "border-brand bg-brand-soft" : "border-line hover:border-line-2 hover:bg-paper"
          }`}
        >
          <span>
            <span className="block font-medium">{option.label}</span>
            <span className="block text-sm text-ink-2">{option.detail}</span>
          </span>
          {value === option.value && <CheckIcon size={16} className="shrink-0 text-brand-ink" />}
        </button>
      ))}
    </div>
  );
}

function Question({ title, note, children }: { title: ReactNode; note?: ReactNode; children?: ReactNode }) {
  const heading = useRef<HTMLHeadingElement>(null);
  // Screen readers and keyboards land on the new question.
  useEffect(() => heading.current?.focus({ preventScroll: true }), []);

  return (
    <div className="welcome-step">
      <h1 ref={heading} tabIndex={-1} className="text-3xl leading-tight font-semibold tracking-tight outline-none md:text-4xl">
        {title}
      </h1>
      {note && <p className="mt-3 leading-7 text-ink-2">{note}</p>}
      {children}
    </div>
  );
}

/** A short guided first run: one question at a time, with the profile filling in alongside. */
export default function WelcomeFlow() {
  const router = useRouter();
  const user = useStoredUser();
  const userId = user?.id;
  const builder = user ? canBuild(user.role) : true;
  const steps = builder ? BUILDER_STEPS : OTHER_STEPS;

  const [ready, setReady] = useState(false);
  const [step, setStep] = useState<Step>("hello");
  const [field, setField] = useState("");
  const [skills, setSkills] = useState<string[]>([]);
  const [saved, setSaved] = useState<SavedSkill[]>([]);
  const [customSkill, setCustomSkill] = useState("");
  const [headline, setHeadline] = useState("");
  const [location, setLocation] = useState("");
  const [availability, setAvailability] = useState("");
  const [goal, setGoal] = useState("");
  const [extras, setExtras] = useState({ buildingNow: "", story: "" });
  const [move, setMove] = useState<FirstMove | null>(null);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  // Pick up where they left off, and never make someone sit through this twice.
  useEffect(() => {
    if (!localStorage.getItem("gummi_token")) {
      router.push("/login");
      return;
    }
    if (!userId) return;
    Promise.all([
      getUserProfile(userId).catch(() => null),
      getBuilderSkills(userId).catch((): SavedSkill[] => []),
    ]).then(([profile, existing]) => {
      if (profile?.onboardedAt) {
        router.push("/home");
        return;
      }
      setField(profile?.careerCategory || "");
      setHeadline(profile?.headline || "");
      setLocation(profile?.location || "");
      setAvailability(profile?.availability || "");
      setGoal(profile?.goal || "");
      setExtras({ buildingNow: profile?.buildingNow || "", story: profile?.story || "" });
      setSaved(existing);
      setSkills(existing.map((skill: SavedSkill) => skill.skillName));

      const started = profile?.careerCategory || profile?.headline || existing.length > 0;
      if (started) {
        const needsField = builder && !profile?.careerCategory;
        const needsSkills = builder && existing.length === 0;
        setStep(needsField ? "field" : needsSkills ? "skills" : !profile?.headline ? "intro" : "goal");
      }
      setReady(true);
    });
  }, [userId, builder, router]);

  if (!user || !ready) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-canvas text-sm text-ink-3">
        Getting things ready…
      </main>
    );
  }

  // People go by their first name; an organization goes by its whole name.
  const name = (builder ? firstName(user.fullName) : user.fullName) || "there";
  const questions: Step[] = steps.filter((s) => s !== "hello" && s !== "start");
  const answered = step === "start" ? questions.length : Math.max(questions.indexOf(step), 0);
  const index = steps.indexOf(step);

  function saveProfile(onboarded = false, chosenGoal = goal) {
    return saveUserProfile({
      userId: user!.id,
      headline: headline.trim(),
      location: location.trim(),
      availability,
      ...extras,
      careerCategory: field || undefined,
      goal: chosenGoal || undefined,
      onboarded,
    });
  }

  async function saveSkills() {
    const added = skills.filter((skill) => !saved.some((s) => s.skillName === skill));
    const removed = saved.filter((s) => !skills.includes(s.skillName));
    const created = await Promise.all(added.map((skillName) => addBuilderSkill({ userId: user!.id, skillName })));
    await Promise.all(removed.map((skill) => removeSkill(skill.id)));
    setSaved([...saved.filter((s) => skills.includes(s.skillName)), ...created]);
  }

  /** The one thing to do first, from what's really open on Gummi right now. */
  async function chooseFirstMove() {
    if (!builder) return organizationMove(goal);
    const [challenges, sessions, projects, opportunities, trust] = await Promise.all([
      getChallenges().catch(() => []),
      getLearningSessions().catch(() => []),
      getProjects("LOOKING_FOR_MEMBERS").catch(() => []),
      getOpportunities().catch(() => []),
      getTrust(user!.id).catch(() => null),
    ]);
    const suggestions = suggestFor(
      { userId: user!.id, skills, fields: field ? [field] : [], trust, doneIds: new Set() },
      { challenges, sessions, projects, opportunities },
      12
    );
    return bestOpening(goal, suggestions);
  }

  async function next(event?: FormEvent) {
    event?.preventDefault();
    setMessage("");
    setSaving(true);
    try {
      if (step === "skills") await saveSkills();
      if (step === "field" || step === "intro") await saveProfile();
      if (step === "goal") {
        await saveProfile(true);
        setMove(await chooseFirstMove());
      }
      setStep(steps[index + 1]);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "That didn't save. Please try again.");
    } finally {
      setSaving(false);
    }
  }

  function toggleSkill(skill: string) {
    setSkills((current) =>
      current.includes(skill)
        ? current.filter((s) => s !== skill)
        : current.length < MAX_SKILLS
          ? [...current, skill]
          : current
    );
  }

  function addCustomSkill(event: FormEvent) {
    event.preventDefault();
    const skill = customSkill.trim();
    if (skill && !skills.some((s) => s.toLowerCase() === skill.toLowerCase()) && skills.length < MAX_SKILLS) {
      setSkills((current) => [...current, skill]);
    }
    setCustomSkill("");
  }

  const canContinue =
    step === "hello" ||
    (step === "field" && Boolean(field)) ||
    (step === "skills" && skills.length > 0) ||
    (step === "intro" && headline.trim().length > 0) ||
    (step === "goal" && Boolean(goal));

  const suggestedSkills = [...(SKILLS_BY_FIELD[field] || []), ...skills.filter((s) => !(SKILLS_BY_FIELD[field] || []).includes(s))];
  const drafts = headlineDrafts(field, skills, location).filter((draft) => draft !== headline);

  return (
    <main className="grid min-h-screen bg-canvas text-ink lg:grid-cols-[minmax(0,1fr)_480px]">
      <section className="flex min-w-0 flex-col px-5 py-5 md:px-10">
        <header className="flex items-center justify-between gap-4">
          <Logo href="/home" />
          {step !== "start" && (
            <Link href="/home" className="text-sm text-ink-3 hover:text-ink">
              Finish later
            </Link>
          )}
        </header>

        <div className="mx-auto flex w-full max-w-lg flex-1 flex-col justify-center py-10">
          {step !== "hello" && step !== "start" && (
            <div className="mb-8">
              <Diamonds done={answered} total={questions.length} />
            </div>
          )}

          {step === "hello" && (
            <Question
              key="hello"
              title={
                <>
                  <span className="font-serif font-normal tracking-normal text-brand-ink italic">Murakaza neza,</span>{" "}
                  {name}.
                </>
              }
              note={
                builder
                  ? "That's “welcome” in Kinyarwanda. Nobody here will ask for your CV. You show what you've made, and people who do the work tell you honestly what they think."
                  : "That's “welcome” in Kinyarwanda. Here, people are known by what they've made, not by who they know. That should make finding them a lot easier."
              }
            >
              <p className="mt-3 leading-7 text-ink-2">
                {builder ? "Four quick questions" : "Two quick questions"}, then you&apos;re in.
              </p>
            </Question>
          )}

          {step === "field" && (
            <Question key="field" title="What kind of work do you do?" note="Pick the closest. You won't be boxed in by it.">
              <Cards options={FIELDS} value={field} onPick={setField} />
            </Question>
          )}

          {step === "skills" && (
            <Question
              key="skills"
              title="What are you good at?"
              note="Choose what you could talk through in a real conversation. Three or four is plenty."
            >
              <div className="mt-8 flex flex-wrap gap-2">
                {suggestedSkills.map((skill) => {
                  const on = skills.includes(skill);
                  return (
                    <button
                      key={skill}
                      type="button"
                      aria-pressed={on}
                      onClick={() => toggleSkill(skill)}
                      className={`rounded-md border px-3 py-1.5 text-sm transition-colors ${
                        on ? "border-brand bg-brand-soft text-brand-ink" : "border-line text-ink-2 hover:border-line-2 hover:text-ink"
                      }`}
                    >
                      {skill}
                    </button>
                  );
                })}
              </div>
              <form onSubmit={addCustomSkill} className="mt-4 flex gap-2">
                <input
                  value={customSkill}
                  onChange={(e) => setCustomSkill(e.target.value)}
                  maxLength={60}
                  aria-label="Add a skill of your own"
                  placeholder="Something else?"
                  className="input h-10 min-w-0 flex-1"
                />
                <button aria-label="Add skill" className="btn btn-secondary h-10">
                  <PlusIcon size={15} />
                </button>
              </form>
            </Question>
          )}

          {step === "intro" && (
            <Question
              key="intro"
              title={builder ? "How would you introduce yourself?" : `Tell people about ${user.fullName}.`}
              note={builder ? "One line, the way you'd say it to someone you've just met." : "One line on what you do, so people know who they're talking to."}
            >
              <form id="intro" onSubmit={next} className="mt-8 space-y-5">
                <div>
                  <label htmlFor="location" className="label">
                    Where are you based?{" "}
                    <span className="font-normal text-ink-3">(optional)</span>
                  </label>
                  <input
                    id="location"
                    value={location}
                    onChange={(e) => setLocation(e.target.value)}
                    maxLength={120}
                    autoComplete="address-level2"
                    placeholder="Kigali, Rwanda"
                    className="input h-10"
                  />
                </div>

                <div>
                  <label htmlFor="headline" className="label">
                    {builder ? "Your one line" : "What you do"}
                  </label>
                  <input
                    id="headline"
                    value={headline}
                    onChange={(e) => setHeadline(e.target.value)}
                    maxLength={120}
                    placeholder={builder ? "Designer who makes money apps feel simple" : "We build payment tools for small shops"}
                    className="input h-10"
                  />
                  {builder && drafts.length > 0 && (
                    <div className="mt-2.5">
                      <p className="text-xs text-ink-3">Stuck? Start from one of these and make it yours:</p>
                      <div className="mt-1.5 flex flex-wrap gap-1.5">
                        {drafts.map((draft) => (
                          <button
                            key={draft}
                            type="button"
                            onClick={() => setHeadline(draft)}
                            className="rounded-md bg-paper-2 px-2 py-1 text-left text-xs text-ink-2 hover:text-ink"
                          >
                            {draft}
                          </button>
                        ))}
                      </div>
                    </div>
                  )}
                </div>

                {builder && (
                  <fieldset>
                    <legend className="label">
                      Right now you&apos;re… <span className="font-normal text-ink-3">(optional)</span>
                    </legend>
                    <div className="flex flex-wrap gap-2">
                      {AVAILABILITY.map((option) => (
                        <button
                          key={option}
                          type="button"
                          aria-pressed={availability === option}
                          onClick={() => setAvailability(availability === option ? "" : option)}
                          className={`rounded-md border px-3 py-1.5 text-sm transition-colors ${
                            availability === option
                              ? "border-brand bg-brand-soft text-brand-ink"
                              : "border-line text-ink-2 hover:border-line-2 hover:text-ink"
                          }`}
                        >
                          {option}
                        </button>
                      ))}
                    </div>
                  </fieldset>
                )}
              </form>
            </Question>
          )}

          {step === "goal" && (
            <Question
              key="goal"
              title={builder ? "What do you want from Gummi right now?" : `What brings ${user.fullName} here?`}
              note="Be honest. It only changes what we point you to first."
            >
              <Cards options={goalsFor(user.role)} value={goal} onPick={setGoal} />
            </Question>
          )}

          {step === "start" && (
            <Question
              key="start"
              title={
                <>
                  You&apos;re in, {name}.{" "}
                  <span className="font-serif font-normal tracking-normal text-brand-ink italic">Here&apos;s a good place to start.</span>
                </>
              }
            >
              <div className="mt-8 rounded-lg border border-line-2 bg-paper p-5">
                {move ? (
                  <>
                    {move.kind && <p className="eyebrow">{move.kind} open now</p>}
                    <p className="mt-1 text-lg font-semibold tracking-tight">{move.title}</p>
                    {move.detail && <p className="mt-0.5 text-sm text-ink-3">{move.detail}</p>}
                    <p className="mt-3 text-sm leading-6 text-ink-2">{move.reason}</p>
                    <Link href={move.href} className="btn btn-primary mt-5 w-full">
                      Take me there <ArrowRightIcon size={15} />
                    </Link>
                  </>
                ) : (
                  <>
                    <p className="text-lg font-semibold tracking-tight">Share something you&apos;ve already made</p>
                    <p className="mt-3 text-sm leading-6 text-ink-2">
                      It doesn&apos;t need to be perfect. One real project says more than a perfect bio.
                    </p>
                    <Link href="/dashboard?new=proof" className="btn btn-primary mt-5 w-full">
                      Add my first proof <ArrowRightIcon size={15} />
                    </Link>
                  </>
                )}
              </div>

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3 text-sm">
                {builder && move ? (
                  <Link href="/dashboard?new=proof" className="link">
                    I already have work to show
                  </Link>
                ) : (
                  <span />
                )}
                <Link href="/home" className="text-ink-3 hover:text-ink">
                  Go to my home
                </Link>
              </div>
            </Question>
          )}

          {message && (
            <p role="alert" className="mt-5 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
              {message}
            </p>
          )}

          {step !== "start" && (
            <div className="mt-10 flex items-center justify-between gap-3">
              {index > 0 ? (
                <button type="button" onClick={() => setStep(steps[index - 1])} className="btn btn-ghost">
                  <ArrowLeftIcon size={15} /> Back
                </button>
              ) : (
                <span />
              )}
              <button
                type={step === "intro" ? "submit" : "button"}
                form={step === "intro" ? "intro" : undefined}
                onClick={step === "intro" ? undefined : () => next()}
                disabled={!canContinue || saving}
                className="btn btn-primary btn-lg"
              >
                {saving ? "Saving…" : step === "hello" ? "Let's go" : "Continue"}
                {!saving && <ArrowRightIcon size={15} />}
              </button>
            </div>
          )}
        </div>
      </section>

      <aside className="relative hidden overflow-hidden border-l border-line bg-paper lg:flex lg:items-center lg:justify-center lg:p-10">
        <svg aria-hidden="true" className="absolute inset-y-0 left-0 h-full w-5 text-clay opacity-30">
          <defs>
            <pattern id="welcome-imigongo" width="20" height="24" patternUnits="userSpaceOnUse">
              <path d="M0 0 L20 12 L0 24" fill="none" stroke="currentColor" strokeWidth="1.5" />
            </pattern>
          </defs>
          <rect width="100%" height="100%" fill="url(#welcome-imigongo)" />
        </svg>
        <ProfilePreview
          name={user.fullName}
          roleLabel={ROLE_LABELS[user.role]}
          headline={headline.trim()}
          location={location.trim()}
          availability={availability}
          skills={skills}
          builder={builder}
        />
      </aside>
    </main>
  );
}
