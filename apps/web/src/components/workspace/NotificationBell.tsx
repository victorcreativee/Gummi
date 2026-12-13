"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { BellIcon } from "../ui/Icons";
import {
  getNotifications,
  markNotificationsRead,
  type NotificationFeed,
} from "../../lib/api";
import { timeAgo } from "../../lib/format";

const CHECK_EVERY_MS = 60_000;

/** What's happened since you last looked: reviews, requests, offers and session changes. */
export default function NotificationBell() {
  const [feed, setFeed] = useState<NotificationFeed>({
    notifications: [],
    unread: 0,
  });
  const [open, setOpen] = useState(false);
  const menu = useRef<HTMLDivElement>(null);

  useEffect(() => {
    function refresh() {
      if (document.hidden) return;
      getNotifications()
        .then(setFeed)
        .catch(() => {});
    }
    refresh();
    const timer = setInterval(refresh, CHECK_EVERY_MS);
    document.addEventListener("visibilitychange", refresh);
    return () => {
      clearInterval(timer);
      document.removeEventListener("visibilitychange", refresh);
    };
  }, []);

  useEffect(() => {
    if (!open) return;
    function onClick(event: MouseEvent) {
      if (!menu.current?.contains(event.target as Node)) setOpen(false);
    }
    function onKey(event: KeyboardEvent) {
      if (event.key === "Escape") setOpen(false);
    }
    document.addEventListener("mousedown", onClick);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("mousedown", onClick);
      document.removeEventListener("keydown", onKey);
    };
  }, [open]);

  function markRead(id?: string) {
    markNotificationsRead(id)
      .then(setFeed)
      .catch(() => {});
  }

  return (
    <div ref={menu} className="sm:relative">
      <button
        type="button"
        onClick={() => setOpen((value) => !value)}
        aria-haspopup="menu"
        aria-expanded={open}
        aria-label={
          feed.unread > 0
            ? `Notifications, ${feed.unread} unread`
            : "Notifications"
        }
        className="btn btn-ghost btn-sm relative"
      >
        <BellIcon size={16} />
        {feed.unread > 0 && (
          <span className="absolute top-0.5 right-0.5 grid h-4 min-w-4 place-items-center rounded-full bg-brand px-1 text-[10px] font-semibold text-white tabular-nums">
            {feed.unread > 9 ? "9+" : feed.unread}
          </span>
        )}
      </button>

      {open && (
        <div
          role="menu"
          className="absolute inset-x-3 top-11 z-40 overflow-hidden rounded-lg border border-line bg-canvas shadow-[0_12px_32px_-12px_rgba(31,35,40,0.25)] sm:inset-x-auto sm:top-auto sm:right-0 sm:mt-1.5 sm:w-96"
        >
          <div className="flex items-center justify-between gap-3 border-b border-line px-3 py-2.5">
            <p className="text-sm font-semibold">Notifications</p>
            <span className="flex items-center gap-3">
              {feed.unread > 0 && (
                <button
                  type="button"
                  onClick={() => markRead()}
                  className="link text-xs"
                >
                  Mark all as read
                </button>
              )}
              <Link
                href="/settings/notifications"
                onClick={() => setOpen(false)}
                className="text-xs text-ink-3 hover:text-ink hover:underline"
              >
                Settings
              </Link>
            </span>
          </div>

          {feed.notifications.length === 0 ? (
            <p className="px-4 py-8 text-center text-sm text-ink-3">
              Nothing yet. Reviews, requests and offers will show up here.
            </p>
          ) : (
            <ul className="max-h-[26rem] divide-y divide-line overflow-y-auto">
              {feed.notifications.map((notification) => (
                <li key={notification.id}>
                  <Link
                    href={notification.link}
                    role="menuitem"
                    onClick={() => {
                      setOpen(false);
                      if (!notification.readAt) markRead(notification.id);
                    }}
                    className="flex gap-2.5 px-3 py-2.5 hover:bg-paper"
                  >
                    <span
                      aria-hidden="true"
                      className={`mt-1.5 h-2 w-2 shrink-0 rounded-full ${notification.readAt ? "bg-transparent" : "bg-brand"}`}
                    />
                    <span className="min-w-0 flex-1">
                      <span
                        className={`block text-sm leading-5 ${notification.readAt ? "text-ink-2" : "text-ink"}`}
                      >
                        {notification.message}
                      </span>
                      <span className="mt-0.5 block text-xs text-ink-3">
                        {timeAgo(notification.createdAt)}
                      </span>
                    </span>
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  );
}
