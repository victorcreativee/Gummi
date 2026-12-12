"use client";

import { FormEvent, useState } from "react";
import { reportContent, type ReportReason, type ReportTarget } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

const REASONS: { value: ReportReason; label: string }[] = [
  { value: "FAKE_WORK", label: "The work isn't theirs or isn't real" },
  { value: "COPIED", label: "It's copied from someone else" },
  { value: "ABUSE", label: "It's abusive or unsafe" },
  { value: "SPAM", label: "It's spam or a scam" },
  { value: "OTHER", label: "Something else" },
];

type ReportButtonProps = {
  targetType: ReportTarget;
  targetId: string;
  targetOwnerId?: string;
  targetTitle: string;
  /** For things without a page of their own, like a post: where the admin finds it. */
  targetLink?: string;
  label?: string;
};

/** A quiet way to tell Gummi something isn't right. Never shown on your own things. */
export default function ReportButton({ targetType, targetId, targetOwnerId, targetTitle, targetLink, label = "Report" }: ReportButtonProps) {
  const user = useStoredUser();
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState<ReportReason>("FAKE_WORK");
  const [note, setNote] = useState("");
  const [sent, setSent] = useState(false);
  const [message, setMessage] = useState("");

  if (!user || user.id === targetOwnerId || user.id === targetId) return null;
  if (sent) return <p className="text-xs text-ink-3">Thanks. Gummi will look at it.</p>;

  async function submit(event: FormEvent) {
    event.preventDefault();
    setMessage("");
    try {
      await reportContent({ targetType, targetId, targetOwnerId, targetTitle, targetLink, reason, note: note || undefined });
      setSent(true);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not send your report");
    }
  }

  if (!open) {
    return (
      <button type="button" onClick={() => setOpen(true)} className="text-xs text-ink-3 hover:text-ink hover:underline">
        {label}
      </button>
    );
  }

  return (
    <form onSubmit={submit} className="mt-2 w-full max-w-sm rounded-lg border border-line p-4 text-left">
      <p className="text-sm font-semibold">What&apos;s wrong?</p>
      <div className="mt-2 space-y-1.5">
        {REASONS.map((option) => (
          <label key={option.value} className="flex items-center gap-2 text-sm">
            <input type="radio" name="reason" checked={reason === option.value} onChange={() => setReason(option.value)} />
            {option.label}
          </label>
        ))}
      </div>
      <textarea
        value={note}
        onChange={(e) => setNote(e.target.value)}
        maxLength={1000}
        rows={2}
        placeholder="Anything that helps us check, like where the original is."
        className="textarea mt-3"
      />
      {message && <p role="alert" className="mt-2 text-sm text-danger">{message}</p>}
      <div className="mt-3 flex justify-end gap-2">
        <button type="button" onClick={() => setOpen(false)} className="btn btn-ghost btn-sm">
          Cancel
        </button>
        <button className="btn btn-primary btn-sm">Send report</button>
      </div>
    </form>
  );
}
