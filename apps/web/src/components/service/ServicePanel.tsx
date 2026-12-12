"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import { requestService, setServiceActive, type Service } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

/** Asking for the service, or, for its owner, pausing and editing it. */
export default function ServicePanel({ service }: { service: Service }) {
  const router = useRouter();
  const user = useStoredUser();
  const [brief, setBrief] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  async function run(action: () => Promise<unknown>, after?: (result: unknown) => void) {
    setBusy(true);
    setMessage("");
    try {
      const result = await action();
      if (after) after(result);
      else router.refresh();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
    } finally {
      setBusy(false);
    }
  }

  const error = message && (
    <p role="alert" className="mt-3 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
      {message}
    </p>
  );

  if (!user) {
    return (
      <Link href="/login" className="btn btn-primary w-full">
        Log in to ask for this
      </Link>
    );
  }

  if (user.id === service.ownerId) {
    return (
      <div className="rounded-lg border border-line p-4">
        <p className="text-sm font-semibold">Your service</p>
        <p className="mt-0.5 text-sm text-ink-2">
          {service.active ? "People can ask for it now." : "Paused: nobody can ask for it until you resume."}
        </p>
        <div className="mt-3 flex flex-wrap gap-2">
          <Link href={`/services/${service.id}/edit`} className="btn btn-secondary btn-sm">
            Edit
          </Link>
          <button
            type="button"
            disabled={busy}
            onClick={() => run(() => setServiceActive(service.id, !service.active))}
            className="btn btn-ghost btn-sm"
          >
            {service.active ? "Pause" : "Resume"}
          </button>
        </div>
        {error}
      </div>
    );
  }

  if (!service.active) {
    return <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">This service is paused right now.</p>;
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    run(
      () => requestService(service.id, brief),
      (request) => router.push(`/services/requests/${(request as { id: string }).id}`)
    );
  }

  return (
    <form onSubmit={submit} className="rounded-lg border border-line p-4">
      <label htmlFor="brief" className="text-sm font-semibold">
        Ask for this
      </label>
      <textarea
        id="brief"
        value={brief}
        onChange={(e) => setBrief(e.target.value)}
        required
        minLength={30}
        maxLength={1500}
        rows={4}
        placeholder="What you need, by when, and anything they should know."
        className="textarea mt-2"
      />
      <p className="mt-2 text-xs text-ink-3">
        You&apos;ll agree the details in a private thread. Once they accept, you pay through Gummi, and the money is held
        until you confirm the work is done.
      </p>
      <button disabled={busy} className="btn btn-primary btn-sm mt-3 w-full">
        Send request
      </button>
      {error}
    </form>
  );
}
