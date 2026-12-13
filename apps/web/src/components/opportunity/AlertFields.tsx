"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { opportunityAlerts } from "../../lib/api";
import { CAREER_CATEGORIES } from "../../lib/format";
import { canBuild, useStoredUser } from "../../lib/session";

/**
 * The fields a Member or Expert wants to hear about. A new role in one of them is announced only
 * to the people who could apply to it right away.
 */
export default function AlertFields() {
  const user = useStoredUser();
  const userId = user && canBuild(user.role) ? user.id : undefined;
  const [careers, setCareers] = useState<string[] | null>(null);
  const [max, setMax] = useState(4);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!userId) return;
    opportunityAlerts
      .get()
      .then((view) => {
        setCareers(view.careers);
        setMax(view.maxCareers);
      })
      .catch(() => setCareers(null));
  }, [userId]);

  if (!userId || careers === null) return null;

  async function toggle(value: string) {
    if (!careers) return;
    const next = careers.includes(value)
      ? careers.filter((c) => c !== value)
      : [...careers, value];
    setSaving(true);
    setError("");
    try {
      const view = await opportunityAlerts.set(next);
      setCareers(view.careers);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't save your alerts");
    } finally {
      setSaving(false);
    }
  }

  const full = careers.length >= max;

  return (
    <section className="mt-8 rounded-lg border border-line p-4">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="text-sm font-semibold">Alerts</h2>
        <p className="text-xs text-ink-3">
          {careers.length === 0 ? "Off" : `${careers.length} of ${max} fields`}
        </p>
      </div>
      <p className="mt-1 text-sm text-ink-2">
        When a role is posted in a field you follow and you could apply right
        away, we&apos;ll tell you. You can quieten these in{" "}
        <Link href="/settings/notifications" className="link">
          notification settings
        </Link>
        .
      </p>
      <ul className="mt-3 flex flex-wrap gap-2" aria-label="Fields to follow">
        {CAREER_CATEGORIES.map(({ value, label }) => {
          const on = careers.includes(value);
          return (
            <li key={value}>
              <button
                type="button"
                aria-pressed={on}
                disabled={saving || (!on && full)}
                onClick={() => toggle(value)}
                className={`rounded-md border px-2.5 py-1 text-xs transition-colors disabled:opacity-50 ${
                  on
                    ? "border-ink bg-ink text-canvas"
                    : "border-line text-ink-2 hover:bg-paper-2"
                }`}
              >
                {label}
              </button>
            </li>
          );
        })}
      </ul>
      {error && (
        <p className="mt-2 text-xs text-danger" role="alert">
          {error}
        </p>
      )}
    </section>
  );
}
