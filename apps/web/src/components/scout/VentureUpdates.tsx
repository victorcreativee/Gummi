"use client";

import { FormEvent, useEffect, useState } from "react";
import { scout, type VentureUpdate } from "../../lib/api";
import { VENTURE_STAGES, formatDate } from "../../lib/format";
import { useStoredUser } from "../../lib/session";
import { SectionTitle } from "../ui/Detail";

/** The venture's progress, newest first. Founders write here; everyone can read. */
export default function VentureUpdates({
  ventureId,
  founderId,
  initial,
}: {
  ventureId: string;
  founderId: string;
  initial: VentureUpdate[];
}) {
  const user = useStoredUser();
  const [updates, setUpdates] = useState(initial);
  const [team, setTeam] = useState(false);
  const [headline, setHeadline] = useState("");
  const [body, setBody] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!user) return;
    scout
      .status(ventureId)
      .then((s) => setTeam(s.watchers != null))
      .catch(() => setTeam(false));
  }, [ventureId, user]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const saved = await scout.post(ventureId, headline, body);
      setUpdates((list) => [saved, ...list]);
      setHeadline("");
      setBody("");
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't post the update");
    } finally {
      setBusy(false);
    }
  }

  async function remove(id: string) {
    if (!window.confirm("Remove this update?")) return;
    try {
      await scout.remove(ventureId, id);
      setUpdates((list) => list.filter((u) => u.id !== id));
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't remove the update");
    }
  }

  if (!team && updates.length === 0) return null;

  return (
    <section
      id="updates"
      className="mt-12 scroll-mt-24 border-t border-line pt-10"
    >
      <SectionTitle count={updates.length || undefined}>Progress</SectionTitle>
      {team && (
        <form
          onSubmit={submit}
          className="mt-4 rounded-lg border border-line p-4"
        >
          <label htmlFor="update-headline" className="label">
            Post an update
          </label>
          <input
            id="update-headline"
            value={headline}
            onChange={(e) => setHeadline(e.target.value)}
            maxLength={120}
            placeholder="First 100 paying users"
            className="input w-full"
          />
          <textarea
            value={body}
            onChange={(e) => setBody(e.target.value)}
            maxLength={2000}
            rows={3}
            aria-label="What happened"
            placeholder="What happened, what you learned, and what comes next."
            className="textarea mt-2"
          />
          <div className="mt-2 flex flex-wrap items-center gap-2">
            <p className="text-xs text-ink-3">
              Public. People watching hear about it. One a day.
            </p>
            <button
              disabled={busy || !headline.trim() || !body.trim()}
              className="btn btn-primary btn-sm ml-auto"
            >
              Post update
            </button>
          </div>
          {error && <p className="mt-2 text-xs text-danger">{error}</p>}
        </form>
      )}
      {updates.length === 0 ? (
        <p className="mt-4 text-sm text-ink-3">
          No updates yet. The first one tells people the venture is moving.
        </p>
      ) : (
        <ol className="mt-6 space-y-6 border-l border-line pl-5">
          {updates.map((u) => (
            <li key={u.id} className="relative">
              <span
                className="absolute top-1.5 -left-[25px] h-2 w-2 rounded-full bg-ink-3"
                aria-hidden
              />
              <p className="text-xs text-ink-3">
                {formatDate(u.postedAt)} ·{" "}
                {VENTURE_STAGES.find((s) => s.value === u.stage)?.label} ·{" "}
                {u.authorName}
              </p>
              <h3 className="mt-1 text-sm font-semibold">{u.headline}</h3>
              <p className="mt-1 text-sm whitespace-pre-line text-ink-2">
                {u.body}
              </p>
              {user &&
                (user.id === u.authorId || user.id === founderId) && (
                  <button
                    type="button"
                    onClick={() => remove(u.id)}
                    className="mt-1 text-xs text-ink-3 hover:text-ink hover:underline"
                  >
                    Remove
                  </button>
                )}
            </li>
          ))}
        </ol>
      )}
      {!team && error && <p className="mt-2 text-xs text-danger">{error}</p>}
    </section>
  );
}
