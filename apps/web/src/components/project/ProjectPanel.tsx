"use client";

import Link from "next/link";
import ProfessionalGate from "../ui/ProfessionalGate";
import { useAccess } from "../../lib/access";
import { FormEvent, ReactNode, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Avatar from "../ui/Avatar";
import ScoreInput from "../ui/ScoreInput";
import { CheckIcon } from "../ui/Icons";
import EditProjectButton from "./EditProjectButton";
import TeamSuggestions from "./TeamSuggestions";
import ProjectVenture from "../venture/ProjectVenture";
import {
  answerProjectInvite,
  decideJoinRequest,
  getMyMembership,
  leaveProject,
  rateTeammate,
  removeTeammate,
  requestToJoinProject,
  setProjectStatus,
  type Project,
  type ProjectMember,
  type ProjectStatus,
  type RatingPair,
} from "../../lib/api";
import { splitList } from "../../lib/format";
import { canBuild, useStoredUser } from "../../lib/session";

type ProjectPanelProps = {
  project: Project;
  members: ProjectMember[];
  ratings: RatingPair[];
};

const CRITERIA = [
  {
    key: "reliability",
    label: "Reliability",
    hint: "Did what they said they would.",
  },
  {
    key: "contribution",
    label: "Contribution",
    hint: "Moved the work forward.",
  },
  {
    key: "communication",
    label: "Communication",
    hint: "Kept the team informed.",
  },
  {
    key: "delivery",
    label: "Delivery",
    hint: "Finished, on time, to a good standard.",
  },
] as const;

type Criterion = (typeof CRITERIA)[number]["key"];

function Note({ children }: { children: ReactNode }) {
  return (
    <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
      {children}
    </p>
  );
}

function ErrorText({ message }: { message: string }) {
  if (!message) return null;
  return (
    <p
      role="alert"
      className="mt-4 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
    >
      {message}
    </p>
  );
}

/** What the viewer can do on a project depends on who they are to it. */
export default function ProjectPanel({
  project,
  members,
  ratings,
}: ProjectPanelProps) {
  const user = useStoredUser();
  const userId = user?.id;
  // The public team list hides declined requests and invites, so the viewer's own place is fetched privately.
  const [hidden, setHidden] = useState<ProjectMember | null>(null);

  useEffect(() => {
    if (!userId || userId === project.ownerId) return;
    getMyMembership(project.id)
      .then((member) =>
        setHidden(
          member && ["DECLINED", "INVITED"].includes(member.status)
            ? member
            : null,
        ),
      )
      .catch(() => setHidden(null));
  }, [userId, project.id, project.ownerId]);

  if (!user) {
    return (
      <div className="space-y-6">
        {project.status === "COMPLETED" && <ProjectVenture project={project} />}
        <Note>
          <Link href="/login" className="link font-medium">
            Log in
          </Link>{" "}
          to join this team.
        </Note>
      </div>
    );
  }

  const team = members.filter((m) => m.status === "ACCEPTED");
  const mine =
    members.find((m) => m.userId === user.id) ??
    (hidden?.userId === user.id ? hidden : undefined);
  const onTeam = mine?.status === "ACCEPTED";
  const isLead = user.id === project.ownerId;

  return (
    <div className="space-y-6">
      {project.status === "COMPLETED" && <ProjectVenture project={project} />}
      {isLead && <LeadTools project={project} members={members} />}
      {(onTeam || isLead) && (
        <section className="flex flex-col gap-3 rounded-lg border border-line p-5 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h3 className="text-sm font-semibold">Team room</h3>
            <p className="mt-0.5 text-sm text-ink-2">
              {project.status === "COMPLETED"
                ? "The team's tasks and updates, kept as a record of who did what."
                : "Tasks and updates for the team. Only people on the team can see it."}
            </p>
          </div>
          <Link
            href={`/projects/${project.id}/room`}
            className="btn btn-secondary btn-sm shrink-0"
          >
            Open team room
          </Link>
        </section>
      )}

      {onTeam && !isLead && project.status !== "COMPLETED" && mine && (
        <section className="flex flex-col gap-3 rounded-lg border border-line p-5 sm:flex-row sm:items-center sm:justify-between">
          <p className="text-sm text-ink-2">
            You&apos;re on this team as{" "}
            <span className="font-medium text-ink">{mine.teamRole}</span>.
          </p>
          <LeaveButton
            projectId={project.id}
            label="Leave team"
            busyLabel="Leaving…"
            confirmText="Leave this team? You'd need to ask the lead again to rejoin."
          />
        </section>
      )}

      {project.status === "COMPLETED" && onTeam && (
        <RateTeammates
          projectId={project.id}
          teammates={team.filter((m) => m.userId !== user.id)}
          rated={ratings
            .filter((r) => r.raterId === user.id)
            .map((r) => r.rateeId)}
        />
      )}

      {!isLead && !onTeam && (
        <JoinSection
          project={project}
          request={mine}
          canJoin={canBuild(user.role)}
        />
      )}
    </div>
  );
}

function JoinSection({
  project,
  request,
  canJoin,
}: {
  project: Project;
  request?: ProjectMember;
  canJoin: boolean;
}) {
  if (
    request?.status === "INVITED" &&
    project.status === "LOOKING_FOR_MEMBERS"
  ) {
    return <InviteCard project={project} invite={request} />;
  }
  if (request?.status === "REQUESTED") {
    return (
      <section className="flex flex-col gap-3 rounded-lg border border-line bg-paper px-4 py-3 sm:flex-row sm:items-center sm:justify-between">
        <p className="text-sm text-ink-2">
          You&apos;ve asked to join as{" "}
          <span className="font-medium text-ink">{request.teamRole}</span>. The
          lead will reply.
        </p>
        <LeaveButton
          projectId={project.id}
          label="Withdraw request"
          busyLabel="Withdrawing…"
          confirmText="Withdraw your request to join?"
        />
      </section>
    );
  }
  if (request?.status === "DECLINED") {
    return (
      <Note>
        {request.joinedAt
          ? "The lead took you off this team."
          : "The lead didn't take your request this time. Other teams are recruiting."}
      </Note>
    );
  }
  if (project.status === "COMPLETED") {
    return <Note>This project is completed.</Note>;
  }
  if (project.status !== "LOOKING_FOR_MEMBERS") {
    return <Note>This team isn&apos;t taking new members right now.</Note>;
  }
  if (!canJoin) {
    return <Note>Teams are joined by Members and Experts.</Note>;
  }
  if (project.memberCount >= project.teamSize) {
    return <Note>This team is full.</Note>;
  }
  return <JoinForm project={project} />;
}

function JoinForm({ project }: { project: Project }) {
  const router = useRouter();
  const roles = splitList(project.neededRoles);
  const [teamRole, setTeamRole] = useState(roles[0] || "");
  const [note, setNote] = useState("");
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");
  const { ready, professional } = useAccess();

  if (ready && !professional)
    return <ProfessionalGate unlocks="join this team" />;

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    try {
      await requestToJoinProject(project.id, {
        teamRole,
        note: note || undefined,
      });
      router.refresh();
    } catch (error) {
      setMessage(
        error instanceof Error ? error.message : "Could not send your request",
      );
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="rounded-lg border border-line p-5">
      <h3 className="text-sm font-semibold">Ask to join</h3>
      <p className="mt-0.5 text-sm text-ink-2">
        The lead sees your role and note, and your proof of work on your
        profile.
      </p>

      <div className="mt-5 space-y-4">
        <div>
          <label htmlFor="teamRole" className="label">
            What you&apos;d do
          </label>
          <input
            id="teamRole"
            list="project-roles"
            value={teamRole}
            onChange={(e) => setTeamRole(e.target.value)}
            required
            maxLength={80}
            placeholder="Backend Developer"
            className="input"
          />
          <datalist id="project-roles">
            {roles.map((role) => (
              <option key={role} value={role} />
            ))}
          </datalist>
        </div>
        <div>
          <label htmlFor="note" className="label">
            Note to the lead{" "}
            <span className="font-normal text-ink-3">(optional)</span>
          </label>
          <textarea
            id="note"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            maxLength={500}
            rows={3}
            placeholder="What you've built that's relevant, and how much time you have."
            className="textarea"
          />
        </div>
      </div>

      <ErrorText message={message} />

      <div className="mt-5 flex justify-end">
        <button disabled={saving} className="btn btn-primary btn-sm">
          {saving ? "Sending…" : "Send request"}
        </button>
      </div>
    </form>
  );
}

/** The lead asked this person to join. Saying no leaves no trace, so they can still ask later. */
function InviteCard({
  project,
  invite,
}: {
  project: Project;
  invite: ProjectMember;
}) {
  const router = useRouter();
  const [busy, setBusy] = useState<"" | "yes" | "no">("");
  const [message, setMessage] = useState("");
  const full = project.memberCount >= project.teamSize;

  async function answer(accept: boolean) {
    setBusy(accept ? "yes" : "no");
    setMessage("");
    try {
      await answerProjectInvite(project.id, accept);
      router.refresh();
      if (!accept) window.location.reload();
    } catch (error) {
      setMessage(
        error instanceof Error ? error.message : "Couldn't answer the invite",
      );
      setBusy("");
    }
  }

  return (
    <section className="rounded-lg border border-clay/40 p-5">
      <h3 className="text-sm font-semibold">
        {project.ownerName || "The lead"} invited you to join as{" "}
        {invite.teamRole}
      </h3>
      {invite.note && (
        <p className="mt-2 text-sm whitespace-pre-line text-ink-2">
          “{invite.note}”
        </p>
      )}
      <p className="mt-2 text-sm text-ink-3">
        {full
          ? "The team filled up since, so there's no seat right now."
          : "Say yes and you're on the team straight away. Say no and nobody else sees it."}
      </p>
      <ErrorText message={message} />
      <div className="mt-4 flex justify-end gap-2">
        <button
          type="button"
          disabled={Boolean(busy)}
          onClick={() => answer(false)}
          className="btn btn-ghost btn-sm"
        >
          {busy === "no" ? "Declining…" : "No thanks"}
        </button>
        <button
          type="button"
          disabled={Boolean(busy) || full}
          onClick={() => answer(true)}
          className="btn btn-primary btn-sm"
        >
          {busy === "yes" ? "Joining…" : "Join the team"}
        </button>
      </div>
    </section>
  );
}

function LeadTools({
  project,
  members,
}: {
  project: Project;
  members: ProjectMember[];
}) {
  const router = useRouter();
  const requests = members.filter((m) => m.status === "REQUESTED");
  const teammates = members.filter(
    (m) => m.status === "ACCEPTED" && m.userId !== project.ownerId,
  );
  const full = project.memberCount >= project.teamSize;
  const [busy, setBusy] = useState("");
  const [message, setMessage] = useState("");

  async function run(key: string, action: () => Promise<unknown>) {
    setBusy(key);
    setMessage("");
    try {
      await action();
      router.refresh();
    } catch (error) {
      setMessage(
        error instanceof Error ? error.message : "Something went wrong",
      );
    } finally {
      setBusy("");
    }
  }

  function moveTo(status: ProjectStatus) {
    if (
      status === "COMPLETED" &&
      !window.confirm(
        "Mark this project as completed? It can't be reopened, and teammates can then rate each other.",
      )
    ) {
      return;
    }
    run(status, () => setProjectStatus(project.id, status));
  }

  if (project.status === "COMPLETED") return null;

  return (
    <section className="rounded-lg border border-line p-5">
      <div className="flex items-center justify-between gap-3">
        <h3 className="text-sm font-semibold">You lead this project</h3>
        <EditProjectButton project={project} />
      </div>

      {project.status === "LOOKING_FOR_MEMBERS" && (
        <div className="mt-4">
          <p className="text-xs font-medium text-ink-3">
            Requests to join{requests.length > 0 ? ` · ${requests.length}` : ""}
          </p>
          {requests.length === 0 ? (
            <p className="mt-2 text-sm text-ink-3">
              Nobody&apos;s asked to join yet.
            </p>
          ) : (
            <ul className="mt-2 divide-y divide-line rounded-md border border-line">
              {requests.map((request) => (
                <li
                  key={request.id}
                  className="flex flex-col gap-3 px-3 py-3 sm:flex-row sm:items-start"
                >
                  <div className="flex min-w-0 flex-1 gap-3">
                    <Avatar name={request.name || undefined} size={28} />
                    <div className="min-w-0">
                      <p className="text-sm">
                        <Link
                          href={`/profile/${request.userId}`}
                          className="font-medium hover:underline"
                        >
                          {request.name || "Gummi member"}
                        </Link>
                        <span className="text-ink-3">
                          {" "}
                          · {request.teamRole}
                        </span>
                      </p>
                      {request.note && (
                        <p className="mt-1 text-sm whitespace-pre-line text-ink-2">
                          {request.note}
                        </p>
                      )}
                    </div>
                  </div>
                  <div className="flex shrink-0 gap-1.5">
                    <button
                      type="button"
                      disabled={Boolean(busy)}
                      onClick={() =>
                        run(`no-${request.id}`, () =>
                          decideJoinRequest(project.id, request.id, false),
                        )
                      }
                      className="btn btn-ghost btn-sm"
                    >
                      Decline
                    </button>
                    <button
                      type="button"
                      disabled={Boolean(busy) || full}
                      title={
                        full
                          ? "The team is full. Raise the team size with Edit project."
                          : undefined
                      }
                      onClick={() =>
                        run(`yes-${request.id}`, () =>
                          decideJoinRequest(project.id, request.id, true),
                        )
                      }
                      className="btn btn-secondary btn-sm"
                    >
                      Accept
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
          <TeamSuggestions project={project} />
        </div>
      )}

      {teammates.length > 0 && (
        <div className="mt-5">
          <p className="text-xs font-medium text-ink-3">
            Teammates · {teammates.length}
          </p>
          <ul className="mt-2 divide-y divide-line rounded-md border border-line">
            {teammates.map((mate) => (
              <li key={mate.id} className="flex items-center gap-3 px-3 py-2.5">
                <Avatar name={mate.name || undefined} size={24} />
                <p className="min-w-0 flex-1 truncate text-sm">
                  {mate.name || "Gummi member"}
                  <span className="text-ink-3"> · {mate.teamRole}</span>
                </p>
                <button
                  type="button"
                  disabled={Boolean(busy)}
                  onClick={() => {
                    const name = mate.name || "this teammate";
                    if (
                      window.confirm(
                        `Remove ${name} from the team? They won't be able to ask to join again.`,
                      )
                    ) {
                      run(`remove-${mate.id}`, () =>
                        removeTeammate(project.id, mate.id),
                      );
                    }
                  }}
                  className="btn btn-ghost btn-sm text-danger"
                >
                  {busy === `remove-${mate.id}` ? "Removing…" : "Remove"}
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}

      <div className="mt-5 flex flex-wrap items-center justify-end gap-2 border-t border-line pt-4">
        {project.status === "LOOKING_FOR_MEMBERS" ? (
          <button
            type="button"
            disabled={Boolean(busy)}
            onClick={() => moveTo("IN_PROGRESS")}
            className="btn btn-ghost btn-sm"
          >
            Stop recruiting, start building
          </button>
        ) : (
          <button
            type="button"
            disabled={Boolean(busy)}
            onClick={() => moveTo("LOOKING_FOR_MEMBERS")}
            className="btn btn-ghost btn-sm"
          >
            Reopen to new members
          </button>
        )}
        <button
          type="button"
          disabled={Boolean(busy) || project.memberCount < 2}
          title={
            project.memberCount < 2
              ? "You need at least one teammate"
              : undefined
          }
          onClick={() => moveTo("COMPLETED")}
          className="btn btn-primary btn-sm"
        >
          Mark completed
        </button>
      </div>

      <ErrorText message={message} />
    </section>
  );
}

function RateTeammates({
  projectId,
  teammates,
  rated,
}: {
  projectId: string;
  teammates: ProjectMember[];
  rated: string[];
}) {
  const remaining = teammates.filter((m) => !rated.includes(m.userId)).length;

  return (
    <section className="rounded-lg border border-line p-5">
      <h3 className="text-sm font-semibold">Rate your teammates</h3>
      <p className="mt-0.5 text-sm text-ink-2">
        {remaining === 0
          ? "You've rated everyone. Thank you."
          : "Ratings are private. Only each person's averages appear, on their profile."}
      </p>
      <ul className="mt-4 space-y-3">
        {teammates.map((mate) =>
          rated.includes(mate.userId) ? (
            <li
              key={mate.userId}
              className="flex items-center gap-3 rounded-md bg-paper px-3 py-2.5 text-sm"
            >
              <Avatar name={mate.name || undefined} size={24} />
              <span className="flex-1">{mate.name || "Gummi member"}</span>
              <span className="flex items-center gap-1 text-xs text-ok">
                <CheckIcon size={12} strokeWidth={3} /> Rated
              </span>
            </li>
          ) : (
            <RateCard key={mate.userId} projectId={projectId} mate={mate} />
          ),
        )}
      </ul>
    </section>
  );
}

function RateCard({
  projectId,
  mate,
}: {
  projectId: string;
  mate: ProjectMember;
}) {
  const router = useRouter();
  const [scores, setScores] = useState<Record<Criterion, number>>({
    reliability: 0,
    contribution: 0,
    communication: 0,
    delivery: 0,
  });
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    const unrated = CRITERIA.find((c) => scores[c.key] === 0);
    if (unrated) {
      setMessage(`Rate ${unrated.label.toLowerCase()} first.`);
      return;
    }
    setSaving(true);
    setMessage("");
    try {
      await rateTeammate(projectId, { rateeId: mate.userId, ...scores });
      router.refresh();
    } catch (error) {
      setMessage(
        error instanceof Error ? error.message : "Could not save your rating",
      );
      setSaving(false);
    }
  }

  return (
    <li>
      <form
        onSubmit={handleSubmit}
        className="rounded-md border border-line p-4"
      >
        <div className="flex items-center gap-3">
          <Avatar name={mate.name || undefined} size={28} />
          <div>
            <p className="text-sm font-medium">{mate.name || "Gummi member"}</p>
            <p className="text-xs text-ink-3">{mate.teamRole}</p>
          </div>
        </div>
        <div className="mt-4 space-y-3">
          {CRITERIA.map(({ key, label, hint }) => (
            <ScoreInput
              key={key}
              label={label}
              hint={hint}
              value={scores[key]}
              onChange={(value) => setScores((s) => ({ ...s, [key]: value }))}
            />
          ))}
        </div>
        <ErrorText message={message} />
        <div className="mt-4 flex justify-end">
          <button disabled={saving} className="btn btn-primary btn-sm">
            {saving
              ? "Saving…"
              : `Rate ${mate.name?.split(" ")[0] || "teammate"}`}
          </button>
        </div>
      </form>
    </li>
  );
}

function LeaveButton({
  projectId,
  label,
  busyLabel,
  confirmText,
}: {
  projectId: string;
  label: string;
  busyLabel: string;
  confirmText: string;
}) {
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  async function handleClick() {
    if (!window.confirm(confirmText)) return;
    setBusy(true);
    setMessage("");
    try {
      await leaveProject(projectId);
      router.refresh();
    } catch (error) {
      setMessage(
        error instanceof Error ? error.message : "Something went wrong",
      );
      setBusy(false);
    }
  }

  return (
    <div className="shrink-0 text-right">
      <button
        type="button"
        onClick={handleClick}
        disabled={busy}
        className="btn btn-ghost btn-sm text-danger"
      >
        {busy ? busyLabel : label}
      </button>
      {message && (
        <p role="alert" className="mt-1 text-xs text-danger">
          {message}
        </p>
      )}
    </div>
  );
}
