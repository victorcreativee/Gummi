"use client";

import { FormEvent, ReactNode, useState } from "react";
import { useRouter } from "next/navigation";
import { createProof } from "../../lib/api";
import { canBuild, useStoredUser } from "../../lib/session";

type SubmitWorkPanelProps = {
  challengeId: string;
  careerCategory: string;
  creatorId: string;
  open: boolean;
  submitterIds: string[];
};

function Note({ children }: { children: ReactNode }) {
  return (
    <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
      {children}
    </p>
  );
}

/** A challenge submission is a proof of work, tied back to the challenge. */
export default function SubmitWorkPanel({
  challengeId,
  careerCategory,
  creatorId,
  open,
  submitterIds,
}: SubmitWorkPanelProps) {
  const router = useRouter();
  const user = useStoredUser();
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [process, setProcess] = useState("");
  const [outcome, setOutcome] = useState("");
  const [proofLink, setProofLink] = useState("");
  const [toolsUsed, setToolsUsed] = useState("");
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  if (!open) {
    return <Note>This challenge has closed. Submissions are still open for review.</Note>;
  }
  if (!user) {
    return (
      <Note>
        <a href="/login" className="link font-medium">
          Log in
        </a>{" "}
        to take on this challenge.
      </Note>
    );
  }
  if (user.id === creatorId) {
    return <Note>You set this challenge. Submissions will appear above as they arrive.</Note>;
  }
  if (!canBuild(user.role)) {
    return <Note>Challenges are taken on by Members and Experts.</Note>;
  }
  if (submitterIds.includes(user.id)) {
    return <Note>You&apos;ve submitted to this challenge. Your work is listed above.</Note>;
  }

  const userId = user.id;

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    try {
      const proof = await createProof({
        userId,
        challengeId,
        careerCategory,
        proofType: "CHALLENGE_SUBMISSION",
        title,
        description,
        process: process || undefined,
        outcome: outcome || undefined,
        proofLink,
        toolsUsed: toolsUsed || undefined,
      });
      router.push(`/proofs/${proof.id}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not submit your work");
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="rounded-lg border border-line p-5">
      <h3 className="text-sm font-semibold">Submit your work</h3>
      <p className="mt-0.5 text-sm text-ink-2">
        It becomes a proof on your journey. One submission per person, so make it count.
      </p>

      <div className="mt-5 space-y-4">
        <div>
          <label htmlFor="sub-title" className="label">
            Title
          </label>
          <input
            id="sub-title"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            required
            maxLength={160}
            className="input"
          />
        </div>
        <div>
          <label htmlFor="sub-link" className="label">
            Link to the work
          </label>
          <input
            id="sub-link"
            type="url"
            value={proofLink}
            onChange={(e) => setProofLink(e.target.value)}
            required
            placeholder="https://"
            className="input"
          />
        </div>
        <div>
          <label htmlFor="sub-summary" className="label">
            Summary
          </label>
          <textarea
            id="sub-summary"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            required
            maxLength={1200}
            rows={3}
            placeholder="What you made and the main decisions behind it."
            className="textarea"
          />
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="sub-process" className="label">
              Process <span className="font-normal text-ink-3">(optional)</span>
            </label>
            <textarea
              id="sub-process"
              value={process}
              onChange={(e) => setProcess(e.target.value)}
              maxLength={1600}
              rows={3}
              className="textarea"
            />
          </div>
          <div>
            <label htmlFor="sub-outcome" className="label">
              Outcome <span className="font-normal text-ink-3">(optional)</span>
            </label>
            <textarea
              id="sub-outcome"
              value={outcome}
              onChange={(e) => setOutcome(e.target.value)}
              maxLength={1200}
              rows={3}
              className="textarea"
            />
          </div>
        </div>
        <div>
          <label htmlFor="sub-tools" className="label">
            Tools <span className="font-normal text-ink-3">(optional, comma separated)</span>
          </label>
          <input
            id="sub-tools"
            value={toolsUsed}
            onChange={(e) => setToolsUsed(e.target.value)}
            maxLength={500}
            placeholder="Figma, React"
            className="input"
          />
        </div>
      </div>

      {message && (
        <p
          role="alert"
          className="mt-4 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
        >
          {message}
        </p>
      )}

      <div className="mt-5 flex justify-end">
        <button disabled={saving} className="btn btn-primary btn-sm">
          {saving ? "Submitting…" : "Submit work"}
        </button>
      </div>
    </form>
  );
}
