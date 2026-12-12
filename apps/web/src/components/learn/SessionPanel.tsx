"use client";

import Link from "next/link";
import { ReactNode, useState } from "react";
import { useRouter } from "next/navigation";
import { ExternalIcon } from "../ui/Icons";
import {
  cancelLearningSession,
  getSessionAccess,
  payFor,
  releaseSeat,
  reserveSeat,
  type LearningSession,
  type Seat,
} from "../../lib/api";
import { formatCents, formatPrice } from "../../lib/format";
import { canBuild, useStoredUser } from "../../lib/session";

type SessionPanelProps = {
  session: LearningSession;
  seats: Seat[];
};

function Note({ children }: { children: ReactNode }) {
  return (
    <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">{children}</p>
  );
}

/** Reserve, join, give up a seat, or (for the host) run the session. */
export default function SessionPanel({ session, seats }: SessionPanelProps) {
  const router = useRouter();
  const user = useStoredUser();
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [meetingLink, setMeetingLink] = useState("");

  async function run(action: () => Promise<unknown>) {
    setBusy(true);
    setMessage("");
    try {
      await action();
      router.refresh();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
    } finally {
      setBusy(false);
    }
  }

  async function showLink() {
    setBusy(true);
    setMessage("");
    try {
      setMeetingLink((await getSessionAccess(session.id)).meetingLink);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not get the meeting link");
    } finally {
      setBusy(false);
    }
  }

  const error = message && (
    <p
      role="alert"
      className="mt-4 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
    >
      {message}
    </p>
  );

  const linkBlock = meetingLink ? (
    <a href={meetingLink} target="_blank" rel="noreferrer" className="btn btn-primary btn-sm">
      Open meeting <ExternalIcon size={13} />
    </a>
  ) : (
    <button type="button" disabled={busy} onClick={showLink} className="btn btn-primary btn-sm">
      Show meeting link
    </button>
  );

  if (session.cancelled) {
    return <Note>This session was cancelled by the host.</Note>;
  }

  if (!user) {
    return (
      <Note>
        <Link href="/login" className="link font-medium">
          Log in
        </Link>{" "}
        to reserve a seat.
      </Note>
    );
  }

  if (user.id === session.hostId) {
    const seatsEarnings = session.seatsTaken * session.hostEarningsCents;
    return (
      <section className="rounded-lg border border-line p-5">
        <h3 className="text-sm font-semibold">You&apos;re hosting</h3>
        <p className="mt-0.5 text-sm text-ink-2">
          {session.price === 0
            ? `A free session with ${session.seatsTaken} of ${session.capacity} seats taken.`
            : `${session.seatsTaken} of ${session.capacity} seats taken. At ${formatPrice(session.price, session.currency)} a seat you keep ${formatCents(session.hostEarningsCents, session.currency)}, ${formatCents(seatsEarnings, session.currency)} so far, paid out after the session.`}
        </p>
        <div className="mt-4 flex flex-wrap justify-end gap-2">
          {session.open && (
            <Link href={`/learn/${session.id}/edit`} className="btn btn-secondary btn-sm">
              Edit session
            </Link>
          )}
          {session.open && (
            <button
              type="button"
              disabled={busy}
              onClick={() => {
                if (window.confirm("Cancel this session? Everyone with a seat will see it's cancelled.")) {
                  run(() => cancelLearningSession(session.id));
                }
              }}
              className="btn btn-ghost btn-sm"
            >
              Cancel session
            </button>
          )}
          {!session.past && linkBlock}
        </div>
        {error}
      </section>
    );
  }

  const hasSeat = seats.some((seat) => seat.userId === user.id);

  if (hasSeat) {
    return (
      <section className="rounded-lg border border-line p-5">
        <h3 className="text-sm font-semibold">You have a seat</h3>
        <p className="mt-0.5 text-sm text-ink-2">
          {session.past
            ? "This session has ended."
            : "Join with the meeting link when it starts."}
        </p>
        {!session.past && (
          <div className="mt-4 flex flex-wrap justify-end gap-2">
            {session.open && (
              <button
                type="button"
                disabled={busy}
                onClick={() => run(() => releaseSeat(session.id))}
                className="btn btn-ghost btn-sm"
              >
                Give up my seat
              </button>
            )}
            {linkBlock}
          </div>
        )}
        {error}
      </section>
    );
  }

  if (!session.open) {
    return <Note>{session.past ? "This session has ended." : "This session is in progress."}</Note>;
  }
  if (!canBuild(user.role)) {
    return <Note>Seats are for Members and Experts.</Note>;
  }
  if (session.seatsTaken >= session.capacity) {
    return <Note>This session is full.</Note>;
  }

  return (
    <section className="rounded-lg border border-line p-5">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h3 className="text-sm font-semibold">Reserve a seat</h3>
          {session.price > 0 ? (
            <p className="mt-0.5 text-sm text-ink-2">
              {formatPrice(session.price, session.currency)}: {formatCents(session.hostEarningsCents, session.currency)} to{" "}
              {session.hostName}, {formatCents(session.platformFeeCents, session.currency)} to Gummi.
            </p>
          ) : (
            <p className="mt-0.5 text-sm text-ink-2">Free.</p>
          )}
        </div>
        <button
          type="button"
          disabled={busy}
          onClick={() => run(() => (session.price > 0 ? payFor("SESSION_SEAT", session.id) : reserveSeat(session.id)))}
          className="btn btn-primary btn-sm"
        >
          {session.price > 0 ? `Pay ${formatPrice(session.price, session.currency)}` : "Reserve a free seat"}
        </button>
      </div>
      {session.price > 0 && (
        <p className="mt-4 border-t border-line pt-3 text-xs text-ink-3">
          Pay by mobile money or card. Your seat is yours once the payment goes through, and you&apos;re
          refunded if the host cancels or you give up the seat before it starts.
        </p>
      )}
      {error}
    </section>
  );
}
