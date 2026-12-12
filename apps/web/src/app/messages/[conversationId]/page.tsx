"use client";

import Link from "next/link";
import { FormEvent, use, useCallback, useEffect, useRef, useState } from "react";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import ConversationList from "../../../components/messages/ConversationList";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { messages, type Conversation } from "../../../lib/api";
import { formatDate } from "../../../lib/format";
import { useStoredUser } from "../../../lib/session";

const CHECK_EVERY_MS = 15_000;

function time(iso: string) {
  return new Date(iso).toLocaleTimeString("en-US", { hour: "numeric", minute: "2-digit" });
}

export default function ConversationPage({ params }: { params: Promise<{ conversationId: string }> }) {
  const { conversationId } = use(params);
  const user = useStoredUser();
  const [conversation, setConversation] = useState<Conversation | null>(null);
  const [list, setList] = useState<Conversation[]>([]);
  const [missing, setMissing] = useState(false);
  const [text, setText] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const end = useRef<HTMLDivElement>(null);

  const load = useCallback(() => {
    messages.open(conversationId).then(setConversation).catch(() => setMissing(true));
    messages.list().then(setList).catch(() => {});
  }, [conversationId]);

  useEffect(() => {
    if (!user?.id) return;
    load();
    // A light refresh while the conversation is open, so replies show up without reloading.
    const timer = setInterval(() => {
      if (!document.hidden) load();
    }, CHECK_EVERY_MS);
    return () => clearInterval(timer);
  }, [user?.id, load]);

  const count = conversation?.messages.length ?? 0;
  useEffect(() => {
    end.current?.scrollIntoView({ block: "end" });
  }, [count]);

  async function send(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setMessage("");
    try {
      setConversation(await messages.send(conversationId, text));
      setText("");
      messages.list().then(setList).catch(() => {});
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not send your message");
    } finally {
      setBusy(false);
    }
  }

  async function toggleBlock() {
    if (!conversation) return;
    if (!conversation.blockedByMe && !window.confirm(`Block ${conversation.otherName}? They won't be able to message you.`)) return;
    try {
      setConversation(await messages.block(conversationId, !conversation.blockedByMe));
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not update the conversation");
    }
  }

  if (missing || !user) {
    return (
      <WorkspaceShell active="home" title="Messages">
        <section className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">{user ? "We couldn't find that conversation" : "Log in to see your messages"}</h1>
          <Link href={user ? "/messages" : "/login"} className="btn btn-primary mt-6">
            {user ? "All messages" : "Log in"}
          </Link>
        </section>
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="home" title="Messages">
      <div className="mx-auto flex w-full max-w-6xl lg:h-[calc(100vh-3rem)] lg:border-x lg:border-line">
        <aside className="hidden w-80 shrink-0 overflow-y-auto border-r border-line lg:block">
          <p className="px-4 pt-4 pb-2 text-sm font-semibold">Messages</p>
          <ConversationList conversations={list} current={conversationId} />
        </aside>

        <section className="flex min-w-0 flex-1 flex-col">
          {conversation && (
            <>
              <header className="flex items-center justify-between gap-3 border-b border-line px-4 py-3">
                <div className="flex min-w-0 items-center gap-2">
                  <Link href="/messages" className="btn btn-ghost btn-sm -ml-2 lg:hidden" aria-label="All messages">
                    <ArrowLeftIcon size={14} />
                  </Link>
                  <Link href={`/profile/${conversation.otherId}`} className="truncate font-medium hover:underline">
                    {conversation.otherName}
                  </Link>
                </div>
                <button type="button" onClick={toggleBlock} className="btn btn-ghost btn-sm shrink-0">
                  {conversation.blockedByMe ? "Unblock" : "Block"}
                </button>
              </header>

              <ol className="flex-1 space-y-2 overflow-y-auto px-4 py-4">
                {conversation.messages.map((m, index, all) => {
                  // Messages grouped by day, so a long thread stays readable.
                  const day = formatDate(m.at);
                  const showDay = index === 0 || day !== formatDate(all[index - 1].at);
                  return (
                    <li key={m.id}>
                      {showDay && <p className="my-3 text-center text-xs text-ink-3">{day}</p>}
                      <div className={`flex ${m.mine ? "justify-end" : "justify-start"}`}>
                        <div
                          className={`max-w-[80%] rounded-lg px-3 py-2 text-sm whitespace-pre-line ${
                            m.mine ? "bg-ink text-canvas" : "border border-line bg-paper"
                          }`}
                        >
                          {m.body}
                          <span className={`mt-0.5 block text-right text-[11px] ${m.mine ? "opacity-70" : "text-ink-3"}`}>
                            {time(m.at)}
                          </span>
                        </div>
                      </div>
                    </li>
                  );
                })}
                <div ref={end} />
              </ol>

              <div className="border-t border-line p-3">
                {conversation.blockedMe ? (
                  <p className="px-1 py-2 text-sm text-ink-3">You can&apos;t reply in this conversation.</p>
                ) : conversation.blockedByMe ? (
                  <p className="px-1 py-2 text-sm text-ink-3">You blocked {conversation.otherName}. Unblock them to write.</p>
                ) : (
                  <form onSubmit={send} className="flex items-end gap-2">
                    <label htmlFor="reply" className="sr-only">
                      Message {conversation.otherName}
                    </label>
                    <textarea
                      id="reply"
                      value={text}
                      onChange={(e) => setText(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === "Enter" && !e.shiftKey && text.trim()) {
                          e.preventDefault();
                          e.currentTarget.form?.requestSubmit();
                        }
                      }}
                      maxLength={2000}
                      rows={2}
                      placeholder={`Message ${conversation.otherName}`}
                      className="textarea min-w-0 flex-1"
                    />
                    <button disabled={busy || !text.trim()} className="btn btn-primary btn-sm">
                      Send
                    </button>
                  </form>
                )}
                {message && <p role="alert" className="mt-2 text-sm text-danger">{message}</p>}
              </div>
            </>
          )}
        </section>
      </div>
    </WorkspaceShell>
  );
}
