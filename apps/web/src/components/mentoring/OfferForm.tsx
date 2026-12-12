"use client";

import { FormEvent, useState } from "react";
import { mentoring, type MentorCard } from "../../lib/api";
import { categoryLabel } from "../../lib/format";

/** An Expert or Professional's offer to mentor in one field: what they help with and how many at once. */
export default function OfferForm({
  careers,
  existing,
  onSaved,
  onCancel,
}: {
  careers: string[];
  existing?: MentorCard;
  onSaved: () => void;
  onCancel?: () => void;
}) {
  const [career, setCareer] = useState(existing?.offer.career ?? careers[0] ?? "");
  const [about, setAbout] = useState(existing?.offer.about ?? "");
  const [spots, setSpots] = useState(existing?.offer.spots ?? 2);
  const [open, setOpen] = useState(existing?.offer.open ?? true);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  async function save(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setMessage("");
    try {
      await mentoring.saveOffer({ career, about, spots, open });
      onSaved();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't save your offer");
    } finally {
      setBusy(false);
    }
  }

  const taken = existing ? existing.offer.spots - existing.spotsLeft : 0;

  return (
    <form onSubmit={save} className="space-y-4 rounded-lg border border-line p-5">
      {existing ? (
        <h3 className="text-sm font-semibold">Mentoring in {categoryLabel(existing.offer.career)}</h3>
      ) : (
        <div>
          <label htmlFor="offer-career" className="label">
            Field
          </label>
          <select id="offer-career" value={career} onChange={(e) => setCareer(e.target.value)} className="input">
            {careers.map((c) => (
              <option key={c} value={c}>
                {categoryLabel(c)}
              </option>
            ))}
          </select>
        </div>
      )}
      <div>
        <label htmlFor="offer-about" className="label">
          What you can help with
        </label>
        <textarea
          id="offer-about"
          value={about}
          onChange={(e) => setAbout(e.target.value)}
          required
          minLength={30}
          maxLength={600}
          rows={4}
          placeholder="What you know well, who you'd like to help, and how you like to work: a call every two weeks, feedback on drafts, introductions."
          className="textarea"
        />
        <p className="hint">{about.trim().length < 30 ? "At least 30 characters." : `${about.trim().length} / 600`}</p>
      </div>
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end">
        <div className="sm:w-48">
          <label htmlFor="offer-spots" className="label">
            People at a time
          </label>
          <select id="offer-spots" value={spots} onChange={(e) => setSpots(Number(e.target.value))} className="input">
            {[1, 2, 3, 4, 5].map((n) => (
              <option key={n} value={n}>
                {n}
              </option>
            ))}
          </select>
        </div>
        <label className="flex items-center gap-2 pb-2 text-sm">
          <input type="checkbox" checked={open} onChange={(e) => setOpen(e.target.checked)} className="h-4 w-4 accent-[var(--clay)]" />
          Taking new people
        </label>
      </div>
      {existing && spots < taken && (
        <p className="text-sm text-ink-3">
          You&apos;re mentoring {taken} people now. Nobody is dropped; you just won&apos;t take anyone new until fewer than {spots} remain.
        </p>
      )}
      {message && (
        <p role="alert" className="text-sm text-danger">
          {message}
        </p>
      )}
      <div className="flex justify-end gap-2">
        {onCancel && (
          <button type="button" onClick={onCancel} className="btn btn-ghost btn-sm">
            Cancel
          </button>
        )}
        <button disabled={busy || !career} className="btn btn-primary btn-sm">
          {busy ? "Saving…" : existing ? "Save" : "Offer to mentor"}
        </button>
      </div>
    </form>
  );
}
