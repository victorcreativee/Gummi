"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useState } from "react";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import { CheckIcon } from "../ui/Icons";
import {
  cancelProjectInvite,
  inviteToProject,
  teamSuggestions,
  type Project,
  type TeamSuggestion,
  type TeamSuggestions as Suggestions,
} from "../../lib/api";
import { categoryLabel, splitList } from "../../lib/format";

/**
 * For the lead: proven people who fit the team, with the plain reasons Gummi picked them, and the
 * invites still waiting for an answer. Nobody sees a score; the reasons are the explanation.
 */
export default function TeamSuggestions({ project }: { project: Project }) {
  const [data, setData] = useState<Suggestions | null>(null);
  const [message, setMessage] = useState("");
  const [inviting, setInviting] = useState<string | null>(null);
  const [busy, setBusy] = useState("");

  const load = useCallback(() => {
    teamSuggestions(project.id)
      .then(setData)
      .catch((error) => setMessage(error instanceof Error ? error.message : "Couldn't load suggestions"));
  }, [project.id]);

  useEffect(load, [load]);

  async function takeBack(memberId: string) {
    setBusy(memberId);
    setMessage("");
    try {
      await cancelProjectInvite(project.id, memberId);
      load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't take the invite back");
    } finally {
      setBusy("");
    }
  }

  const fields = data?.careers.map(categoryLabel).join(", ");

  return (
    <div className="mt-6">
      <p className="text-xs font-medium text-ink-3">People who fit</p>
      {!data && !message && <p className="mt-2 text-sm text-ink-3">Finding people…</p>}
      {message && (
        <p role="alert" className="mt-2 text-sm text-danger">
          {message}
        </p>
      )}

      {data && (
        <>
          <p className="mt-1 text-sm text-ink-2">
            {data.careers.length === 0
              ? "Choose the fields this team needs with Edit project, and Gummi will suggest people."
              : `Professionals in ${fields}, ranked by reviewed work, what teammates say, and how well their work matches the roles you need.`}
            {data.careersGuessed && data.careers.length > 0 && " These are your own fields; set the team's with Edit project."}
          </p>

          {data.invited.length > 0 && (
            <ul className="mt-3 divide-y divide-line rounded-md border border-line">
              {data.invited.map((invite) => (
                <li key={invite.id} className="flex items-center gap-3 px-3 py-2.5">
                  <Avatar name={invite.name || undefined} size={24} />
                  <div className="min-w-0 flex-1">
                    <Link href={`/profile/${invite.userId}`} className="block truncate text-sm font-medium hover:underline">
                      {invite.name || "Gummi member"}
                    </Link>
                    <p className="truncate text-xs text-ink-3">Invited as {invite.teamRole}</p>
                  </div>
                  <Badge tone="neutral">Waiting</Badge>
                  <button
                    type="button"
                    disabled={busy === invite.id}
                    onClick={() => takeBack(invite.id)}
                    className="btn btn-ghost btn-sm"
                  >
                    Take back
                  </button>
                </li>
              ))}
            </ul>
          )}

          {data.seatsLeft <= 0 ? (
            <p className="mt-3 text-sm text-ink-3">The team is full. Raise the team size to invite someone.</p>
          ) : data.people.length === 0 && data.careers.length > 0 ? (
            <p className="mt-3 text-sm text-ink-3">
              Nobody new to suggest in these fields yet. As more people pass Gummi&apos;s checks, they&apos;ll show up
              here.
            </p>
          ) : (
            <ul className="mt-3 divide-y divide-line rounded-md border border-line">
              {data.people.map((person) => (
                <li key={person.userId} className="px-3 py-3">
                  <PersonRow
                    person={person}
                    open={inviting === person.userId}
                    onInvite={() => setInviting(inviting === person.userId ? null : person.userId)}
                  />
                  {inviting === person.userId && (
                    <InviteForm
                      project={project}
                      person={person}
                      onSent={() => {
                        setInviting(null);
                        load();
                      }}
                    />
                  )}
                </li>
              ))}
            </ul>
          )}
        </>
      )}
    </div>
  );
}

function PersonRow({ person, open, onInvite }: { person: TeamSuggestion; open: boolean; onInvite: () => void }) {
  return (
    <div className="flex flex-col gap-3 sm:flex-row sm:items-start">
      <div className="flex min-w-0 flex-1 gap-3">
        <Avatar name={person.name} size={28} />
        <div className="min-w-0">
          <p className="flex flex-wrap items-center gap-x-2 text-sm">
            <Link href={`/profile/${person.userId}`} className="font-medium hover:underline">
              {person.name}
            </Link>
            {person.expert && <Badge tone="brand">Expert</Badge>}
          </p>
          <ul className="mt-1 space-y-0.5 text-xs text-ink-2">
            {person.reasons.map((reason) => (
              <li key={reason}>{reason}</li>
            ))}
          </ul>
          {person.work.length > 0 && (
            <p className="mt-1.5 flex flex-wrap gap-x-3 gap-y-1 text-xs">
              {person.work.map((work) => (
                <Link key={work.id} href={`/proofs/${work.id}`} className="inline-flex items-center gap-1 text-ink-3 hover:text-ink">
                  {work.verified && <CheckIcon size={12} />}
                  <span className="max-w-[14rem] truncate">{work.title}</span>
                </Link>
              ))}
            </p>
          )}
        </div>
      </div>
      <button type="button" onClick={onInvite} className={`btn btn-sm shrink-0 ${open ? "btn-ghost" : "btn-secondary"}`}>
        {open ? "Cancel" : "Invite"}
      </button>
    </div>
  );
}

function InviteForm({ project, person, onSent }: { project: Project; person: TeamSuggestion; onSent: () => void }) {
  const [teamRole, setTeamRole] = useState(splitList(project.neededRoles)[0] ?? "");
  const [note, setNote] = useState("");
  const [sending, setSending] = useState(false);
  const [message, setMessage] = useState("");

  async function send(event: FormEvent) {
    event.preventDefault();
    setSending(true);
    setMessage("");
    try {
      await inviteToProject(project.id, { userId: person.userId, teamRole, note: note || undefined });
      onSent();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't send the invite");
      setSending(false);
    }
  }

  const first = person.name.split(" ")[0];
  return (
    <form onSubmit={send} className="mt-3 space-y-3 rounded-md bg-paper p-3 sm:ml-10">
      <div>
        <label htmlFor={`role-${person.userId}`} className="label">
          What would {first} do on the team?
        </label>
        <input
          id={`role-${person.userId}`}
          value={teamRole}
          onChange={(e) => setTeamRole(e.target.value)}
          required
          maxLength={80}
          placeholder="UI Designer"
          className="input"
        />
      </div>
      <div>
        <label htmlFor={`note-${person.userId}`} className="label">
          A note <span className="font-normal text-ink-3">(optional)</span>
        </label>
        <textarea
          id={`note-${person.userId}`}
          value={note}
          onChange={(e) => setNote(e.target.value)}
          maxLength={500}
          rows={2}
          placeholder={`What made you think of ${first}?`}
          className="textarea"
        />
      </div>
      {message && (
        <p role="alert" className="text-sm text-danger">
          {message}
        </p>
      )}
      <div className="flex justify-end">
        <button disabled={sending} className="btn btn-primary btn-sm">
          {sending ? "Sending…" : `Invite ${first}`}
        </button>
      </div>
    </form>
  );
}
