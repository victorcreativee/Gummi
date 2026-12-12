"use client";

import { useCallback, useEffect, useState } from "react";
import { afterSession, type AfterSession as After } from "../../lib/api";
import { formatDate, safeLink } from "../../lib/format";
import { useStoredUser } from "../../lib/session";

/** For the host and the people who had seats: the follow-up, ratings, and the host's view of them. */
export default function AfterSession({ sessionId }: { sessionId: string }) {
  const user = useStoredUser();
  const userId = user?.id;
  const [after, setAfter] = useState<After | null>(null);

  const load = useCallback(() => {
    afterSession
      .view(sessionId)
      .then(setAfter)
      .catch(() => setAfter(null));
  }, [sessionId]);

  useEffect(() => {
    if (userId) load();
  }, [userId, load]);

  if (!after) return null;
  if (!after.host && !after.note && !after.ended) return null;

  return (
    <section className="mt-16 border-t border-line pt-10">
      <h2 className="text-lg font-semibold tracking-tight">
        After the session
      </h2>
      {after.host ? (
        <HostSide after={after} sessionId={sessionId} onChange={setAfter} />
      ) : (
        <AttendeeSide after={after} sessionId={sessionId} onChange={setAfter} />
      )}
    </section>
  );
}

function Note({ note }: { note: NonNullable<After["note"]> }) {
  return (
    <div className="mt-4 rounded-lg border border-line p-4">
      <p className="text-xs text-ink-3">
        Follow-up from the host · {formatDate(note.sentAt)}
        {note.editedAt && " · edited"}
      </p>
      <p className="mt-2 text-sm whitespace-pre-line break-words">
        <Linked text={note.body} />
      </p>
    </div>
  );
}

/** Plain text with any http(s) links made clickable. */
function Linked({ text }: { text: string }) {
  return (
    <>
      {text.split(/(https?:\/\/[^\s]+)/g).map((part, i) => {
        const link = i % 2 === 1 ? safeLink(part) : null;
        return link ? (
          <a
            key={i}
            href={link}
            target="_blank"
            rel="noopener noreferrer nofollow"
            className="link"
          >
            {part}
          </a>
        ) : (
          <span key={i}>{part}</span>
        );
      })}
    </>
  );
}

function AttendeeSide({
  after,
  sessionId,
  onChange,
}: {
  after: After;
  sessionId: string;
  onChange: (a: After) => void;
}) {
  const [rating, setRating] = useState(after.mine?.rating || 0);
  const [comment, setComment] = useState(after.mine?.comment || "");
  const [shared, setShared] = useState(after.mine?.shared || false);
  const [editing, setEditing] = useState(!after.mine);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function save(event: React.FormEvent) {
    event.preventDefault();
    if (!rating) return setError("Pick a rating first.");
    setBusy(true);
    setError("");
    try {
      onChange(
        await afterSession.rate(sessionId, rating, comment.trim(), shared),
      );
      setEditing(false);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't save your rating");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      {after.note ? (
        <Note note={after.note} />
      ) : (
        <p className="mt-1 text-sm text-ink-2">
          The host hasn&apos;t sent a follow-up yet.
        </p>
      )}

      {after.mine && !editing && (
        <p className="mt-6 text-sm text-ink-2">
          You rated it {after.mine.rating} out of 5
          {after.mine.shared
            ? " and shared your comment on the host's record"
            : ""}
          .{" "}
          {after.canRate && (
            <button
              type="button"
              onClick={() => setEditing(true)}
              className="link"
            >
              Change
            </button>
          )}
        </p>
      )}

      {after.canRate && editing && (
        <form onSubmit={save} className="mt-6 max-w-lg space-y-3">
          <fieldset>
            <legend className="text-sm font-medium">How useful was it?</legend>
            <div className="mt-2 flex gap-1.5">
              {[1, 2, 3, 4, 5].map((n) => (
                <button
                  key={n}
                  type="button"
                  aria-pressed={rating === n}
                  onClick={() => setRating(n)}
                  className={`h-9 w-9 rounded-md border text-sm tabular-nums ${rating === n ? "border-ink bg-ink text-canvas" : "border-line hover:bg-paper-2"}`}
                >
                  {n}
                </button>
              ))}
            </div>
            <p className="mt-1 text-xs text-ink-3">
              1 is not useful, 5 is very useful. The host sees ratings without
              names.
            </p>
          </fieldset>
          <label className="block text-sm">
            <span className="text-ink-2">
              What helped, or what would have (optional)
            </span>
            <textarea
              value={comment}
              onChange={(e) => setComment(e.target.value)}
              maxLength={600}
              rows={3}
              className="input mt-1 w-full"
            />
          </label>
          <label className="flex items-start gap-2 text-sm">
            <input
              type="checkbox"
              checked={shared}
              onChange={(e) => setShared(e.target.checked)}
              className="mt-1"
            />
            <span>
              Show my comment on the host&apos;s teaching record, with my first
              name
            </span>
          </label>
          {error && (
            <p role="alert" className="text-sm text-danger">
              {error}
            </p>
          )}
          <button
            type="submit"
            disabled={busy}
            className="btn btn-primary btn-sm"
          >
            {after.mine ? "Save rating" : "Rate this session"}
          </button>
        </form>
      )}
      {!after.canRate && !after.mine && after.ended && (
        <p className="mt-6 text-sm text-ink-3">
          Ratings for this session have closed.
        </p>
      )}
    </div>
  );
}

function HostSide({
  after,
  sessionId,
  onChange,
}: {
  after: After;
  sessionId: string;
  onChange: (a: After) => void;
}) {
  const [body, setBody] = useState(after.note?.body || "");
  const [editing, setEditing] = useState(!after.note);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function send(event: React.FormEvent) {
    event.preventDefault();
    if (!body.trim()) return;
    setBusy(true);
    setError("");
    try {
      onChange(await afterSession.followUp(sessionId, body.trim()));
      setEditing(false);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't send the follow-up");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      {after.note && !editing && (
        <>
          <Note note={after.note} />
          {after.canFollowUp && (
            <button
              type="button"
              onClick={() => setEditing(true)}
              className="btn btn-ghost btn-sm mt-2"
            >
              Edit follow-up
            </button>
          )}
        </>
      )}
      {after.canFollowUp && editing ? (
        <form onSubmit={send} className="mt-4 max-w-2xl space-y-2">
          <label htmlFor="follow-up" className="text-sm text-ink-2">
            {after.note
              ? "Edit your follow-up. People aren't notified again."
              : "Send everyone who had a seat your slides, links or something to try next. They get a notification."}
          </label>
          <textarea
            id="follow-up"
            value={body}
            onChange={(e) => setBody(e.target.value)}
            maxLength={1500}
            rows={4}
            className="input w-full"
            placeholder="Slides: https://… Try animating a bouncing ball with the timing chart."
          />
          {error && (
            <p role="alert" className="text-sm text-danger">
              {error}
            </p>
          )}
          <div className="flex gap-2">
            <button
              type="submit"
              disabled={busy || !body.trim()}
              className="btn btn-primary btn-sm"
            >
              {after.note ? "Save" : "Send follow-up"}
            </button>
            {after.note && (
              <button
                type="button"
                onClick={() => setEditing(false)}
                className="btn btn-ghost btn-sm"
              >
                Cancel
              </button>
            )}
          </div>
        </form>
      ) : (
        !after.note && (
          <p className="mt-1 text-sm text-ink-2">
            You can send a follow-up once the session has started.
          </p>
        )
      )}

      {after.ended && (
        <div className="mt-8">
          <h3 className="text-sm font-semibold">
            What people said{" "}
            {after.average != null && (
              <span className="font-normal text-ink-2 tabular-nums">
                · {after.average.toFixed(1)} from {after.feedback.length}
              </span>
            )}
          </h3>
          {after.feedback.length === 0 ? (
            <p className="mt-1 text-sm text-ink-3">
              No ratings yet. People can rate it for 30 days after it ends.
            </p>
          ) : (
            <ul className="mt-3 space-y-3">
              {after.feedback.map((f, i) => (
                <li key={i} className="border-l-2 border-line pl-3 text-sm">
                  <span className="tabular-nums">{f.rating} out of 5</span>
                  <span className="text-xs text-ink-3">
                    {" "}
                    · {formatDate(f.createdAt)}
                  </span>
                  {f.comment && (
                    <p className="mt-0.5 whitespace-pre-line text-ink-2">
                      {f.comment}
                    </p>
                  )}
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  );
}
