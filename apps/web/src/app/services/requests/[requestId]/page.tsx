"use client";

import Link from "next/link";
import { FormEvent, use, useCallback, useEffect, useState } from "react";
import WorkspaceShell from "../../../../components/workspace/WorkspaceShell";
import Badge from "../../../../components/ui/Badge";
import Avatar from "../../../../components/ui/Avatar";
import { DetailCrumb } from "../../../../components/ui/Detail";
import { ArrowLeftIcon, ExternalIcon } from "../../../../components/ui/Icons";
import {
  getServiceThread,
  moveServiceRequest,
  payFor,
  reviewServiceRequest,
  sendServiceMessage,
  type ServiceRequestStatus,
  type ServiceThread,
} from "../../../../lib/api";
import { SERVICE_REQUEST_LABELS, formatDate, serviceRequestTone, formatPrice } from "../../../../lib/format";
import { useStoredUser } from "../../../../lib/session";

/** What the person looking at the request can do next, in plain words. */
function nextFor(thread: ServiceThread, owner: boolean) {
  const { status, ownerName, clientName, payment } = thread.request;
  const paid = payment === "PAID";
  if (owner) {
    return {
      REQUESTED: `${clientName} is waiting for your answer.`,
      ACCEPTED: paid ? "Paid and held by Gummi. Deliver when it's ready." : `You accepted. Waiting for ${clientName} to pay.`,
      DELIVERED: `Waiting for ${clientName} to confirm.`,
      COMPLETED: "Finished.",
      DECLINED: "You declined this request.",
      CANCELLED: `${clientName} cancelled this request.`,
    }[status];
  }
  return {
    REQUESTED: `Waiting for ${ownerName} to reply.`,
    ACCEPTED: paid ? `${ownerName} is working on it.` : `${ownerName} accepted your request. Pay to get started.`,
    DELIVERED: `${ownerName} has delivered. Check the work, then confirm.`,
    COMPLETED: "Finished.",
    DECLINED: `${ownerName} can't take this on.`,
    CANCELLED: "You cancelled this request.",
  }[status];
}

export default function ServiceRequestPage({ params }: { params: Promise<{ requestId: string }> }) {
  const { requestId } = use(params);
  const user = useStoredUser();
  const [thread, setThread] = useState<ServiceThread | null>(null);
  const [missing, setMissing] = useState(false);
  const [text, setText] = useState("");
  const [link, setLink] = useState("");
  const [rating, setRating] = useState(0);
  const [review, setReview] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  const load = useCallback(() => {
    getServiceThread(requestId)
      .then(setThread)
      .catch(() => setMissing(true));
  }, [requestId]);

  useEffect(() => {
    if (user?.id) load();
  }, [user?.id, load]);

  async function run(action: () => Promise<ServiceThread>) {
    setBusy(true);
    setMessage("");
    try {
      setThread(await action());
      return true;
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
      return false;
    } finally {
      setBusy(false);
    }
  }

  const crumb = <DetailCrumb href="/services" section="Services" title={thread?.request.serviceTitle} />;

  if (missing || !user) {
    return (
      <WorkspaceShell active="services" title={crumb}>
        <section className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">{user ? "We couldn't find that request" : "Log in to see this request"}</h1>
          <Link href={user ? "/services" : "/login"} className="btn btn-primary mt-6">
            {user ? "All services" : "Log in"}
          </Link>
        </section>
      </WorkspaceShell>
    );
  }
  if (!thread) return <WorkspaceShell active="services" title={crumb}>{null}</WorkspaceShell>;

  const { request } = thread;
  const owner = request.ownerId === user.id;
  const move = (status: ServiceRequestStatus, deliveryLink?: string) => run(() => moveServiceRequest(request.id, status, deliveryLink));

  async function send(event: FormEvent) {
    event.preventDefault();
    if (await run(() => sendServiceMessage(request.id, text))) setText("");
  }

  return (
    <WorkspaceShell active="services" title={crumb}>
      <main className="page-form">
        <Link href="/services" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All services
        </Link>

        <header className="mt-6">
          <p className="eyebrow">{owner ? `Request from ${request.clientName}` : `Your request to ${request.ownerName}`}</p>
          <h1 className="mt-2 font-serif text-4xl tracking-tight">
            <Link href={`/services/${request.serviceId}`} className="hover:underline">
              {request.serviceTitle}
            </Link>
          </h1>
          <div className="mt-3 flex flex-wrap items-center gap-3 text-sm text-ink-2">
            <Badge tone={serviceRequestTone(request.status)}>{SERVICE_REQUEST_LABELS[request.status]}</Badge>
            <span className="tabular-nums">{formatPrice(request.price, request.currency)}</span>
            <span>Asked {formatDate(request.createdAt)}</span>
            {request.payment !== "UNPAID" && (
              <span>
                {{ PAID: "Paid: held by Gummi", RELEASED: `Paid to ${request.ownerName}`, REFUNDED: "Refunded" }[request.payment] ??
                  request.payment}
              </span>
            )}
          </div>
        </header>

        <section className="mt-6 rounded-lg border border-line p-5">
          <p className="text-sm font-medium">{nextFor(thread, owner)}</p>

          {owner && request.status === "REQUESTED" && (
            <div className="mt-4 flex flex-wrap gap-2">
              <button type="button" disabled={busy} onClick={() => move("ACCEPTED")} className="btn btn-primary btn-sm">
                Accept
              </button>
              <button type="button" disabled={busy} onClick={() => move("DECLINED")} className="btn btn-ghost btn-sm">
                Decline
              </button>
            </div>
          )}

          {request.status === "ACCEPTED" && request.payment !== "PAID" && (
            owner ? (
              <p className="mt-2 text-sm text-ink-2">Gummi holds the money until they confirm the work is done.</p>
            ) : (
              <div className="mt-3">
                <p className="text-sm text-ink-2">
                  Pay now and Gummi holds the money until you confirm the work is done. Cancel before delivery and it comes
                  back to you.
                </p>
                <button
                  type="button"
                  disabled={busy}
                  onClick={async () => {
                    setBusy(true);
                    setMessage("");
                    try {
                      await payFor("SERVICE_REQUEST", request.id);
                    } catch (error) {
                      setMessage(error instanceof Error ? error.message : "Couldn't start the payment");
                      setBusy(false);
                    }
                  }}
                  className="btn btn-primary btn-sm mt-3"
                >
                  Pay {formatPrice(request.price, request.currency)}
                </button>
              </div>
            )
          )}

          {owner && request.status === "ACCEPTED" && request.payment === "PAID" && (
            <div className="mt-4">
              <label htmlFor="link" className="label">
                Link to the delivered work <span className="font-normal text-ink-3">(optional)</span>
              </label>
              <div className="flex flex-wrap gap-2">
                <input
                  id="link"
                  type="url"
                  value={link}
                  onChange={(e) => setLink(e.target.value)}
                  placeholder="https://"
                  className="input min-w-0 flex-1"
                />
                <button type="button" disabled={busy} onClick={() => move("DELIVERED", link)} className="btn btn-primary btn-sm">
                  Mark delivered
                </button>
              </div>
            </div>
          )}

          {!owner && ["REQUESTED", "ACCEPTED"].includes(request.status) && (
            <button
              type="button"
              disabled={busy}
              onClick={() => window.confirm("Cancel this request?") && move("CANCELLED")}
              className="btn btn-ghost btn-sm mt-3"
            >
              Cancel request
            </button>
          )}

          {request.deliveryLink && (
            <a href={request.deliveryLink} target="_blank" rel="noreferrer" className="link mt-3 inline-flex items-center gap-1 text-sm">
              Open the delivered work <ExternalIcon size={12} />
            </a>
          )}

          {!owner && request.status === "DELIVERED" && (
            <button type="button" disabled={busy} onClick={() => move("COMPLETED")} className="btn btn-primary btn-sm mt-4">
              Confirm it&apos;s complete
            </button>
          )}

          {!owner && request.status === "COMPLETED" && request.rating == null && (
            <form
              onSubmit={(event) => {
                event.preventDefault();
                run(() => reviewServiceRequest(request.id, rating, review));
              }}
              className="mt-4 border-t border-line pt-4"
            >
              <p className="text-sm font-medium">How did it go?</p>
              <div role="radiogroup" aria-label="Rating" className="mt-2 flex gap-1.5">
                {[1, 2, 3, 4, 5].map((value) => (
                  <button
                    key={value}
                    type="button"
                    role="radio"
                    aria-checked={rating === value}
                    onClick={() => setRating(value)}
                    className={`h-9 w-9 rounded-md border text-sm tabular-nums ${
                      rating >= value ? "border-brand bg-brand-soft font-medium" : "border-line hover:bg-paper"
                    }`}
                  >
                    {value}
                  </button>
                ))}
              </div>
              <textarea
                value={review}
                onChange={(e) => setReview(e.target.value)}
                maxLength={800}
                rows={3}
                placeholder="What it was like to work together, for the next person deciding."
                className="textarea mt-3"
              />
              <button disabled={busy || rating === 0} className="btn btn-primary btn-sm mt-3">
                Post review
              </button>
            </form>
          )}

          {request.rating != null && (
            <p className="mt-3 border-t border-line pt-3 text-sm text-ink-2">
              Reviewed: {request.rating} of 5{request.review ? `. “${request.review}”` : ""}
            </p>
          )}

          {message && (
            <p role="alert" className="mt-3 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
              {message}
            </p>
          )}
        </section>

        <section className="mt-10">
          <h2 className="text-lg font-semibold tracking-tight">Conversation</h2>
          <p className="mt-1 text-sm text-ink-2">Only you and {owner ? request.clientName : request.ownerName} can see this.</p>
          <ol className="mt-4 space-y-4">
            <li className="flex gap-3">
              <Avatar name={request.clientName} size={28} />
              <div className="min-w-0">
                <p className="text-xs text-ink-3">
                  {request.clientName} · {formatDate(request.createdAt)}
                </p>
                <p className="mt-0.5 text-sm whitespace-pre-line">{request.brief}</p>
              </div>
            </li>
            {thread.messages.map((m) => (
              <li key={m.id} className="flex gap-3">
                <Avatar name={m.authorName} size={28} />
                <div className="min-w-0">
                  <p className="text-xs text-ink-3">
                    {m.authorName} · {formatDate(m.createdAt)}
                  </p>
                  <p className="mt-0.5 text-sm whitespace-pre-line">{m.body}</p>
                </div>
              </li>
            ))}
          </ol>
          <form onSubmit={send} className="mt-6">
            <label htmlFor="message" className="sr-only">
              Your message
            </label>
            <textarea
              id="message"
              value={text}
              onChange={(e) => setText(e.target.value)}
              required
              maxLength={1500}
              rows={3}
              placeholder="Write a message"
              className="textarea"
            />
            <div className="mt-2 flex justify-end">
              <button disabled={busy || !text.trim()} className="btn btn-primary btn-sm">
                Send
              </button>
            </div>
          </form>
        </section>
      </main>
    </WorkspaceShell>
  );
}
