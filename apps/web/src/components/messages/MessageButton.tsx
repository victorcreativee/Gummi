"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import { MailIcon } from "../ui/Icons";
import { messages } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

/** Write to someone from their profile. Never shown on your own. */
export default function MessageButton({ userId, name }: { userId: string; name: string }) {
  const router = useRouter();
  const user = useStoredUser();
  const [open, setOpen] = useState(false);
  const [text, setText] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  if (user?.id === userId || user?.admin) return null;
  if (!user) {
    return (
      <Link href="/login" className="btn btn-secondary btn-sm">
        <MailIcon size={14} /> Message
      </Link>
    );
  }

  async function send(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setMessage("");
    try {
      const conversation = await messages.start(userId, text);
      router.push(`/messages/${conversation.id}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not send your message");
      setBusy(false);
    }
  }

  if (!open) {
    return (
      <button type="button" onClick={() => setOpen(true)} className="btn btn-secondary btn-sm">
        <MailIcon size={14} /> Message
      </button>
    );
  }

  return (
    <form onSubmit={send} className="w-full max-w-sm rounded-lg border border-line p-3 text-left sm:w-80">
      <label htmlFor="first-message" className="text-sm font-medium">
        Message {name}
      </label>
      <textarea
        id="first-message"
        value={text}
        onChange={(e) => setText(e.target.value)}
        autoFocus
        maxLength={2000}
        rows={3}
        placeholder="Say who you are and why you're writing."
        className="textarea mt-2"
      />
      {message && <p role="alert" className="mt-2 text-sm text-danger">{message}</p>}
      <div className="mt-2 flex justify-end gap-2">
        <button type="button" onClick={() => setOpen(false)} className="btn btn-ghost btn-sm">
          Cancel
        </button>
        <button disabled={busy || !text.trim()} className="btn btn-primary btn-sm">
          Send
        </button>
      </div>
    </form>
  );
}
