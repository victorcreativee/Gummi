"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import AuthShell from "./AuthShell";
import { resetPassword } from "../../lib/api";
import { signOut } from "../../lib/session";

const MIN_LENGTH = 8;
const QUOTE = "A fresh start, and all your work exactly where you left it.";

export default function ResetPasswordForm({ token }: { token: string }) {
  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [done, setDone] = useState(false);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (password.length < MIN_LENGTH) {
      setMessage(`Use at least ${MIN_LENGTH} characters.`);
      return;
    }
    if (password !== confirm) {
      setMessage("The two passwords don't match.");
      return;
    }

    setLoading(true);
    setMessage("");
    try {
      await resetPassword(token, password);
      // Whoever was signed in on this browser logs in again with the new password.
      signOut();
      setDone(true);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
    } finally {
      setLoading(false);
    }
  }

  if (!token) {
    return (
      <AuthShell
        title="This link is incomplete"
        subtitle="Open the link from your email again, or ask for a new one."
        quote={QUOTE}
        footer={
          <Link href="/login" className="link font-medium">
            Back to log in
          </Link>
        }
      >
        <Link href="/forgot-password" className="btn btn-primary h-10 w-full">
          Get a new link
        </Link>
      </AuthShell>
    );
  }

  if (done) {
    return (
      <AuthShell
        title="Password changed"
        subtitle="You can now log in with your new password."
        quote={QUOTE}
        footer={
          <Link href="/" className="link font-medium">
            Back to home
          </Link>
        }
      >
        <Link href="/login" className="btn btn-primary h-10 w-full">
          Log in
        </Link>
      </AuthShell>
    );
  }

  return (
    <AuthShell
      title="Choose a new password"
      subtitle={`Use at least ${MIN_LENGTH} characters that you don't use anywhere else.`}
      quote={QUOTE}
      footer={
        <Link href="/login" className="link font-medium">
          Back to log in
        </Link>
      }
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label htmlFor="password" className="label">
            New password
          </label>
          <input
            id="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            type="password"
            autoComplete="new-password"
            maxLength={72}
            className="input h-10"
          />
        </div>
        <div>
          <label htmlFor="confirm" className="label">
            Confirm it
          </label>
          <input
            id="confirm"
            value={confirm}
            onChange={(e) => setConfirm(e.target.value)}
            required
            type="password"
            autoComplete="new-password"
            maxLength={72}
            className="input h-10"
          />
        </div>

        {message && (
          <div
            role="alert"
            className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
          >
            {message}
            {message.includes("new one") && (
              <>
                {" "}
                <Link href="/forgot-password" className="font-medium underline underline-offset-2">
                  Get a new link
                </Link>
              </>
            )}
          </div>
        )}

        <button disabled={loading} className="btn btn-primary h-10 w-full">
          {loading ? "Saving…" : "Save new password"}
        </button>
      </form>
    </AuthShell>
  );
}
