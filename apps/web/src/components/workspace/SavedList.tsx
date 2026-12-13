"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import EmptyPanel from "../ui/EmptyPanel";
import { saved, type SavedItem, type SavedKind } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

const KINDS: { kind: SavedKind; label: string }[] = [
  { kind: "OPPORTUNITY", label: "Opportunities" },
  { kind: "CHALLENGE", label: "Challenges" },
  { kind: "PROJECT", label: "Projects" },
  { kind: "VENTURE", label: "Ventures" },
  { kind: "SESSION", label: "Sessions" },
  { kind: "PROOF", label: "Proofs" },
  { kind: "PERSON", label: "People" },
];

const day = new Intl.DateTimeFormat("en-GB", {
  day: "numeric",
  month: "short",
});

/** The signed-in person's saved things, grouped by kind, newest first. */
export default function SavedList() {
  const user = useStoredUser();
  const userId = user?.id;
  const [items, setItems] = useState<SavedItem[] | null>(null);
  const [filter, setFilter] = useState<SavedKind | "ALL">("ALL");
  const [error, setError] = useState("");

  useEffect(() => {
    if (!userId) return;
    saved
      .mine()
      .then(setItems)
      .catch((e: Error) => setError(e.message));
  }, [userId]);

  if (!user) {
    return (
      <p className="mt-6 text-sm text-ink-2">
        <Link href="/login" className="link">
          Log in
        </Link>{" "}
        to see what you&apos;ve saved.
      </p>
    );
  }
  if (error) return <p className="mt-6 text-sm text-danger">{error}</p>;
  if (!items) return <p className="mt-6 text-sm text-ink-3">Loading…</p>;
  if (items.length === 0) {
    return (
      <div className="mt-6">
        <EmptyPanel title="Nothing saved yet">
          Use Save on an opportunity, challenge, project, venture, session,
          proof or profile to keep it here.
        </EmptyPanel>
      </div>
    );
  }

  async function remove(item: SavedItem) {
    try {
      await saved.remove(item.kind, item.targetId);
      setItems((list) => (list ?? []).filter((i) => i.id !== item.id));
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't remove this");
    }
  }

  const present = KINDS.filter((k) => items.some((i) => i.kind === k.kind));
  // Removing the last of a kind leaves nothing to filter by, so fall back to everything.
  const active = present.some((k) => k.kind === filter) ? filter : "ALL";
  const shown =
    active === "ALL" ? items : items.filter((i) => i.kind === active);
  const groups = present
    .map((k) => ({ ...k, items: shown.filter((i) => i.kind === k.kind) }))
    .filter((g) => g.items.length > 0);

  return (
    <div className="mt-6">
      {present.length > 1 && (
        <div className="flex flex-wrap gap-2" role="group" aria-label="Show">
          {[{ kind: "ALL" as const, label: "All" }, ...present].map(
            ({ kind, label }) => (
              <button
                key={kind}
                type="button"
                aria-pressed={active === kind}
                onClick={() => setFilter(kind)}
                className={`rounded-md border px-2.5 py-1 text-sm ${
                  active === kind
                    ? "border-ink bg-ink text-canvas"
                    : "border-line text-ink-2 hover:bg-paper-2"
                }`}
              >
                {label}
              </button>
            ),
          )}
        </div>
      )}

      {groups.map((group) => (
        <section key={group.kind} className="mt-6">
          <h2 className="text-sm font-semibold">
            {group.label}{" "}
            <span className="font-normal text-ink-3">{group.items.length}</span>
          </h2>
          <ul className="mt-2 divide-y divide-line rounded-lg border border-line">
            {group.items.map((item) => (
              <li
                key={item.id}
                className="flex items-center justify-between gap-3 px-4 py-3"
              >
                <Link
                  href={item.link}
                  className="min-w-0 flex-1 hover:underline"
                >
                  <span className="block truncate text-sm font-medium">
                    {item.title}
                  </span>
                  <span className="text-xs text-ink-3">
                    Saved {day.format(new Date(item.savedAt))}
                  </span>
                </Link>
                <button
                  type="button"
                  onClick={() => remove(item)}
                  className="btn btn-ghost btn-sm shrink-0"
                  aria-label={`Remove ${item.title}`}
                >
                  Remove
                </button>
              </li>
            ))}
          </ul>
        </section>
      ))}
    </div>
  );
}
