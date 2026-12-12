"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import ConversationList from "../../components/messages/ConversationList";
import { messages, type Conversation } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

export default function MessagesPage() {
  const user = useStoredUser();
  const [list, setList] = useState<Conversation[] | null>(null);

  useEffect(() => {
    if (user?.id) messages.list().then(setList).catch(() => setList([]));
  }, [user?.id]);

  return (
    <WorkspaceShell active="home" title="Messages">
      <main className="page-form">
        <h1 className="font-serif text-4xl tracking-tight md:text-5xl">Messages</h1>
        <p className="mt-2 text-ink-2">Talk directly with people whose work you&apos;ve seen.</p>
        {!user ? (
          <p className="mt-8 text-sm text-ink-2">
            <Link href="/login" className="link font-medium">
              Log in
            </Link>{" "}
            to see your messages.
          </p>
        ) : (
          list && (
            <div className="mt-8 overflow-hidden rounded-lg border border-line">
              <ConversationList conversations={list} />
            </div>
          )
        )}
      </main>
    </WorkspaceShell>
  );
}
