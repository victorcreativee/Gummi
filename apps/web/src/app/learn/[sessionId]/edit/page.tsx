"use client";

import Link from "next/link";
import { use, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../../components/workspace/WorkspaceShell";
import SessionForm from "../../../../components/learn/SessionForm";
import { ArrowLeftIcon } from "../../../../components/ui/Icons";
import {
  getLearningSession,
  getSessionAccess,
  updateLearningSession,
  type LearningSession,
  type SessionInput,
} from "../../../../lib/api";
import { useStoredUser } from "../../../../lib/session";

type Loaded = { session: LearningSession; meetingLink: string } | { error: string };

export default function EditSessionPage({ params }: { params: Promise<{ sessionId: string }> }) {
  const { sessionId } = use(params);
  const router = useRouter();
  const user = useStoredUser();
  const userId = user?.id;
  const [loaded, setLoaded] = useState<Loaded | null>(null);

  // The meeting link is private, so it comes from the host-only access call.
  useEffect(() => {
    if (!userId) return;
    Promise.all([getLearningSession(sessionId), getSessionAccess(sessionId)])
      .then(([session, access]) => setLoaded({ session, meetingLink: access.meetingLink }))
      .catch((error) =>
        setLoaded({ error: error instanceof Error ? error.message : "Could not load the session" })
      );
  }, [sessionId, userId]);

  const crumb = (
    <span>
      <Link href="/learn" className="text-ink-3 hover:text-ink">
        Learn
      </Link>
      <span className="text-ink-3"> / </span>Edit session
    </span>
  );

  const session = loaded && "session" in loaded ? loaded.session : null;
  const problem = !user
    ? "Log in as the host to edit this session."
    : loaded && "error" in loaded
      ? loaded.error
      : session && session.hostId !== user.id
        ? "Only the host can edit this session."
        : session && !session.open
          ? session.cancelled
            ? "This session was cancelled, so it can't be edited."
            : "This session has started, so it can't be edited."
          : null;

  if (problem) {
    return (
      <WorkspaceShell active="learn" title={crumb}>
        <main className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">{problem}</h1>
          <Link href={`/learn/${sessionId}`} className="btn btn-primary mt-6">
            Back to the session
          </Link>
        </main>
      </WorkspaceShell>
    );
  }

  const initial: SessionInput | undefined =
    session && loaded && "meetingLink" in loaded
      ? {
          title: session.title,
          summary: session.summary,
          format: session.format,
          careerCategory: session.careerCategory,
          startsAt: session.startsAt,
          durationMinutes: session.durationMinutes,
          capacity: session.capacity,
          price: session.price,
          currency: session.currency,
          meetingLink: loaded.meetingLink,
          challengeId: session.challengeId || undefined,
        }
      : undefined;

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <main className="page-form">
        <Link href={`/learn/${sessionId}`} className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> Back to the session
        </Link>

        <h1 className="mt-6 text-3xl font-semibold tracking-tight">Edit session</h1>
        <p className="mt-2 text-sm text-ink-2">
          People with a seat see the changes on the session page. You can edit until it starts.
        </p>

        {session && user && initial ? (
          <SessionForm
            hostId={user.id}
            initial={initial}
            seatsTaken={session.seatsTaken}
            submitLabel="Save changes"
            submittingLabel="Saving…"
            cancelHref={`/learn/${sessionId}`}
            onSubmit={async (values) => {
              await updateLearningSession(sessionId, values);
              router.push(`/learn/${sessionId}`);
              router.refresh();
            }}
          />
        ) : (
          <p className="mt-8 text-sm text-ink-3">Loading…</p>
        )}
      </main>
    </WorkspaceShell>
  );
}
