"use client";

import { FormEvent, ReactNode, useState } from "react";
import { useRouter } from "next/navigation";
import { createProofReview } from "../../lib/api";
import ScoreInput from "../ui/ScoreInput";
import { canBuild, useStoredUser } from "../../lib/session";

type ReviewPanelProps = {
  proofId: string;
  ownerId: string;
  reviewerIds: string[];
};

const CRITERIA = [
  { key: "quality", label: "Quality", hint: "Is the finished work good?" },
  { key: "execution", label: "Execution", hint: "Is it well made, technically sound?" },
  { key: "originality", label: "Originality", hint: "Is it their own thinking?" },
] as const;

type Criterion = (typeof CRITERIA)[number]["key"];

function Note({ children }: { children: ReactNode }) {
  return (
    <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
      {children}
    </p>
  );
}

/** Lets Members and Experts give structured feedback on someone else's proof. */
export default function ReviewPanel({ proofId, ownerId, reviewerIds }: ReviewPanelProps) {
  const router = useRouter();
  const user = useStoredUser();
  const [ratings, setRatings] = useState<Record<Criterion, number>>({
    quality: 0,
    execution: 0,
    originality: 0,
  });
  const [strengths, setStrengths] = useState("");
  const [suggestions, setSuggestions] = useState("");
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  if (!user) {
    return (
      <Note>
        <a href="/login" className="link font-medium">
          Log in
        </a>{" "}
        to give feedback on this work.
      </Note>
    );
  }
  if (user.id === ownerId) {
    return (
      <Note>
        This is your proof. Share its link with peers and Experts; their feedback
        will appear here.
      </Note>
    );
  }
  if (!canBuild(user.role)) {
    return <Note>Feedback comes from Members and Experts.</Note>;
  }
  if (reviewerIds.includes(user.id)) {
    return <Note>You&apos;ve reviewed this proof. Thank you for helping someone grow.</Note>;
  }

  const unrated = CRITERIA.find((c) => ratings[c.key] === 0);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (unrated) {
      setMessage(`Rate the ${unrated.label.toLowerCase()} first.`);
      return;
    }

    setSaving(true);
    setMessage("");
    try {
      await createProofReview(proofId, {
        ...ratings,
        strengths,
        suggestions: suggestions || undefined,
      });
      router.refresh();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not submit your review");
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="rounded-lg border border-line p-5">
      <h3 className="text-sm font-semibold">Give feedback</h3>
      <p className="mt-0.5 text-sm text-ink-2">
        Honest, specific and kind. Your review shapes how much this work is trusted.
      </p>

      <div className="mt-5 space-y-4">
        {CRITERIA.map(({ key, label, hint }) => (
          <ScoreInput
            key={key}
            label={label}
            hint={hint}
            value={ratings[key]}
            onChange={(value) => setRatings((r) => ({ ...r, [key]: value }))}
          />
        ))}
      </div>

      <div className="mt-5">
        <label htmlFor="strengths" className="label">
          What works
        </label>
        <textarea
          id="strengths"
          value={strengths}
          onChange={(e) => setStrengths(e.target.value)}
          required
          minLength={20}
          rows={3}
          placeholder="The clearest part of this work is…"
          className="textarea"
        />
      </div>

      <div className="mt-4">
        <label htmlFor="suggestions" className="label">
          What to improve <span className="font-normal text-ink-3">(optional)</span>
        </label>
        <textarea
          id="suggestions"
          value={suggestions}
          onChange={(e) => setSuggestions(e.target.value)}
          rows={3}
          placeholder="Next time, try…"
          className="textarea"
        />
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
          {saving ? "Submitting…" : "Submit review"}
        </button>
      </div>
    </form>
  );
}
