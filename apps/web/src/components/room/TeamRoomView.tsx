"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import Badge from "../ui/Badge";
import {
  teamRoom,
  type ProjectTask,
  type TaskInput,
  type TaskStatus,
  type TeamRoom,
} from "../../lib/api";
import { formatDate } from "../../lib/format";
import { useStoredUser } from "../../lib/session";

const COLUMNS: { status: TaskStatus; label: string; empty: string }[] = [
  { status: "TODO", label: "To do", empty: "Nothing waiting." },
  { status: "DOING", label: "Doing", empty: "Nobody's on anything yet." },
  { status: "DONE", label: "Done", empty: "Finished work shows here." },
];

/** A project's private room: the task board, who's doing what, and the team's updates. */
export default function TeamRoomView({ projectId }: { projectId: string }) {
  const user = useStoredUser();
  const [room, setRoom] = useState<TeamRoom | null>(null);
  const [error, setError] = useState("");
  const [today, setToday] = useState("");
  const [mineOnly, setMineOnly] = useState(false);

  const load = useCallback(() => {
    teamRoom
      .view(projectId)
      .then((r) => {
        const d = new Date();
        setToday(
          `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`,
        );
        setRoom(r);
        setError("");
      })
      .catch((e) =>
        setError(
          e instanceof Error ? e.message : "Couldn't open the team room",
        ),
      );
  }, [projectId]);

  useEffect(() => {
    if (!user) return;
    load();
  }, [user?.id, load]); // eslint-disable-line react-hooks/exhaustive-deps

  if (!user) {
    return (
      <p className="rounded-lg border border-line px-4 py-6 text-sm text-ink-2">
        <Link href="/login" className="link">
          Log in
        </Link>{" "}
        to open your team&apos;s room.
      </p>
    );
  }
  if (!room) {
    return error ? (
      <div className="rounded-lg border border-line px-4 py-6">
        <p className="font-medium">{error}</p>
        <p className="mt-1 text-sm text-ink-2">
          <Link href={`/projects/${projectId}`} className="link">
            Back to the project
          </Link>
        </p>
      </div>
    ) : null;
  }

  async function run(action: () => Promise<unknown>) {
    setError("");
    try {
      await action();
      load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : "Something went wrong");
      return false;
    }
  }

  const tasks = mineOnly
    ? room.tasks.filter((t) => t.assigneeId === user.id)
    : room.tasks;
  const done = room.tasks.filter((t) => t.status === "DONE").length;

  return (
    <div>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">
            <Link
              href={`/projects/${room.projectId}`}
              className="hover:underline"
            >
              {room.title}
            </Link>
          </h1>
          <p className="mt-1 text-sm text-ink-2">
            {room.open
              ? "Only people on the team see this room."
              : "This project is completed. The room is kept as the team's record and can't change."}
          </p>
        </div>
        {room.tasks.length > 0 && (
          <p className="text-sm text-ink-2 tabular-nums">
            {done} of {room.tasks.length} done
          </p>
        )}
      </div>

      <ul className="mt-6 flex flex-wrap gap-2">
        {room.team.map((m) => (
          <li
            key={m.userId}
            className="rounded-md border border-line px-3 py-2 text-sm"
          >
            <Link
              href={`/profile/${m.userId}`}
              className="font-medium hover:underline"
            >
              {m.name}
            </Link>
            <span className="text-ink-3"> · {m.teamRole}</span>
            <span className="block text-xs text-ink-3 tabular-nums">
              {m.open} open · {m.done} done
            </span>
          </li>
        ))}
      </ul>

      {error && (
        <p role="alert" className="mt-4 text-sm text-danger">
          {error}
        </p>
      )}

      <section className="mt-10">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-lg font-semibold tracking-tight">Tasks</h2>
          <label className="flex items-center gap-2 text-sm text-ink-2">
            <input
              type="checkbox"
              checked={mineOnly}
              onChange={(e) => setMineOnly(e.target.checked)}
            />
            Only mine
          </label>
        </div>
        {room.open && (
          <TaskForm
            room={room}
            today={today}
            submitLabel="Add task"
            onSubmit={(input) =>
              run(() => teamRoom.addTask(room.projectId, input))
            }
          />
        )}
        <div className="mt-4 grid gap-4 md:grid-cols-3">
          {COLUMNS.map((col) => {
            const items = tasks.filter((t) => t.status === col.status);
            return (
              <div key={col.status} className="rounded-lg border border-line">
                <h3 className="border-b border-line px-3 py-2 text-sm font-medium">
                  {col.label}{" "}
                  <span className="text-ink-3 tabular-nums">
                    {items.length}
                  </span>
                </h3>
                {items.length === 0 ? (
                  <p className="px-3 py-4 text-sm text-ink-3">{col.empty}</p>
                ) : (
                  <ul className="divide-y divide-line">
                    {items.map((task) => (
                      <TaskCard
                        key={task.id}
                        task={task}
                        room={room}
                        today={today}
                        userId={user.id}
                        run={run}
                      />
                    ))}
                  </ul>
                )}
              </div>
            );
          })}
        </div>
      </section>

      <Updates room={room} userId={user.id} run={run} />
    </div>
  );
}

function TaskCard({
  task,
  room,
  today,
  userId,
  run,
}: {
  task: ProjectTask;
  room: TeamRoom;
  today: string;
  userId: string;
  run: (action: () => Promise<unknown>) => Promise<boolean>;
}) {
  const [editing, setEditing] = useState(false);
  const overdue =
    task.status !== "DONE" && task.dueOn && today && task.dueOn < today;
  const canRemove =
    task.status !== "DONE" && (task.createdById === userId || room.lead);
  const move = (status: TaskStatus) =>
    run(() => teamRoom.moveTask(room.projectId, task.id, status));

  if (editing) {
    return (
      <li className="p-3">
        <TaskForm
          room={room}
          today={today}
          task={task}
          submitLabel="Save"
          onCancel={() => setEditing(false)}
          onSubmit={async (input) => {
            const ok = await run(() =>
              teamRoom.editTask(room.projectId, task.id, input),
            );
            if (ok) setEditing(false);
            return ok;
          }}
        />
      </li>
    );
  }

  return (
    <li className="px-3 py-3">
      <p className="text-sm font-medium break-words">{task.title}</p>
      {task.detail && (
        <p className="mt-1 line-clamp-4 text-sm whitespace-pre-line text-ink-2">
          {task.detail}
        </p>
      )}
      <p className="mt-1.5 flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-ink-3">
        <span>{task.assigneeName || "Nobody yet"}</span>
        {task.dueOn &&
          task.status !== "DONE" &&
          (overdue ? (
            <Badge tone="warn">
              Due {formatDate(`${task.dueOn}T12:00:00`)}
            </Badge>
          ) : (
            <span>· due {formatDate(`${task.dueOn}T12:00:00`)}</span>
          ))}
        {task.status === "DONE" && task.doneAt && (
          <span>· done {formatDate(task.doneAt)}</span>
        )}
      </p>
      {room.open && (
        <div className="mt-2 flex flex-wrap gap-1.5">
          {task.status === "TODO" && (
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => move("DOING")}
            >
              Start
            </button>
          )}
          {task.status !== "DONE" && (
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => move("DONE")}
            >
              Done
            </button>
          )}
          {task.status !== "TODO" && (
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={() => move(task.status === "DONE" ? "DOING" : "TODO")}
            >
              {task.status === "DONE" ? "Reopen" : "Back to do"}
            </button>
          )}
          {task.status !== "DONE" && (
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={() => setEditing(true)}
            >
              Edit
            </button>
          )}
          {canRemove && (
            <button
              type="button"
              className="btn btn-ghost btn-sm text-danger"
              onClick={() => {
                if (window.confirm(`Remove “${task.title}” from the board?`)) {
                  run(() => teamRoom.removeTask(room.projectId, task.id));
                }
              }}
            >
              Remove
            </button>
          )}
        </div>
      )}
    </li>
  );
}

function TaskForm({
  room,
  today,
  task,
  submitLabel,
  onSubmit,
  onCancel,
}: {
  room: TeamRoom;
  today: string;
  task?: ProjectTask;
  submitLabel: string;
  onSubmit: (input: TaskInput) => Promise<boolean>;
  onCancel?: () => void;
}) {
  const [open, setOpen] = useState(!!task);
  const [title, setTitle] = useState(task?.title || "");
  const [detail, setDetail] = useState(task?.detail || "");
  const [assigneeId, setAssigneeId] = useState(task?.assigneeId || "");
  const [dueOn, setDueOn] = useState(task?.dueOn || "");
  const [busy, setBusy] = useState(false);

  if (!open) {
    return (
      <button
        type="button"
        onClick={() => setOpen(true)}
        className="btn btn-secondary btn-sm mt-4"
      >
        New task
      </button>
    );
  }

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    if (!title.trim()) return;
    setBusy(true);
    const ok = await onSubmit({
      title: title.trim(),
      detail: detail.trim() || undefined,
      assigneeId: assigneeId || null,
      dueOn: dueOn || null,
    });
    setBusy(false);
    if (ok && !task) {
      setTitle("");
      setDetail("");
      setAssigneeId("");
      setDueOn("");
      setOpen(false);
    }
  }

  return (
    <form
      onSubmit={submit}
      className={`space-y-3 ${task ? "" : "mt-4 rounded-lg border border-line p-4"}`}
    >
      <label className="block text-sm">
        <span className="text-ink-2">What needs doing</span>
        <input
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          maxLength={160}
          required
          className="input mt-1 w-full"
        />
      </label>
      <div className="grid gap-3 sm:grid-cols-2">
        <label className="block text-sm">
          <span className="text-ink-2">Who</span>
          <select
            value={assigneeId}
            onChange={(e) => setAssigneeId(e.target.value)}
            className="input mt-1 w-full"
          >
            <option value="">Nobody yet</option>
            {room.team.map((m) => (
              <option key={m.userId} value={m.userId}>
                {m.name}
              </option>
            ))}
          </select>
        </label>
        <label className="block text-sm">
          <span className="text-ink-2">Due (optional)</span>
          <input
            type="date"
            value={dueOn}
            min={today || undefined}
            onChange={(e) => setDueOn(e.target.value)}
            className="input mt-1 w-full"
          />
        </label>
      </div>
      <label className="block text-sm">
        <span className="text-ink-2">Detail (optional)</span>
        <textarea
          value={detail}
          onChange={(e) => setDetail(e.target.value)}
          maxLength={1000}
          rows={task ? 3 : 2}
          className="input mt-1 w-full"
        />
      </label>
      <div className="flex gap-2">
        <button
          type="submit"
          disabled={busy}
          className="btn btn-primary btn-sm"
        >
          {submitLabel}
        </button>
        <button
          type="button"
          onClick={() => (onCancel ? onCancel() : setOpen(false))}
          className="btn btn-ghost btn-sm"
        >
          Cancel
        </button>
      </div>
    </form>
  );
}

function Updates({
  room,
  userId,
  run,
}: {
  room: TeamRoom;
  userId: string;
  run: (action: () => Promise<unknown>) => Promise<boolean>;
}) {
  const [body, setBody] = useState("");
  const [busy, setBusy] = useState(false);

  async function post(event: React.FormEvent) {
    event.preventDefault();
    if (!body.trim()) return;
    setBusy(true);
    const ok = await run(() => teamRoom.post(room.projectId, body.trim()));
    setBusy(false);
    if (ok) setBody("");
  }

  return (
    <section className="mt-12 max-w-2xl">
      <h2 className="text-lg font-semibold tracking-tight">Updates</h2>
      <p className="mt-1 text-sm text-ink-2">
        Progress, questions and decisions, so nobody has to ask twice.
      </p>
      {room.open && (
        <form onSubmit={post} className="mt-4 space-y-2">
          <label htmlFor="room-update" className="sr-only">
            Write an update
          </label>
          <textarea
            id="room-update"
            value={body}
            onChange={(e) => setBody(e.target.value)}
            maxLength={2000}
            rows={3}
            placeholder="What moved, what's stuck, what you decided"
            className="input w-full"
          />
          <button
            type="submit"
            disabled={busy || !body.trim()}
            className="btn btn-primary btn-sm"
          >
            Post update
          </button>
        </form>
      )}
      {room.updates.length === 0 ? (
        <p className="mt-4 text-sm text-ink-3">No updates yet.</p>
      ) : (
        <ul className="mt-6 space-y-5">
          {room.updates.map((u) => (
            <li key={u.id} className="border-l-2 border-line pl-4">
              <p className="text-xs text-ink-3">
                <span className="font-medium text-ink-2">{u.authorName}</span> ·{" "}
                {formatDate(u.createdAt)}
                {room.open && (u.authorId === userId || room.lead) && (
                  <button
                    type="button"
                    onClick={() => {
                      if (window.confirm("Remove this update?"))
                        run(() => teamRoom.removeUpdate(room.projectId, u.id));
                    }}
                    className="ml-2 text-ink-3 hover:text-danger"
                  >
                    Remove
                  </button>
                )}
              </p>
              <p className="mt-1 text-sm whitespace-pre-line break-words">
                {u.body}
              </p>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
