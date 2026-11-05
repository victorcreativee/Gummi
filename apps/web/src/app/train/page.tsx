"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import {
  addSkillQuestion,
  getTrainingView,
  labelEvaluation,
  retireSkillQuestion,
  trainEvaluator,
  type TrainingView,
  type TrainingWork,
} from "../../lib/api";
import { categoryLabel, formatDate } from "../../lib/format";
import { useStoredUser } from "../../lib/session";

function Part({ label, text }: { label: string; text?: string }) {
  if (!text) return null;
  return (
    <div className="mt-3">
      <p className="text-xs font-medium text-ink-3">{label}</p>
      <p className="mt-0.5 text-sm whitespace-pre-line text-ink-2">{text}</p>
    </div>
  );
}

function Questions({ view, run }: { view: TrainingView; run: (action: () => Promise<TrainingView>) => void }) {
  const [open, setOpen] = useState(false);
  const [prompt, setPrompt] = useState("");
  const [answers, setAnswers] = useState(["", "", "", ""]);

  function add(event: FormEvent) {
    event.preventDefault();
    run(() => addSkillQuestion(prompt, answers));
    setPrompt("");
    setAnswers(["", "", "", ""]);
  }

  return (
    <section className="mt-12 border-t border-line pt-8">
      <h2 className="text-lg font-semibold tracking-tight">
        Test questions <span className="font-normal text-ink-3 tabular-nums">{view.questions.length}</span>
      </h2>
      <p className="mt-1 text-sm text-ink-2">
        People pass a timed test before becoming Professionals. Write what only someone who does this work would know, and
        keep wrong answers believable and about as long as the right one.
      </p>

      <form onSubmit={add} className="mt-4 space-y-3 rounded-lg border border-line p-5">
        <div>
          <label htmlFor="prompt" className="label">
            Question
          </label>
          <textarea id="prompt" value={prompt} onChange={(e) => setPrompt(e.target.value)} required maxLength={500} rows={2} className="textarea" />
        </div>
        {answers.map((answer, index) => (
          <div key={index}>
            <label htmlFor={`answer-${index}`} className="label">
              {index === 0 ? "Correct answer" : `Wrong answer ${index}`}
              {index === 3 && <span className="font-normal text-ink-3"> (optional)</span>}
            </label>
            <input
              id={`answer-${index}`}
              value={answer}
              onChange={(e) => setAnswers((current) => current.map((a, i) => (i === index ? e.target.value : a)))}
              required={index < 3}
              maxLength={300}
              className="input"
            />
          </div>
        ))}
        <div className="flex justify-end">
          <button className="btn btn-primary btn-sm">Add question</button>
        </div>
      </form>

      <button type="button" onClick={() => setOpen((value) => !value)} className="link mt-4 text-sm">
        {open ? "Hide the questions" : "Review the questions"}
      </button>
      {open && (
        <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
          {view.questions.map((question) => (
            <li key={question.id} className="flex items-start justify-between gap-4 px-4 py-3 text-sm">
              <div className="min-w-0">
                <p className="font-medium">{question.prompt}</p>
                <p className="mt-0.5 text-ok">{question.answers[0]}</p>
                <p className="mt-0.5 text-xs text-ink-3">{question.answers.slice(1).join(" · ")}</p>
              </div>
              <button type="button" onClick={() => run(() => retireSkillQuestion(question.id))} className="btn btn-ghost btn-sm shrink-0">
                Retire
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function Work({ work }: { work: TrainingWork }) {
  return (
    <article className="border-t border-line py-4 first:border-t-0 first:pt-0">
      <p className="font-medium">{work.title}</p>
      <Part label="Summary" text={work.description} />
      <Part label="The problem" text={work.challenge} />
      <Part label="Process" text={work.process} />
      <Part label="Outcome" text={work.outcome} />
      <Part label="Tools" text={work.toolsUsed} />
      {work.proofLink && (
        <a href={work.proofLink} target="_blank" rel="noreferrer" className="link mt-3 inline-block text-sm">
          Open the work
        </a>
      )}
    </article>
  );
}

/** Where Experts set the standard for their own career: judge real work, then train on it. */
export default function TrainPage() {
  const user = useStoredUser();
  const expert = user?.role === "EXPERT";
  const [view, setView] = useState<TrainingView | null>(null);
  const [note, setNote] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  useEffect(() => {
    if (!expert) return;
    getTrainingView()
      .then(setView)
      .catch((error) => setMessage(error instanceof Error ? error.message : "Could not load training"));
  }, [expert]);

  function run(action: () => Promise<TrainingView>) {
    setBusy(true);
    setMessage("");
    action()
      .then((next) => {
        setView(next);
        setNote("");
      })
      .catch((error) => setMessage(error instanceof Error ? error.message : "Something went wrong"))
      .finally(() => setBusy(false));
  }

  const item = view?.items[0];
  const left = view ? Math.max(view.labelsNeeded - view.labels, 0) : 0;

  return (
    <WorkspaceShell active="journey" title="Train the evaluator">
      <main className="page-form">
        <h1 className="font-serif text-4xl tracking-tight md:text-5xl">Set the standard.</h1>
        <p className="mt-2 text-ink-2">
          {view ? `You decide what Professional means in ${categoryLabel(view.career)}. ` : ""}
          Judge real work without seeing who made it or what the evaluator said, and write the test
          questions that separate people who do this work from people who only claim to.
        </p>

        {!expert ? (
          <p className="mt-8 text-sm text-ink-2">The evaluator is trained by Experts.</p>
        ) : (
          <>
            {message && (
              <p role="alert" className="mt-6 rounded-md border border-line bg-paper px-3 py-2 text-sm text-ink-2">
                {message}
                {message.includes("profile") && (
                  <>
                    {" "}
                    <Link href="/welcome" className="link">
                      Add it
                    </Link>
                  </>
                )}
              </p>
            )}

            {view && (
              <>
                <section className="mt-8 rounded-lg border border-line p-5">
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <p className="text-sm font-semibold">
                        {view.model
                          ? `Trained standard, version ${view.model.version}`
                          : "Not trained yet: using Gummi's starting rules"}
                      </p>
                      <p className="mt-0.5 text-sm text-ink-2 tabular-nums">
                        {view.labels} {view.labels === 1 ? "decision" : "decisions"} so far: {view.professionalLabels}{" "}
                        Professional, {view.notYetLabels} not yet
                        {view.model &&
                          `. Last trained ${formatDate(view.model.trainedAt)}, ${Math.round(view.model.accuracy * 100)}% accurate.`}
                      </p>
                    </div>
                    <button
                      type="button"
                      disabled={busy || !view.readyToTrain}
                      onClick={() => run(trainEvaluator)}
                      className="btn btn-primary btn-sm"
                    >
                      Train the model
                    </button>
                  </div>
                  {!view.readyToTrain && (
                    <p className="mt-3 border-t border-line pt-3 text-xs text-ink-3">
                      Training opens at {view.labelsNeeded} decisions with at least {view.eachKindNeeded} of each
                      {left > 0 ? `: ${left} to go.` : "."}
                    </p>
                  )}
                  {view.message && <p className="mt-3 border-t border-line pt-3 text-sm text-ink-2">{view.message}</p>}
                </section>

                {item ? (
                  <section className="mt-8">
                    <h2 className="text-lg font-semibold tracking-tight">Is this Professional work?</h2>
                    <div className="mt-3 rounded-lg border border-line p-5">
                      {item.work.map((work) => (
                        <Work key={work.title} work={work} />
                      ))}
                    </div>
                    <label htmlFor="note" className="label mt-5">
                      Why <span className="font-normal text-ink-3">(optional)</span>
                    </label>
                    <textarea
                      id="note"
                      value={note}
                      onChange={(e) => setNote(e.target.value)}
                      maxLength={500}
                      rows={2}
                      className="textarea"
                    />
                    <div className="mt-4 flex justify-end gap-2">
                      <button
                        type="button"
                        disabled={busy}
                        onClick={() => run(() => labelEvaluation({ evaluationId: item.evaluationId, decision: "NOT_YET", note }))}
                        className="btn btn-secondary btn-sm"
                      >
                        Not yet
                      </button>
                      <button
                        type="button"
                        disabled={busy}
                        onClick={() => run(() => labelEvaluation({ evaluationId: item.evaluationId, decision: "PROFESSIONAL", note }))}
                        className="btn btn-primary btn-sm"
                      >
                        Professional
                      </button>
                    </div>
                  </section>
                ) : (
                  <div className="mt-8 rounded-lg border border-dashed border-line-2 px-6 py-12 text-center">
                    <p className="font-serif text-2xl tracking-tight">Nothing to judge right now</p>
                    <p className="mt-1 text-sm text-ink-2">New work appears here as Members get evaluated.</p>
                  </div>
                )}

                <Questions view={view} run={run} />
              </>
            )}
          </>
        )}
      </main>
    </WorkspaceShell>
  );
}
