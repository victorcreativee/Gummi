"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Badge from "../ui/Badge";
import { CheckIcon } from "../ui/Icons";
import {
  getUserProofs,
  paths,
  type LearningPath,
  type PathProgress,
  type PathStep,
  type StepProgress,
} from "../../lib/api";
import { sessionFormatLabel } from "../../lib/format";
import { useStoredUser } from "../../lib/session";

const ACTION: Record<PathStep["kind"], string> = {
  CHALLENGE: "Go to the challenge",
  SESSION: "Find a session",
  PROOF: "Post a proof",
  PROFESSIONAL: "Start Gummi's checks",
};

type MyProof = { id: string; title: string };

/**
 * The path's steps, in order. Signed in, each step shows whether it's done and how Gummi knows,
 * and the next one is marked. Following, PROOF steps let you link one of your proofs.
 */
export default function PathSteps({ path, steps }: { path: LearningPath; steps: PathStep[] }) {
  const user = useStoredUser();
  const userId = user?.id;
  const isCreator = userId === path.creatorId;
  const [progress, setProgress] = useState<PathProgress | null>(null);
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    if (!userId || isCreator) return;
    paths
      .progress(path.id)
      .then(setProgress)
      .catch(() => setProgress(null));
  }, [userId, isCreator, path.id]);

  useEffect(load, [load]);

  async function run(action: () => Promise<PathProgress | null>) {
    setBusy(true);
    setMessage("");
    try {
      const result = await action();
      if (result) setProgress(result);
      else load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
    } finally {
      setBusy(false);
    }
  }

  const byId = new Map(progress?.steps.map((s) => [s.step.id, s]) ?? []);
  const following = progress?.following ?? false;

  return (
    <div>
      {isCreator ? (
        <CreatorBar path={path} />
      ) : userId && progress ? (
        <div className="flex flex-col gap-3 rounded-lg border border-line p-4 sm:flex-row sm:items-center sm:justify-between">
          <p className="text-sm text-ink-2">
            {following ? (
              progress.done === steps.length ? (
                <span className="font-medium text-ink">You&apos;ve finished this path.</span>
              ) : (
                <>
                  <span className="font-medium text-ink tabular-nums">
                    {progress.done} of {steps.length}
                  </span>{" "}
                  steps done. Gummi checks your progress from what you actually do.
                </>
              )
            ) : progress.done > 0 ? (
              <>You&apos;ve already done {progress.done} of these steps. Follow the path to keep going.</>
            ) : (
              "Follow this path and Gummi will show you the next step as you go."
            )}
          </p>
          {following ? (
            <button
              type="button"
              disabled={busy}
              onClick={() => run(async () => (await paths.unfollow(path.id), null))}
              className="btn btn-ghost btn-sm shrink-0"
            >
              Stop following
            </button>
          ) : (
            path.published && (
              <button type="button" disabled={busy} onClick={() => run(() => paths.follow(path.id))} className="btn btn-primary btn-sm shrink-0">
                Follow this path
              </button>
            )
          )}
        </div>
      ) : !userId ? (
        <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
          <Link href="/login" className="link font-medium">
            Log in
          </Link>{" "}
          to follow this path and see your progress.
        </p>
      ) : null}

      {message && (
        <p role="alert" className="mt-3 text-sm text-danger">
          {message}
        </p>
      )}

      <ol className="mt-6">
        {steps.map((step, index) => {
          const state = byId.get(step.id);
          const next = following && progress?.nextStepId === step.id;
          return (
            <li key={step.id} className="relative flex gap-4 pb-8 last:pb-0">
              {index < steps.length - 1 && (
                <span aria-hidden className="absolute top-8 bottom-0 left-[13px] w-px bg-line" />
              )}
              <span
                className={`relative flex h-7 w-7 shrink-0 items-center justify-center rounded-full border text-xs font-semibold tabular-nums ${
                  state?.done
                    ? "border-ok bg-ok text-white"
                    : next
                      ? "border-clay text-clay"
                      : "border-line text-ink-3"
                }`}
              >
                {state?.done ? <CheckIcon size={14} /> : index + 1}
                {state?.done && <span className="sr-only">Done</span>}
              </span>
              <div className={`min-w-0 flex-1 ${next ? "rounded-lg border border-clay/40 p-4 -mt-1" : ""}`}>
                <p className="flex flex-wrap items-center gap-2">
                  <span className="font-medium">{step.title}</span>
                  {next && <Badge tone="warn">Next</Badge>}
                </p>
                <p className="mt-0.5 text-xs text-ink-3">{describe(step)}</p>
                {step.detail && <p className="mt-2 text-sm whitespace-pre-line text-ink-2">{step.detail}</p>}
                {state?.done && state.evidence && (
                  <p className="mt-2 text-sm text-ok">
                    {state.link ? (
                      <Link href={state.link} className="hover:underline">
                        {state.evidence}
                      </Link>
                    ) : (
                      state.evidence
                    )}
                  </p>
                )}
                {next && state && !state.done && state.link && step.kind !== "PROOF" && (
                  <Link href={state.link} className="btn btn-secondary btn-sm mt-3">
                    {ACTION[step.kind]}
                  </Link>
                )}
                {following && step.kind === "PROOF" && state && (
                  <LinkProof path={path} step={step} state={state} userId={userId!} onLinked={setProgress} />
                )}
              </div>
            </li>
          );
        })}
      </ol>
    </div>
  );
}

function describe(step: PathStep) {
  switch (step.kind) {
    case "CHALLENGE":
      return "Enter the challenge";
    case "SESSION":
      return `Attend a ${sessionFormatLabel(step.format).toLowerCase()} in this field`;
    case "PROOF":
      return "Build it and post it as proof";
    case "PROFESSIONAL":
      return "Pass Gummi's checks in this field";
  }
}

function LinkProof({
  path,
  step,
  state,
  userId,
  onLinked,
}: {
  path: LearningPath;
  step: PathStep;
  state: StepProgress;
  userId: string;
  onLinked: (progress: PathProgress) => void;
}) {
  const [open, setOpen] = useState(false);
  const [mine, setMine] = useState<MyProof[] | null>(null);
  const [chosen, setChosen] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!open || mine) return;
    getUserProofs(userId)
      .then((proofs: MyProof[]) => setMine(proofs))
      .catch(() => setMine([]));
  }, [open, mine, userId]);

  async function link() {
    if (!chosen) return;
    setBusy(true);
    setMessage("");
    try {
      onLinked(await paths.linkProof(path.id, step.id, chosen));
      setOpen(false);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't link the proof");
    } finally {
      setBusy(false);
    }
  }

  if (!open) {
    return (
      <div className="mt-3 flex flex-wrap gap-2">
        {!state.done && (
          <Link href="/proofs/new" className="btn btn-secondary btn-sm">
            Post a proof
          </Link>
        )}
        <button type="button" onClick={() => setOpen(true)} className="btn btn-ghost btn-sm">
          {state.done ? "Change the proof" : "Link a proof you've posted"}
        </button>
      </div>
    );
  }

  return (
    <div className="mt-3 flex flex-col gap-2 sm:flex-row">
      <select
        aria-label="Your proof for this step"
        value={chosen}
        onChange={(e) => setChosen(e.target.value)}
        className="input min-w-0 flex-1"
      >
        <option value="">{mine === null ? "Loading your proofs…" : mine.length === 0 ? "You haven't posted any proof yet" : "Choose one of your proofs…"}</option>
        {mine?.map((p) => (
          <option key={p.id} value={p.id}>
            {p.title}
          </option>
        ))}
      </select>
      <div className="flex gap-2">
        <button type="button" disabled={busy || !chosen} onClick={link} className="btn btn-primary btn-sm">
          Link
        </button>
        <button type="button" onClick={() => setOpen(false)} className="btn btn-ghost btn-sm">
          Cancel
        </button>
      </div>
      {message && (
        <p role="alert" className="text-sm text-danger">
          {message}
        </p>
      )}
    </div>
  );
}

function CreatorBar({ path }: { path: LearningPath }) {
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  async function toggle() {
    setBusy(true);
    setMessage("");
    try {
      await paths.publish(path.id, !path.published);
      router.refresh();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't change the path");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="rounded-lg border border-line p-4">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <p className="text-sm text-ink-2">
          {path.published
            ? `You made this path. ${path.followerCount === 1 ? "1 person follows" : `${path.followerCount} people follow`} it.`
            : "This path is a draft. It isn't listed, and nobody can follow it, until you publish it."}
        </p>
        <div className="flex shrink-0 gap-2">
          <Link href={`/learn/paths/${path.id}/edit`} className="btn btn-ghost btn-sm">
            Edit
          </Link>
          <button type="button" disabled={busy} onClick={toggle} className={`btn btn-sm ${path.published ? "btn-ghost" : "btn-primary"}`}>
            {path.published ? "Unpublish" : "Publish"}
          </button>
        </div>
      </div>
      {message && (
        <p role="alert" className="mt-2 text-sm text-danger">
          {message}
        </p>
      )}
    </div>
  );
}
