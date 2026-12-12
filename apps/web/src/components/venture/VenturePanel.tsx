"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import MessageButton from "../messages/MessageButton";
import { ventures, type InterestKind, type Venture, type VenturePrivate } from "../../lib/api";
import { formatDate } from "../../lib/format";
import { ROLE_LABELS, normalizeRole } from "../../lib/roles";
import { useStoredUser } from "../../lib/session";

export const INTEREST_KINDS: { value: InterestKind; label: string }[] = [
  { value: "FUNDING", label: "Funding" },
  { value: "MENTORING", label: "Mentoring" },
  { value: "PARTNERSHIP", label: "A partnership" },
  { value: "HIRING_THEM", label: "Hiring the team for work" },
];

const SUPPORTERS = ["PARTNER", "ORGANIZATION", "EXPERT"];

/** What the viewer can do on a venture depends on who they are to it. */
export default function VenturePanel({ venture }: { venture: Venture }) {
  const user = useStoredUser();
  const userId = user?.id;
  const router = useRouter();
  const [view, setView] = useState<VenturePrivate | null>(null);
  const [message, setMessage] = useState("");

  const load = useCallback(() => {
    if (!userId) return;
    ventures
      .private(venture.id)
      .then(setView)
      .catch(() => setView(null));
  }, [userId, venture.id]);

  useEffect(load, [load]);

  async function run(action: () => Promise<unknown>, refresh = true) {
    setMessage("");
    try {
      await action();
      load();
      if (refresh) router.refresh();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
    }
  }

  if (!user) {
    return (
      <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
        <Link href="/login" className="link font-medium">
          Log in
        </Link>{" "}
        to reach the founders.
      </p>
    );
  }
  if (!view) return null;

  const onTeam = view.founder || view.mine?.status === "ACCEPTED";
  const error = message && (
    <p role="alert" className="mt-3 text-sm text-danger">
      {message}
    </p>
  );

  if (view.mine?.status === "INVITED") {
    return (
      <section className="rounded-lg border border-clay/40 p-5">
        <h3 className="text-sm font-semibold">
          {venture.founderName || "The founder"} asked you to be a founder, as {view.mine.role}
        </h3>
        <p className="mt-2 text-sm text-ink-2">
          Say yes and you&apos;re listed on the venture with your record from the project. Say no and nobody else sees it.
        </p>
        {error}
        <div className="mt-4 flex justify-end gap-2">
          <button type="button" onClick={() => run(() => ventures.answer(venture.id, false))} className="btn btn-ghost btn-sm">
            No thanks
          </button>
          <button type="button" onClick={() => run(() => ventures.answer(venture.id, true))} className="btn btn-primary btn-sm">
            Join as a founder
          </button>
        </div>
      </section>
    );
  }

  return (
    <div className="space-y-6">
      {view.founder && (
        <section className="rounded-lg border border-line p-5">
          <div className="flex items-center justify-between gap-3">
            <h3 className="text-sm font-semibold">You founded this venture</h3>
            <Link href={`/ventures/${venture.id}/edit`} className="btn btn-ghost btn-sm">
              Edit
            </Link>
          </div>
          <InviteFounders ventureId={venture.id} view={view} onChanged={() => run(() => Promise.resolve())} />
          {error}
        </section>
      )}

      {onTeam && <InterestList view={view} />}

      {onTeam && !view.founder && (
        <div className="flex justify-end">
          <button
            type="button"
            onClick={() => {
              if (window.confirm("Leave the founding team? The founder would need to invite you again.")) {
                run(() => ventures.remove(venture.id, userId!));
              }
            }}
            className="btn btn-ghost btn-sm text-danger"
          >
            Leave the founding team
          </button>
        </div>
      )}

      {!onTeam && SUPPORTERS.includes(user.role) && (
        <OfferSupport ventureId={venture.id} existing={view.myInterest ?? null} onSent={load} />
      )}
      {!onTeam && !SUPPORTERS.includes(user.role) && view.mine == null && (
        <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
          Partners, Organizations and Experts can offer this team funding, mentoring or work.
        </p>
      )}
    </div>
  );
}

function InviteFounders({ ventureId, view, onChanged }: { ventureId: string; view: VenturePrivate; onChanged: () => void }) {
  const [userId, setUserId] = useState("");
  const [role, setRole] = useState("Co-founder");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  async function send(event: FormEvent) {
    event.preventDefault();
    if (!userId) return;
    setBusy(true);
    setMessage("");
    try {
      await ventures.invite(ventureId, userId, role);
      setUserId("");
      onChanged();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't send the invite");
    } finally {
      setBusy(false);
    }
  }

  async function takeBack(memberUserId: string) {
    try {
      await ventures.remove(ventureId, memberUserId);
      onChanged();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't take the invite back");
    }
  }

  return (
    <div className="mt-4">
      <p className="text-xs font-medium text-ink-3">Founding team</p>
      <p className="mt-1 text-sm text-ink-2">Ask people who built the project with you. They&apos;re listed once they say yes.</p>
      {view.invited.length > 0 && (
        <ul className="mt-3 divide-y divide-line rounded-md border border-line">
          {view.invited.map((invite) => (
            <li key={invite.id} className="flex items-center gap-3 px-3 py-2.5">
              <Avatar name={invite.name || undefined} size={24} />
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium">{invite.name || "Gummi member"}</p>
                <p className="truncate text-xs text-ink-3">Invited as {invite.role}</p>
              </div>
              <Badge tone="neutral">Waiting</Badge>
              <button type="button" onClick={() => takeBack(invite.userId)} className="btn btn-ghost btn-sm">
                Take back
              </button>
            </li>
          ))}
        </ul>
      )}
      {view.invitable.length > 0 ? (
        <form onSubmit={send} className="mt-3 flex flex-col gap-2 sm:flex-row">
          <select aria-label="Teammate to invite" value={userId} onChange={(e) => setUserId(e.target.value)} className="input min-w-0 flex-1">
            <option value="">Choose a teammate…</option>
            {view.invitable.map((m) => (
              <option key={m.userId} value={m.userId}>
                {m.name || "Gummi member"} ({m.teamRole})
              </option>
            ))}
          </select>
          <input
            aria-label="Their role"
            value={role}
            onChange={(e) => setRole(e.target.value)}
            required
            maxLength={80}
            className="input sm:w-48"
          />
          <button disabled={busy || !userId} className="btn btn-secondary btn-sm sm:self-center">
            Invite
          </button>
        </form>
      ) : (
        view.invited.length === 0 && <p className="mt-3 text-sm text-ink-3">Everyone from the project is already on the team or invited.</p>
      )}
      {message && (
        <p role="alert" className="mt-2 text-sm text-danger">
          {message}
        </p>
      )}
    </div>
  );
}

function InterestList({ view }: { view: VenturePrivate }) {
  return (
    <section id="interest" className="scroll-mt-20 rounded-lg border border-line p-5">
      <h3 className="text-sm font-semibold">
        People who reached out{view.interest.length > 0 ? ` · ${view.interest.length}` : ""}
      </h3>
      <p className="mt-1 text-sm text-ink-2">Only your founding team sees these.</p>
      {view.interest.length === 0 ? (
        <p className="mt-3 text-sm text-ink-3">Nobody yet. Partners find ventures by field and by the team&apos;s record.</p>
      ) : (
        <ul className="mt-3 divide-y divide-line rounded-md border border-line">
          {view.interest.map((i) => (
            <li key={i.id} className="px-3 py-3">
              <div className="flex items-start gap-3">
                <Avatar name={i.fromName || undefined} size={28} />
                <div className="min-w-0 flex-1">
                  <p className="text-sm">
                    <Link href={`/profile/${i.fromId}`} className="font-medium hover:underline">
                      {i.fromName || "Gummi member"}
                    </Link>
                    {i.fromRole && <span className="text-ink-3"> · {ROLE_LABELS[normalizeRole(i.fromRole)]}</span>}
                  </p>
                  <p className="text-xs text-ink-3">
                    {INTEREST_KINDS.find((k) => k.value === i.kind)?.label} · {formatDate(i.sentAt)}
                  </p>
                </div>
                <div className="shrink-0">
                  <MessageButton userId={i.fromId} name={i.fromName || "them"} />
                </div>
              </div>
              <p className="mt-2 text-sm whitespace-pre-line text-ink-2 sm:ml-10">{i.note}</p>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function OfferSupport({
  ventureId,
  existing,
  onSent,
}: {
  ventureId: string;
  existing: VenturePrivate["myInterest"] | null;
  onSent: () => void;
}) {
  const [editing, setEditing] = useState(!existing);
  const [kind, setKind] = useState<InterestKind>(existing?.kind ?? "FUNDING");
  const [note, setNote] = useState(existing?.note ?? "");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  async function send(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setMessage("");
    try {
      await ventures.interest(ventureId, kind, note);
      setEditing(false);
      onSent();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't send your note");
    } finally {
      setBusy(false);
    }
  }

  if (!editing && existing) {
    return (
      <section className="rounded-lg border border-line p-5">
        <h3 className="text-sm font-semibold">You reached out</h3>
        <p className="mt-1 text-xs text-ink-3">
          {INTEREST_KINDS.find((k) => k.value === existing.kind)?.label} · {formatDate(existing.sentAt)}
        </p>
        <p className="mt-2 text-sm whitespace-pre-line text-ink-2">{existing.note}</p>
        <p className="mt-2 text-sm text-ink-3">The founders will message you if it&apos;s a fit.</p>
        <button type="button" onClick={() => setEditing(true)} className="btn btn-ghost btn-sm mt-3">
          Change your note
        </button>
      </section>
    );
  }

  return (
    <form onSubmit={send} className="space-y-4 rounded-lg border border-line p-5">
      <div>
        <h3 className="text-sm font-semibold">Offer support</h3>
        <p className="mt-1 text-sm text-ink-2">Only the founding team sees this. They&apos;ll message you if it&apos;s a fit.</p>
      </div>
      <div>
        <label htmlFor="interest-kind" className="label">
          How you&apos;d like to help
        </label>
        <select id="interest-kind" value={kind} onChange={(e) => setKind(e.target.value as InterestKind)} className="input">
          {INTEREST_KINDS.map((k) => (
            <option key={k.value} value={k.value}>
              {k.label}
            </option>
          ))}
        </select>
      </div>
      <div>
        <label htmlFor="interest-note" className="label">
          A note
        </label>
        <textarea
          id="interest-note"
          value={note}
          onChange={(e) => setNote(e.target.value)}
          required
          minLength={20}
          maxLength={1000}
          rows={3}
          placeholder="Who you are, what you'd offer, and what caught your eye."
          className="textarea"
        />
      </div>
      {message && (
        <p role="alert" className="text-sm text-danger">
          {message}
        </p>
      )}
      <div className="flex justify-end gap-2">
        {existing && (
          <button type="button" onClick={() => setEditing(false)} className="btn btn-ghost btn-sm">
            Cancel
          </button>
        )}
        <button disabled={busy} className="btn btn-primary btn-sm">
          {busy ? "Sending…" : existing ? "Update" : "Send to the founders"}
        </button>
      </div>
    </form>
  );
}
