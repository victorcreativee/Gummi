"use client";

import Link from "next/link";
import { useState } from "react";
import { communities, type CommunityView } from "../../lib/api";

/** For the owner and moderators: how it's going, who's in, rules, and keeping order. */
export default function ManagePanel({
  view,
  act,
}: {
  view: CommunityView;
  act: (action: () => Promise<CommunityView>) => Promise<boolean>;
}) {
  const c = view.community;
  const [open, setOpen] = useState(false);
  const [rules, setRules] = useState(c.rules || "");
  const [editingRules, setEditingRules] = useState(false);
  const insights = view.insights;
  const others = view.members.filter((m) => m.userId !== c.ownerId);

  return (
    <div className="rounded-lg border border-line">
      <div className="px-4 py-3">
        <p className="text-sm font-semibold">
          {view.owner ? "Run this community" : "You're a moderator"}
        </p>
        {insights && (
          <dl className="mt-2 grid grid-cols-3 gap-2 text-center">
            <Stat label="New members" value={insights.newMembers} />
            <Stat label="Posts" value={insights.posts} />
            <Stat label="People posting" value={insights.activePosters} />
          </dl>
        )}
        <p className="mt-1 text-xs text-ink-3">Last 30 days</p>
      </div>

      {view.owner && (
        <div className="border-t border-line px-4 py-3">
          <p className="text-xs font-medium text-ink-3">Rules</p>
          {editingRules ? (
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                if (await act(() => communities.setRules(c.id, rules)))
                  setEditingRules(false);
              }}
              className="mt-1 space-y-2"
            >
              <textarea
                value={rules}
                onChange={(e) => setRules(e.target.value)}
                maxLength={1000}
                rows={4}
                aria-label="Community rules"
                placeholder="Share your own work. Credit others. No spam or selling."
                className="textarea"
              />
              <div className="flex gap-2">
                <button type="submit" className="btn btn-primary btn-sm">
                  Save rules
                </button>
                <button
                  type="button"
                  onClick={() => setEditingRules(false)}
                  className="btn btn-ghost btn-sm"
                >
                  Cancel
                </button>
              </div>
            </form>
          ) : (
            <p className="mt-1 text-sm text-ink-2">
              {c.rules ? "People see them before joining. " : "No rules yet. "}
              <button
                type="button"
                onClick={() => setEditingRules(true)}
                className="link"
              >
                {c.rules ? "Edit" : "Write rules"}
              </button>
            </p>
          )}
        </div>
      )}

      <div className="border-t border-line px-4 py-3">
        <button
          type="button"
          onClick={() => setOpen((v) => !v)}
          aria-expanded={open}
          className="text-sm link"
        >
          {open ? "Hide members" : `Manage members (${others.length})`}
        </button>
        {open && (
          <ul className="mt-3 space-y-3">
            {others.length === 0 && (
              <li className="text-sm text-ink-3">
                Nobody else has joined yet.
              </li>
            )}
            {others.map((m) => {
              const canRemove = view.owner || !m.moderator;
              return (
                <li key={m.userId} className="text-sm">
                  <div className="flex items-center gap-2">
                    <Link
                      href={`/profile/${m.userId}`}
                      className="min-w-0 flex-1 truncate hover:underline"
                    >
                      {m.name}
                    </Link>
                    {m.moderator && (
                      <span className="text-xs text-ink-3">Moderator</span>
                    )}
                  </div>
                  <div className="mt-1 flex flex-wrap gap-x-3 gap-y-1 text-xs text-ink-3">
                    {view.owner && (
                      <button
                        type="button"
                        onClick={() =>
                          act(() =>
                            communities.setModerator(
                              c.id,
                              m.userId,
                              !m.moderator,
                            ),
                          )
                        }
                        className="hover:text-ink hover:underline"
                      >
                        {m.moderator ? "Stop moderating" : "Make moderator"}
                      </button>
                    )}
                    {canRemove && (
                      <>
                        <button
                          type="button"
                          onClick={() =>
                            window.confirm(
                              `Remove ${m.name}? They can join again.`,
                            ) &&
                            act(() =>
                              communities.removeMember(c.id, m.userId, false),
                            )
                          }
                          className="hover:text-ink hover:underline"
                        >
                          Remove
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            window.confirm(
                              `Remove ${m.name} and keep them out? They're told, and can't join or ask again.`,
                            ) &&
                            act(() =>
                              communities.removeMember(c.id, m.userId, true),
                            )
                          }
                          className="text-danger hover:underline"
                        >
                          Remove and keep out
                        </button>
                      </>
                    )}
                  </div>
                </li>
              );
            })}
          </ul>
        )}
      </div>

      {view.banned.length > 0 && (
        <div className="border-t border-line px-4 py-3">
          <p className="text-xs font-medium text-ink-3">Kept out</p>
          <ul className="mt-2 space-y-2">
            {view.banned.map((b) => (
              <li key={b.userId} className="flex items-center gap-2 text-sm">
                <span className="min-w-0 flex-1 truncate">{b.name}</span>
                <button
                  type="button"
                  onClick={() => act(() => communities.unban(c.id, b.userId))}
                  className="text-xs link"
                >
                  Let back in
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}

function Stat({ label, value }: { label: string; value: number }) {
  return (
    <div className="flex flex-col-reverse rounded-md bg-paper-2 px-2 py-2">
      <dt className="text-[11px] leading-tight text-ink-3">{label}</dt>
      <dd className="text-lg font-semibold tabular-nums">{value}</dd>
    </div>
  );
}
