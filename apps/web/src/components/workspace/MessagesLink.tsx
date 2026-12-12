"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { MailIcon } from "../ui/Icons";
import { messages } from "../../lib/api";

const CHECK_EVERY_MS = 60_000;

/** The way to your messages, with a dot when someone's waiting on you. */
export default function MessagesLink() {
  const [unread, setUnread] = useState(0);

  useEffect(() => {
    function refresh() {
      if (document.hidden) return;
      messages.unread().then((r) => setUnread(r.unread)).catch(() => {});
    }
    refresh();
    const timer = setInterval(refresh, CHECK_EVERY_MS);
    document.addEventListener("visibilitychange", refresh);
    return () => {
      clearInterval(timer);
      document.removeEventListener("visibilitychange", refresh);
    };
  }, []);

  return (
    <Link
      href="/messages"
      aria-label={unread > 0 ? `Messages, ${unread} unread` : "Messages"}
      className="relative rounded-md p-2 text-ink-2 hover:bg-paper-2 hover:text-ink"
    >
      <MailIcon size={17} />
      {unread > 0 && <span className="absolute top-1.5 right-1.5 h-2 w-2 rounded-full bg-clay" aria-hidden />}
    </Link>
  );
}
