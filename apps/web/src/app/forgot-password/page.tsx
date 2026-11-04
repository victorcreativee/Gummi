"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import AuthShell from "../../components/auth/AuthShell";
import { requestPasswordReset } from "../../lib/api";

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState("");
  const [sent, setSent] = useState(false);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setLoading(true);
    setMessage("");
    try {
      await requestPasswordReset(email);
      setSent(true);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
    } finally {
      setLoading(false);
    }
  }

  return (
    <AuthShell
      title={sent ? "Check your email" : "Reset your password"}
      subtitle={
        sent
          ? `If ${email} has a Gummi account, a reset link is on its way. It works for 30 minutes.`
          : "Enter your account's email and we'll send you a link to choose a new password."
      }
      quote="Your work is still here. Let's get you back to it."
      footer={
        <>
          Remembered it?{" "}
          <Link href="/login" className="link font-medium">
            Back to log in
          </Link>
        </>
      }
    >
      {sent ? (
        <div className="space-y-4">
          <p className="rounded-md bg-paper px-3 py-2.5 text-sm leading-6 text-ink-2">
            Nothing after a few minutes? Check your spam folder, or make sure you used the email you
            signed up with.
          </p>
          <button
            type="button"
            onClick={() => setSent(false)}
            className="btn btn-secondary h-10 w-full"
          >
            Try another email
          </button>
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label htmlFor="email" className="label">
              Email
            </label>
            <input
              id="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              type="email"
              autoComplete="email"
              placeholder="you@example.com"
              className="input h-10"
            />
          </div>

          {message && (
            <p
              role="alert"
              className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
            >
              {message}
            </p>
          )}

          <button disabled={loading} className="btn btn-primary h-10 w-full">
            {loading ? "Sending…" : "Send reset link"}
          </button>
        </form>
      )}
    </AuthShell>
  );
}
