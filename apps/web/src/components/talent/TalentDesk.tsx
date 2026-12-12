"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import {
  getOpportunities,
  hiring,
  type MyTalent,
  type Opportunity,
} from "../../lib/api";
import { categoryLabel, formatDate } from "../../lib/format";
import type { ExplorePerson } from "../../lib/explore";
import { useStoredUser } from "../../lib/session";

export type TalentResult = ExplorePerson & { professional: string[] };

const HIRING_ROLES = ["ORGANIZATION", "PARTNER", "EXPERT"];

/** Search results, plus private shortlists and invitations for people who hire. */
export default function TalentDesk({
  results,
  total,
}: {
  results: TalentResult[];
  total: number;
}) {
  const user = useStoredUser();
  const canHire = !!user && HIRING_ROLES.includes(user.role);
  const [mine, setMine] = useState<MyTalent | null>(null);
  const [openings, setOpenings] = useState<Opportunity[]>([]);
  const [error, setError] = useState("");

  const load = useCallback(() => {
    hiring
      .mine()
      .then(setMine)
      .catch((e) =>
        setError(
          e instanceof Error ? e.message : "Couldn't load your shortlists",
        ),
      );
  }, []);

  useEffect(() => {
    if (!canHire || !user) return;
    load();
    getOpportunities({ posterId: user.id })
      .then((list) => setOpenings(list.filter((o) => o.open)))
      .catch(() => setOpenings([]));
  }, [canHire, user?.id, load]); // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <div className="mt-8">
      {canHire && mine && <Shortlists mine={mine} onChange={load} />}
      {error && (
        <p role="alert" className="mb-4 text-sm text-danger">
          {error}
        </p>
      )}

      <div className="flex items-baseline justify-between gap-4">
        <h2 className="text-lg font-semibold tracking-tight">
          {total === 1 ? "1 person" : `${total} people`}
        </h2>
        {total > results.length && (
          <p className="text-xs text-ink-3">
            Showing the first {results.length}. Narrow the search to see others.
          </p>
        )}
      </div>
      {!canHire && user && (
        <p className="mt-1 text-sm text-ink-2">
          Shortlists and invitations are for Organizations, Partners and
          Experts.
        </p>
      )}

      {results.length === 0 ? (
        <div className="mt-4 rounded-lg border border-dashed border-line-2 px-6 py-12 text-center">
          <p className="font-medium">No one matches all of that yet.</p>
          <p className="mt-1 text-sm text-ink-2">
            Loosen a filter, or post an opportunity and let people find you.
          </p>
        </div>
      ) : (
        <ul className="mt-4 divide-y divide-line rounded-lg border border-line">
          {results.map((person) => (
            <ResultRow
              key={person.id}
              person={person}
              mine={canHire ? mine : null}
              openings={openings}
              self={person.id === user?.id}
              onChange={load}
            />
          ))}
        </ul>
      )}
    </div>
  );
}

function evidence(person: TalentResult) {
  const parts = [];
  parts.push(
    person.verifiedCount > 0
      ? `${person.verifiedCount} verified ${person.verifiedCount === 1 ? "proof" : "proofs"}`
      : person.proofCount > 0
        ? `${person.proofCount} ${person.proofCount === 1 ? "proof" : "proofs"}, none verified yet`
        : "No proofs yet",
  );
  if (person.collaboration != null) {
    parts.push(
      `${person.collaboration.toFixed(1)} from ${person.ratingCount} ${person.ratingCount === 1 ? "teammate" : "teammates"}`,
    );
  }
  return parts.join(" · ");
}

function ResultRow({
  person,
  mine,
  openings,
  self,
  onChange,
}: {
  person: TalentResult;
  mine: MyTalent | null;
  openings: Opportunity[];
  self: boolean;
  onChange: () => void;
}) {
  const [panel, setPanel] = useState<"save" | "invite" | null>(null);
  const onLists =
    mine?.lists.filter((l) => l.picks.some((p) => p.userId === person.id)) ||
    [];
  const invited = mine?.invites.filter((i) => i.userId === person.id) || [];

  return (
    <li className="px-4 py-4">
      <div className="flex flex-col gap-3 sm:flex-row">
        <div className="flex min-w-0 flex-1 gap-3">
          <Avatar name={person.name} size={36} />
          <div className="min-w-0 flex-1">
            <div className="flex flex-wrap items-center gap-2">
              <Link
                href={`/profile/${person.id}`}
                className="font-medium hover:underline"
              >
                {person.name}
              </Link>
              {person.role === "EXPERT" && <Badge tone="brand">Expert</Badge>}
              {person.professional.map((career) => (
                <Badge key={career} tone="ok">
                  Professional · {categoryLabel(career)}
                </Badge>
              ))}
            </div>
            {(person.headline || person.location) && (
              <p className="mt-0.5 truncate text-sm text-ink-2">
                {[person.headline, person.location].filter(Boolean).join(" · ")}
              </p>
            )}
            {person.skills.length > 0 && (
              <p className="mt-2 flex flex-wrap gap-1.5">
                {person.skills.slice(0, 6).map((s) => (
                  <span
                    key={s}
                    className="rounded-md bg-paper-2 px-1.5 py-0.5 text-xs text-ink-2"
                  >
                    {s}
                  </span>
                ))}
              </p>
            )}
            <p className="mt-2 text-xs text-ink-3 tabular-nums">
              {evidence(person)}
            </p>
            {(onLists.length > 0 || invited.length > 0) && (
              <p className="mt-2 text-xs text-ink-2">
                {[
                  ...onLists.map((l) => `On “${l.name}”`),
                  ...invited.map(
                    (i) =>
                      `${i.applied ? "Applied to" : "Invited to"} “${i.opportunityTitle}”`,
                  ),
                ].join(" · ")}
              </p>
            )}
          </div>
        </div>
        {mine && !self && (
          <div className="flex shrink-0 items-start gap-2 pl-12 sm:pl-0">
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              aria-expanded={panel === "save"}
              onClick={() => setPanel(panel === "save" ? null : "save")}
            >
              Save
            </button>
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              aria-expanded={panel === "invite"}
              onClick={() => setPanel(panel === "invite" ? null : "invite")}
            >
              Invite
            </button>
          </div>
        )}
      </div>
      {mine && panel === "save" && (
        <SaveForm
          person={person}
          mine={mine}
          onDone={() => {
            setPanel(null);
            onChange();
          }}
        />
      )}
      {mine && panel === "invite" && (
        <InviteForm
          person={person}
          mine={mine}
          openings={openings}
          onDone={() => {
            setPanel(null);
            onChange();
          }}
        />
      )}
    </li>
  );
}

function SaveForm({
  person,
  mine,
  onDone,
}: {
  person: TalentResult;
  mine: MyTalent;
  onDone: () => void;
}) {
  const [listId, setListId] = useState(mine.lists[0]?.id || "");
  const [newName, setNewName] = useState("");
  const existing = mine.lists
    .find((l) => l.id === listId)
    ?.picks.find((p) => p.userId === person.id);
  const [note, setNote] = useState(existing?.note || "");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function save(event: React.FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const target =
        listId || (await hiring.createList(newName.trim() || "Shortlist")).id;
      await hiring.savePick(target, person.id, person.name, note.trim());
      onDone();
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't save them");
    } finally {
      setBusy(false);
    }
  }

  return (
    <form
      onSubmit={save}
      className="mt-3 space-y-3 rounded-md border border-line bg-paper p-3 sm:ml-12"
    >
      {mine.lists.length > 0 ? (
        <label className="block text-sm">
          <span className="text-ink-2">List</span>
          <select
            value={listId}
            onChange={(e) => setListId(e.target.value)}
            className="input mt-1 w-full"
          >
            {mine.lists.map((l) => (
              <option key={l.id} value={l.id}>
                {l.name} ({l.picks.length})
              </option>
            ))}
          </select>
        </label>
      ) : (
        <label className="block text-sm">
          <span className="text-ink-2">Name your first list</span>
          <input
            value={newName}
            onChange={(e) => setNewName(e.target.value)}
            maxLength={80}
            placeholder="Brand designers"
            className="input mt-1 w-full"
          />
        </label>
      )}
      <label className="block text-sm">
        <span className="text-ink-2">Your note (only you see it)</span>
        <textarea
          value={note}
          onChange={(e) => setNote(e.target.value)}
          maxLength={500}
          rows={2}
          className="input mt-1 w-full"
          placeholder="Why them, what to ask"
        />
      </label>
      {error && (
        <p role="alert" className="text-sm text-danger">
          {error}
        </p>
      )}
      <button type="submit" disabled={busy} className="btn btn-primary btn-sm">
        {existing ? "Update note" : `Save ${firstName(person.name)}`}
      </button>
    </form>
  );
}

function InviteForm({
  person,
  mine,
  openings,
  onDone,
}: {
  person: TalentResult;
  mine: MyTalent;
  openings: Opportunity[];
  onDone: () => void;
}) {
  const invitable = openings.filter(
    (o) =>
      !mine.invites.some(
        (i) => i.opportunityId === o.id && i.userId === person.id,
      ),
  );
  const [opportunityId, setOpportunityId] = useState(invitable[0]?.id || "");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  if (openings.length === 0) {
    return (
      <p className="mt-3 rounded-md border border-line bg-paper p-3 text-sm text-ink-2 sm:ml-12">
        You have no open opportunities.{" "}
        <Link href="/opportunities/new" className="link">
          Post one
        </Link>{" "}
        to invite people to it.
      </p>
    );
  }
  if (invitable.length === 0) {
    return (
      <p className="mt-3 rounded-md border border-line bg-paper p-3 text-sm text-ink-2 sm:ml-12">
        You&apos;ve invited {firstName(person.name)} to everything you have
        open.
      </p>
    );
  }

  async function send(event: React.FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await hiring.invite(opportunityId, person.id);
      onDone();
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't send the invitation");
    } finally {
      setBusy(false);
    }
  }

  return (
    <form
      onSubmit={send}
      className="mt-3 space-y-3 rounded-md border border-line bg-paper p-3 sm:ml-12"
    >
      <label className="block text-sm">
        <span className="text-ink-2">
          Invite {firstName(person.name)} to apply to
        </span>
        <select
          value={opportunityId}
          onChange={(e) => setOpportunityId(e.target.value)}
          className="input mt-1 w-full"
        >
          {invitable.map((o) => (
            <option key={o.id} value={o.id}>
              {o.title}
            </option>
          ))}
        </select>
      </label>
      <p className="text-xs text-ink-3">
        They get a notification with a link. If they apply, you still review it
        without their name first, like everyone else. {mine.invitesLeftToday}{" "}
        {mine.invitesLeftToday === 1 ? "invitation" : "invitations"} left today.
      </p>
      {error && (
        <p role="alert" className="text-sm text-danger">
          {error}
        </p>
      )}
      <button
        type="submit"
        disabled={busy || mine.invitesLeftToday === 0}
        className="btn btn-primary btn-sm"
      >
        Send invitation
      </button>
    </form>
  );
}

function Shortlists({
  mine,
  onChange,
}: {
  mine: MyTalent;
  onChange: () => void;
}) {
  const [openId, setOpenId] = useState<string | null>(null);
  const [name, setName] = useState("");
  const [error, setError] = useState("");

  async function run(action: () => Promise<unknown>) {
    setError("");
    try {
      await action();
      onChange();
    } catch (e) {
      setError(e instanceof Error ? e.message : "Something went wrong");
    }
  }

  const open = mine.lists.find((l) => l.id === openId);

  return (
    <section className="mb-10 rounded-lg border border-line">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-line px-4 py-3">
        <h2 className="font-semibold">Your shortlists</h2>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (name.trim())
              run(() => hiring.createList(name.trim())).then(() => setName(""));
          }}
          className="flex gap-2"
        >
          <input
            value={name}
            onChange={(e) => setName(e.target.value)}
            maxLength={80}
            placeholder="New list"
            aria-label="New list name"
            className="input w-40 py-1 text-sm"
          />
          <button type="submit" className="btn btn-secondary btn-sm">
            Add
          </button>
        </form>
      </div>
      {error && (
        <p role="alert" className="px-4 pt-3 text-sm text-danger">
          {error}
        </p>
      )}
      {mine.lists.length === 0 ? (
        <p className="px-4 py-4 text-sm text-ink-2">
          Save people from the results below to keep them in one place. Only you
          see your lists.
        </p>
      ) : (
        <div className="flex flex-wrap gap-2 px-4 py-3">
          {mine.lists.map((l) => (
            <button
              key={l.id}
              type="button"
              aria-pressed={openId === l.id}
              onClick={() => setOpenId(openId === l.id ? null : l.id)}
              className={`rounded-md border px-2.5 py-1 text-sm ${openId === l.id ? "border-ink bg-ink text-canvas" : "border-line text-ink-2 hover:bg-paper-2"}`}
            >
              {l.name}{" "}
              <span className="tabular-nums opacity-70">{l.picks.length}</span>
            </button>
          ))}
        </div>
      )}
      {open && (
        <div className="border-t border-line">
          {open.picks.length === 0 ? (
            <p className="px-4 py-4 text-sm text-ink-2">
              No one on this list yet.
            </p>
          ) : (
            <ul className="divide-y divide-line">
              {open.picks.map((p) => (
                <li
                  key={p.userId}
                  className="flex items-start justify-between gap-3 px-4 py-3"
                >
                  <div className="min-w-0">
                    <Link
                      href={`/profile/${p.userId}`}
                      className="text-sm font-medium hover:underline"
                    >
                      {p.name}
                    </Link>
                    <span className="ml-2 text-xs text-ink-3">
                      saved {formatDate(p.addedAt)}
                    </span>
                    {p.note && (
                      <p className="mt-0.5 text-sm whitespace-pre-line text-ink-2">
                        {p.note}
                      </p>
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={() =>
                      run(() => hiring.removePick(open.id, p.userId))
                    }
                    className="btn btn-ghost btn-sm shrink-0"
                  >
                    Remove
                  </button>
                </li>
              ))}
            </ul>
          )}
          <div className="flex justify-end border-t border-line px-4 py-2">
            <button
              type="button"
              onClick={() => {
                if (
                  window.confirm(
                    `Remove the list “${open.name}”? The people on it aren't told.`,
                  )
                ) {
                  run(() => hiring.removeList(open.id)).then(() =>
                    setOpenId(null),
                  );
                }
              }}
              className="btn btn-ghost btn-sm text-danger"
            >
              Remove list
            </button>
          </div>
        </div>
      )}
      {mine.invites.length > 0 && (
        <p className="border-t border-line px-4 py-3 text-xs text-ink-3">
          {mine.invites.length}{" "}
          {mine.invites.length === 1 ? "invitation" : "invitations"} sent ·{" "}
          {mine.invites.filter((i) => i.applied).length} applied
        </p>
      )}
    </section>
  );
}

function firstName(name: string) {
  return name.trim().split(/\s+/)[0] || "them";
}
