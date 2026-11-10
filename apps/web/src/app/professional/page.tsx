"use client";

import Link from "next/link";
import { ReactNode, useCallback, useEffect, useRef, useState } from "react";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import Badge from "../../components/ui/Badge";
import Requirement from "../../components/ui/Requirement";
import { forgetProfessionalCareers } from "../../lib/access";
import {
  checkOwnership,
  claimExpert,
  getExpertPath,
  getProfessionalStanding,
  requestProfessionalEvaluation,
  startOwnershipCheck,
  startSkillTest,
  submitSkillTest,
  type ExpertPath,
  type ProfessionalCareer,
  type ProfessionalStanding,
  type SkillTest,
} from "../../lib/api";
import { categoryLabel, formatDate } from "../../lib/format";
import { canBuild, useStoredUser } from "../../lib/session";

const POLL_MS = 3000;

function Feedback({ career }: { career: ProfessionalCareer }) {
  const { reading } = career;
  if (!reading) return null;
  return (
    <div className="mt-3 border-t border-line pt-3 text-sm">
      <p className="text-ink-2">{reading.summary}</p>
      {reading.strengths.length > 0 && (
        <>
          <p className="mt-3 text-xs font-medium text-ink-3">What your work shows</p>
          <ul className="mt-1 list-disc space-y-1 pl-5 text-ink-2">
            {reading.strengths.map((item) => (
              <li key={item}>{item}</li>
            ))}
          </ul>
        </>
      )}
      {!career.professional && reading.gaps.length > 0 && (
        <>
          <p className="mt-3 text-xs font-medium text-ink-3">What&apos;s missing</p>
          <ul className="mt-1 list-disc space-y-1 pl-5 text-ink-2">
            {reading.gaps.map((item) => (
              <li key={item}>{item}</li>
            ))}
          </ul>
        </>
      )}
      {!career.professional && reading.nextStep && (
        <p className="mt-3">
          <span className="font-medium">Next: </span>
          <span className="text-ink-2">{reading.nextStep}</span>
        </p>
      )}
    </div>
  );
}

function Clock({ deadline, onEnd }: { deadline: string; onEnd: () => void }) {
  const [left, setLeft] = useState(() => new Date(deadline).getTime() - Date.now());
  useEffect(() => {
    const timer = setInterval(() => {
      const next = new Date(deadline).getTime() - Date.now();
      setLeft(next);
      if (next <= 0) {
        clearInterval(timer);
        onEnd();
      }
    }, 1000);
    return () => clearInterval(timer);
  }, [deadline, onEnd]);
  const seconds = Math.max(Math.floor(left / 1000), 0);
  return (
    <span className={`text-sm font-medium tabular-nums ${seconds < 60 ? "text-danger" : ""}`}>
      {Math.floor(seconds / 60)}:{String(seconds % 60).padStart(2, "0")}
    </span>
  );
}

function SkillTestPanel({ test, onSubmit }: { test: SkillTest; onSubmit: (answers: Record<string, number>) => void }) {
  const [answers, setAnswers] = useState<Record<string, number>>({});
  const done = Object.keys(answers).length;
  const send = useRef(onSubmit);
  const latest = useRef(answers);
  useEffect(() => {
    send.current = onSubmit;
    latest.current = answers;
  });
  const timeUp = useCallback(() => send.current(latest.current), []);

  return (
    <div className="mt-4 border-t border-line pt-4">
      <div className="sticky top-12 z-10 flex items-center justify-between gap-3 bg-canvas py-2">
        <p className="text-sm text-ink-2 tabular-nums">
          {done} of {test.questions.length} answered. Pass mark {test.passMark}.
        </p>
        <Clock deadline={test.deadline} onEnd={timeUp} />
      </div>
      <ol className="mt-2 space-y-6">
        {test.questions.map((question, index) => (
          <li key={question.id}>
            <fieldset>
              <legend className="text-sm font-medium">
                {index + 1}. {question.prompt}
              </legend>
              <div className="mt-2 space-y-1.5">
                {question.options.map((option, choice) => (
                  <label
                    key={option}
                    className={`block cursor-pointer rounded-md border px-3 py-2 text-sm ${
                      answers[question.id] === choice ? "border-brand bg-brand-soft" : "border-line hover:bg-paper"
                    }`}
                  >
                    <input
                      type="radio"
                      name={question.id}
                      checked={answers[question.id] === choice}
                      onChange={() => setAnswers((current) => ({ ...current, [question.id]: choice }))}
                      className="sr-only"
                    />
                    {option}
                  </label>
                ))}
              </div>
            </fieldset>
          </li>
        ))}
      </ol>
      <div className="mt-5 flex justify-end">
        <button type="button" onClick={() => onSubmit(answers)} className="btn btn-primary btn-sm">
          Finish the test
        </button>
      </div>
    </div>
  );
}

function Step({ number, title, done, children }: { number: number; title: string; done: boolean; children?: ReactNode }) {
  return (
    <div className="mt-3 border-t border-line pt-3">
      <p className="text-sm font-medium">
        {number}. {title}
        {done && <span className="ml-2 font-normal text-ok">Done</span>}
      </p>
      {!done && children}
    </div>
  );
}

function NextChecks({
  career,
  test,
  act,
  takeTest,
  finishTest,
}: {
  career: ProfessionalCareer;
  test: SkillTest | null;
  act: (action: () => Promise<ProfessionalStanding>) => void;
  takeTest: (career: string) => void;
  finishTest: (career: string, answers: Record<string, number>) => void;
}) {
  const waiting = career.testTryAgainFrom;
  const [choosing, setChoosing] = useState(false);
  const picking = !career.ownershipCode || choosing;
  return (
    <>
      <Step number={1} title="Your write-ups explain real work" done />
      <Step number={2} title="Show the work is yours" done={career.ownershipVerified}>
        {!picking ? (
          <div className="mt-1.5 text-sm text-ink-2">
            <p>
              Add this code to the public page of your work, such as the README or the video description. You can remove it
              afterwards.
            </p>
            <p className="mt-2 inline-block rounded-md bg-paper-2 px-2.5 py-1 font-mono text-sm text-ink select-all">
              {career.ownershipCode}
            </p>
            <p className="mt-2 truncate text-xs text-ink-3">{career.ownershipLink}</p>
            <div className="mt-3 flex flex-wrap gap-2">
              <button type="button" onClick={() => act(() => checkOwnership(career.career))} className="btn btn-primary btn-sm">
                Check my page
              </button>
              {career.work.length > 1 && (
                <button type="button" onClick={() => setChoosing(true)} className="btn btn-ghost btn-sm">
                  Use different work
                </button>
              )}
            </div>
          </div>
        ) : (
          <div className="mt-1.5 text-sm text-ink-2">
            <p>Choose a piece of work. We&apos;ll give you a private code to put on it, which only its owner can do.</p>
            <ul className="mt-2 space-y-1.5">
              {career.work.map((work) => (
                <li key={work.id} className="flex items-center justify-between gap-3">
                  <span className="min-w-0 truncate">{work.title}</span>
                  <button
                    type="button"
                    onClick={() => {
                      setChoosing(false);
                      act(() => startOwnershipCheck(career.career, work.id));
                    }}
                    className="btn btn-secondary btn-sm shrink-0"
                  >
                    Use this
                  </button>
                </li>
              ))}
            </ul>
          </div>
        )}
      </Step>
      {career.ownershipVerified && (
        <Step number={3} title="Do the job" done={career.testPassed}>
          {test ? (
            <SkillTestPanel test={test} onSubmit={(answers) => finishTest(career.career, answers)} />
          ) : waiting ? (
            <p className="mt-1.5 text-sm text-ink-2">Not this time. You can take it again from {formatDate(waiting)}.</p>
          ) : (
            <div className="mt-1.5 text-sm text-ink-2">
              <p>8 practical questions in 8 minutes. The clock starts when you begin and can&apos;t be paused.</p>
              <button type="button" onClick={() => takeTest(career.career)} className="btn btn-primary btn-sm mt-3">
                Start the test
              </button>
            </div>
          )}
        </Step>
      )}
    </>
  );
}

function CareerRow({
  career,
  proofsNeeded,
  onEvaluate,
  children,
}: {
  career: ProfessionalCareer;
  proofsNeeded: number;
  onEvaluate: (career: string) => void;
  children: ReactNode;
}) {
  const short = proofsNeeded - career.proofs;
  const running = career.status === "PENDING";
  const waiting = career.tryAgainFrom && new Date(career.tryAgainFrom) > new Date();
  return (
    <li className="px-4 py-4">
      <div className="flex flex-wrap items-center justify-between gap-x-4 gap-y-2">
        <div className="min-w-0">
          <p className="font-medium">{categoryLabel(career.career)}</p>
          <p className="mt-0.5 text-xs text-ink-3 tabular-nums">
            {career.proofs} {career.proofs === 1 ? "piece" : "pieces"} of work shared
          </p>
        </div>
        {career.professional ? (
          <Badge tone="ok" dot>
            Professional
          </Badge>
        ) : career.writeUpPassed ? (
          <Badge tone="brand">In progress</Badge>
        ) : running ? (
          <span className="text-xs text-ink-3">Reading your work…</span>
        ) : short > 0 ? (
          <Link href="/dashboard?new=proof" className="btn btn-secondary btn-sm">
            Share {short} more
          </Link>
        ) : waiting ? (
          <span className="text-xs text-ink-3">Try again from {formatDate(career.tryAgainFrom!)}</span>
        ) : (
          <button
            type="button"
            onClick={() => onEvaluate(career.career)}
            className="btn btn-primary btn-sm"
          >
            {career.status === "READY" ? "Evaluate again" : "Evaluate my work"}
          </button>
        )}
      </div>
      {career.status === "FAILED" && (
        <p className="mt-2 text-xs text-danger">Something went wrong on our side. This didn&apos;t count; try again.</p>
      )}
      {!career.writeUpPassed && <Feedback career={career} />}
      {career.writeUpPassed && !career.professional && children}
    </li>
  );
}

/** The next step up: Expert status is earned by rule, and nobody can hand it out. */
function ExpertPathSection() {
  const [path, setPath] = useState<ExpertPath | null>(null);
  const [message, setMessage] = useState("");

  useEffect(() => {
    getExpertPath().then(setPath).catch(() => setPath(null));
  }, []);

  function claim(career: string) {
    setMessage("");
    claimExpert(career)
      .then(({ token, role }) => {
        localStorage.setItem("gummi_token", token);
        const user = JSON.parse(localStorage.getItem("gummi_user") || "{}");
        localStorage.setItem("gummi_user", JSON.stringify({ ...user, role }));
        window.location.assign("/train");
      })
      .catch((error) => setMessage(error instanceof Error ? error.message : "Could not make you an Expert"));
  }

  if (!path || path.careers.length === 0) return null;

  return (
    <section className="mt-12 border-t border-line pt-8">
      <h2 className="text-lg font-semibold tracking-tight">Become an Expert</h2>
      <p className="mt-1 text-sm text-ink-2">
        Experts teach the evaluator their career&apos;s standard. It&apos;s earned, and nobody can hand it out.
      </p>
      {message && (
        <p role="alert" className="mt-3 text-sm text-danger">
          {message}
        </p>
      )}
      {path.careers.map((career) => (
        <div key={career.career} className="mt-4 rounded-lg border border-line p-5">
          <p className="font-medium">{categoryLabel(career.career)}</p>
          <ul className="mt-3 space-y-2.5">
            {career.requirements.map((requirement) => (
              <Requirement key={requirement.label} label={requirement.label} have={requirement.have} met={requirement.met} />
            ))}
          </ul>
          {career.ready && (
            <button type="button" onClick={() => claim(career.career)} className="btn btn-primary btn-sm mt-4">
              Become an Expert
            </button>
          )}
        </div>
      ))}
    </section>
  );
}

/** The step from free member to Professional, one career at a time. */
export default function ProfessionalPage() {
  const user = useStoredUser();
  const userId = user?.id;
  const [standing, setStanding] = useState<ProfessionalStanding | null>(null);
  const [message, setMessage] = useState("");
  const [test, setTest] = useState<{ career: string; test: SkillTest } | null>(null);
  // Problems with a step show beside that step, not at the top of a long page.
  const [stepError, setStepError] = useState<{ career: string; message: string } | null>(null);

  const load = useCallback(() => {
    getProfessionalStanding()
      .then((next) => {
        if (userId) forgetProfessionalCareers(userId);
        setStanding(next);
      })
      .catch(() => setStanding(null));
  }, [userId]);

  useEffect(() => {
    if (userId) load();
  }, [userId, load]);

  const running = standing?.careers.some((career) => career.status === "PENDING");
  useEffect(() => {
    if (!running) return;
    const timer = setInterval(load, POLL_MS);
    return () => clearInterval(timer);
  }, [running, load]);

  function evaluate(career: string) {
    setMessage("");
    requestProfessionalEvaluation(career)
      .then(setStanding)
      .catch((error) => setMessage(error instanceof Error ? error.message : "Could not start the evaluation"));
  }

  function failed(career: string, error: unknown, fallback: string) {
    setStepError({ career, message: error instanceof Error ? error.message : fallback });
  }

  function act(career: string, action: () => Promise<ProfessionalStanding>) {
    setStepError(null);
    action()
      .then(setStanding)
      .catch((error) => failed(career, error, "Something went wrong"));
  }

  function takeTest(career: string) {
    setStepError(null);
    startSkillTest(career)
      .then((next) => setTest({ career, test: next }))
      .catch((error) => failed(career, error, "Could not start the test"));
  }

  function finishTest(career: string, answers: Record<string, number>) {
    setTest(null);
    act(career, () => submitSkillTest(career, answers));
  }

  const passed = standing?.careers.filter((career) => career.professional).length ?? 0;
  // Careers with work or a result first: that's where someone can act.
  const careers = [...(standing?.careers ?? [])].sort(
    (a, b) => Number(b.professional) - Number(a.professional) || b.proofs - a.proofs
  );

  return (
    <WorkspaceShell active="journey" title="Become a Professional">
      <main className="page">
        <header>
          <h1 className="font-serif text-4xl tracking-tight md:text-5xl">Show us you can do the work.</h1>
          <p className="mt-2 max-w-xl text-ink-2">
            Gummi is free to join. To become a Professional in a career, you pass three checks. Your school,
            your location and who you know don&apos;t count.
          </p>
        </header>

        {!user ? (
          <p className="mt-8 text-sm text-ink-2">
            <Link href="/login" className="link font-medium">
              Log in
            </Link>{" "}
            to get evaluated.
          </p>
        ) : !canBuild(user.role) ? (
          <p className="mt-8 text-sm text-ink-2">Evaluation is for Members.</p>
        ) : (
          <>
            <section className="mt-8 grid gap-6 border-y border-line py-5 text-sm sm:grid-cols-3">
              <div>
                <p className="font-medium">1. Explain your work</p>
                <p className="mt-0.5 text-ink-2">
                  Share at least {standing?.proofsNeeded ?? 2}{" "}pieces in the career: the problem, your decisions and the
                  result, in your own words.
                </p>
              </div>
              <div>
                <p className="font-medium">2. Show it&apos;s yours</p>
                <p className="mt-0.5 text-ink-2">
                  Put a private code on your work&apos;s public page. Only its real owner can.
                </p>
              </div>
              <div>
                <p className="font-medium">3. Do the job</p>
                <p className="mt-0.5 text-ink-2">
                  A timed test of practical questions, set by Experts in your career.
                </p>
              </div>
            </section>
            {message && (
              <p
                role="alert"
                className="mt-6 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
              >
                {message}
              </p>
            )}

            <h2 className="mt-8 text-lg font-semibold tracking-tight">
              Your careers
              {passed > 0 && <span className="ml-2 font-normal text-ink-3 tabular-nums">{passed} passed</span>}
            </h2>
            <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
              {careers.map((career) => (
                <CareerRow
                  key={career.career}
                  career={career}
                  proofsNeeded={standing?.proofsNeeded ?? 2}
                  onEvaluate={evaluate}
                >
                  <NextChecks
                    career={career}
                    test={test?.career === career.career ? test.test : null}
                    act={(action) => act(career.career, action)}
                    takeTest={takeTest}
                    finishTest={finishTest}
                  />
                  {stepError?.career === career.career && (
                    <p role="alert" className="mt-3 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
                      {stepError.message}
                    </p>
                  )}
                </CareerRow>
              ))}
            </ul>

            {user.role === "MEMBER" && passed > 0 && <ExpertPathSection />}
          </>
        )}
      </main>
    </WorkspaceShell>
  );
}
