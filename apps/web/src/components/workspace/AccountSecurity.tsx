"use client";

import Link from "next/link";
import { useEffect, useState, type FormEvent } from "react";
import { account, keepSession, type AccountView } from "../../lib/api";
import { ROLE_LABELS, normalizeRole } from "../../lib/roles";
import { useStoredUser } from "../../lib/session";
import DownloadMyData from "./DownloadMyData";

const day = new Intl.DateTimeFormat("en-GB", {
  day: "numeric",
  month: "long",
  year: "numeric",
});
const moment = new Intl.DateTimeFormat("en-GB", {
  day: "numeric",
  month: "short",
  hour: "2-digit",
  minute: "2-digit",
});

/** Sign-in details, a password change that needs the current password, and sign out everywhere. */
export default function AccountSecurity() {
  const user = useStoredUser();
  const userId = user?.id;
  const [view, setView] = useState<AccountView | null>(null);
  const [loadError, setLoadError] = useState("");

  const [current, setCurrent] = useState("");
  const [next, setNext] = useState("");
  const [repeat, setRepeat] = useState("");
  const [saving, setSaving] = useState(false);
  const [passwordMessage, setPasswordMessage] = useState<{
    ok: boolean;
    text: string;
  } | null>(null);

  const [confirming, setConfirming] = useState(false);
  const [signingOut, setSigningOut] = useState(false);
  const [sessionMessage, setSessionMessage] = useState<{
    ok: boolean;
    text: string;
  } | null>(null);

  useEffect(() => {
    if (!userId) return;
    account
      .get()
      .then(setView)
      .catch((e: Error) => setLoadError(e.message));
  }, [userId]);

  if (!user) {
    return (
      <p className="mt-6 text-sm text-ink-2">
        <Link href="/login" className="link">
          Log in
        </Link>{" "}
        to manage your account.
      </p>
    );
  }
  if (loadError) return <p className="mt-6 text-sm text-danger">{loadError}</p>;
  if (!view) return <p className="mt-6 text-sm text-ink-3">Loading…</p>;

  async function changePassword(event: FormEvent) {
    event.preventDefault();
    setPasswordMessage(null);
    if (next !== repeat) {
      setPasswordMessage({ ok: false, text: "The new passwords don't match." });
      return;
    }
    setSaving(true);
    try {
      keepSession(await account.changePassword(current, next));
      setCurrent("");
      setNext("");
      setRepeat("");
      setView(await account.get());
      setPasswordMessage({
        ok: true,
        text: "Password changed. Your other sessions are signed out.",
      });
    } catch (e) {
      setPasswordMessage({
        ok: false,
        text: e instanceof Error ? e.message : "Couldn't change your password",
      });
    } finally {
      setSaving(false);
    }
  }

  async function signOutEverywhere() {
    setSigningOut(true);
    setSessionMessage(null);
    try {
      keepSession(await account.signOutEverywhere());
      setView(await account.get());
      setConfirming(false);
      setSessionMessage({
        ok: true,
        text: "Every other session is signed out.",
      });
    } catch (e) {
      setSessionMessage({
        ok: false,
        text:
          e instanceof Error
            ? e.message
            : "Couldn't sign out your other sessions",
      });
    } finally {
      setSigningOut(false);
    }
  }

  return (
    <div className="mt-6 space-y-6">
      <section className="rounded-lg border border-line">
        <dl className="divide-y divide-line text-sm">
          {[
            ["Name", view.fullName],
            ["Email", view.email],
            ["Role", ROLE_LABELS[normalizeRole(view.role)]],
            ["Joined", day.format(new Date(view.joinedAt))],
          ].map(([label, value]) => (
            <div
              key={label}
              className="flex flex-wrap justify-between gap-x-4 gap-y-0.5 px-4 py-3"
            >
              <dt className="text-ink-3">{label}</dt>
              <dd className="min-w-0 break-words font-medium">{value}</dd>
            </div>
          ))}
        </dl>
      </section>

      <section className="rounded-lg border border-line p-4">
        <h2 className="text-sm font-semibold">Password</h2>
        <p className="mt-1 text-xs text-ink-3">
          {view.passwordChangedAt
            ? `Last changed ${moment.format(new Date(view.passwordChangedAt))}`
            : "Not changed since you joined"}
        </p>
        <form onSubmit={changePassword} className="mt-4 grid gap-3 sm:max-w-sm">
          <div>
            <label htmlFor="current-password" className="label">
              Current password
            </label>
            <input
              id="current-password"
              type="password"
              autoComplete="current-password"
              className="input"
              value={current}
              onChange={(e) => setCurrent(e.target.value)}
              required
            />
          </div>
          <div>
            <label htmlFor="new-password" className="label">
              New password
            </label>
            <input
              id="new-password"
              type="password"
              autoComplete="new-password"
              className="input"
              minLength={8}
              maxLength={72}
              value={next}
              onChange={(e) => setNext(e.target.value)}
              required
            />
            <p className="mt-1 text-xs text-ink-3">8 to 72 characters.</p>
          </div>
          <div>
            <label htmlFor="repeat-password" className="label">
              New password again
            </label>
            <input
              id="repeat-password"
              type="password"
              autoComplete="new-password"
              className="input"
              value={repeat}
              onChange={(e) => setRepeat(e.target.value)}
              required
            />
          </div>
          <div className="flex flex-wrap items-center gap-3">
            <button
              type="submit"
              className="btn btn-primary btn-sm"
              disabled={saving}
            >
              {saving ? "Changing…" : "Change password"}
            </button>
            <Link
              href="/forgot-password"
              className="text-xs text-ink-3 hover:text-ink"
            >
              Forgot it?
            </Link>
          </div>
          {passwordMessage && (
            <p
              role="status"
              className={`text-xs ${passwordMessage.ok ? "text-ok" : "text-danger"}`}
            >
              {passwordMessage.text}
            </p>
          )}
        </form>
      </section>

      <section className="rounded-lg border border-line p-4">
        <h2 className="text-sm font-semibold">Sessions</h2>
        <p className="mt-1 text-sm text-ink-2">
          Signed in on a shared or lost device? Sign out everywhere else. You
          stay signed in here.
        </p>
        {view.signedOutEverywhereAt && (
          <p className="mt-1 text-xs text-ink-3">
            Last signed out everywhere{" "}
            {moment.format(new Date(view.signedOutEverywhereAt))}
          </p>
        )}
        <div className="mt-3 flex flex-wrap items-center gap-2">
          {confirming ? (
            <>
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={signOutEverywhere}
                disabled={signingOut}
              >
                {signingOut ? "Signing out…" : "Yes, sign out other sessions"}
              </button>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => setConfirming(false)}
              >
                Cancel
              </button>
            </>
          ) : (
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => setConfirming(true)}
            >
              Sign out everywhere else
            </button>
          )}
        </div>
        {sessionMessage && (
          <p
            role="status"
            className={`mt-2 text-xs ${sessionMessage.ok ? "text-ok" : "text-danger"}`}
          >
            {sessionMessage.text}
          </p>
        )}
      </section>

      <DownloadMyData />

      <p className="text-xs text-ink-3">
        Choose what notifies you in{" "}
        <Link href="/settings/notifications" className="link">
          notification settings
        </Link>
        .
      </p>
    </div>
  );
}
