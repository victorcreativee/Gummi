"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { notificationSettings, type NotificationSettings } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

export default function NotificationSettingsForm() {
  const user = useStoredUser();
  const [settings, setSettings] = useState<NotificationSettings | null>(null);
  const [busy, setBusy] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    if (!user) return;
    notificationSettings
      .get()
      .then(setSettings)
      .catch((e) =>
        setError(
          e instanceof Error ? e.message : "Couldn't load your settings",
        ),
      );
  }, [user]);

  async function save(
    key: string,
    action: () => Promise<NotificationSettings>,
  ) {
    setBusy(key);
    setError("");
    try {
      setSettings(await action());
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't save that");
    } finally {
      setBusy("");
    }
  }

  if (!user) {
    return (
      <p className="mt-8 text-sm text-ink-2">
        <Link href="/login" className="link">
          Log in
        </Link>{" "}
        to change your notifications.
      </p>
    );
  }
  if (!settings)
    return error ? <p className="mt-8 text-sm text-danger">{error}</p> : null;

  return (
    <div className="mt-8 space-y-10">
      <ul className="divide-y divide-line rounded-lg border border-line">
        {settings.kinds.map((k) => (
          <li key={k.kind} className="flex items-center gap-4 px-4 py-3">
            <div className="min-w-0 flex-1">
              <p className="text-sm font-medium">{k.label}</p>
              <p className="text-xs text-ink-3">{k.detail}</p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={k.on}
              aria-label={k.label}
              disabled={busy === k.kind}
              onClick={() =>
                save(k.kind, () => notificationSettings.setKind(k.kind, !k.on))
              }
              className={`relative h-6 w-10 shrink-0 rounded-full border transition-colors ${
                k.on ? "border-brand bg-brand" : "border-line bg-paper-2"
              }`}
            >
              <span
                aria-hidden="true"
                className={`absolute top-0.5 h-4.5 w-4.5 rounded-full shadow-sm transition-[left] ${k.on ? "left-[18px] bg-canvas" : "left-0.5 bg-ink-3"}`}
              />
            </button>
          </li>
        ))}
      </ul>

      <section>
        <h2 className="text-sm font-semibold">Muted communities</h2>
        {settings.mutedCommunities.length === 0 ? (
          <p className="mt-2 text-sm text-ink-3">
            None. To quieten one community, open it and choose Mute.
          </p>
        ) : (
          <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
            {settings.mutedCommunities.map((c) => (
              <li
                key={c.communityId}
                className="flex items-center gap-3 px-4 py-3 text-sm"
              >
                <Link
                  href={`/communities/${c.communityId}`}
                  className="min-w-0 flex-1 truncate hover:underline"
                >
                  {c.name}
                </Link>
                <button
                  type="button"
                  disabled={busy === c.communityId}
                  onClick={() =>
                    save(c.communityId, () =>
                      notificationSettings.muteCommunity(c.communityId, false),
                    )
                  }
                  className="btn btn-ghost btn-sm"
                >
                  Unmute
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>
      {error && <p className="text-sm text-danger">{error}</p>}
    </div>
  );
}
