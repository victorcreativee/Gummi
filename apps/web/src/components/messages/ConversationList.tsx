"use client";

import Link from "next/link";
import Avatar from "../ui/Avatar";
import type { Conversation } from "../../lib/api";
import { timeAgo } from "../../lib/format";

/** Everyone you're talking with, latest first, unread ones marked. */
export default function ConversationList({ conversations, current }: { conversations: Conversation[]; current?: string }) {
  if (conversations.length === 0) {
    return (
      <p className="px-4 py-6 text-sm text-ink-3">
        No conversations yet. Write to someone from their profile.
      </p>
    );
  }
  return (
    <ul className="divide-y divide-line">
      {conversations.map((c) => (
        <li key={c.id}>
          <Link
            href={`/messages/${c.id}`}
            aria-current={c.id === current ? "page" : undefined}
            className={`flex gap-3 px-4 py-3 hover:bg-paper ${c.id === current ? "bg-paper" : ""}`}
          >
            <Avatar name={c.otherName} size={32} />
            <div className="min-w-0 flex-1">
              <div className="flex items-baseline justify-between gap-2">
                <p className={`truncate text-sm ${c.unread ? "font-semibold" : "font-medium"}`}>{c.otherName}</p>
                {c.lastMessageAt && <span className="shrink-0 text-xs text-ink-3">{timeAgo(c.lastMessageAt)}</span>}
              </div>
              <p className={`truncate text-sm ${c.unread ? "text-ink" : "text-ink-3"}`}>
                {c.lastFromMe && "You: "}
                {c.preview}
              </p>
            </div>
            {c.unread && <span className="mt-2 h-2 w-2 shrink-0 rounded-full bg-clay" aria-label="Unread" />}
          </Link>
        </li>
      ))}
    </ul>
  );
}
