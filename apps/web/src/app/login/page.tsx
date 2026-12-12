"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { loginUser } from "../../lib/api";
import { useRouter } from "next/navigation";
import AuthShell from "../../components/auth/AuthShell";

export default function LoginPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");

  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setLoading(true);
    setMessage("");

    try {
      const result = await loginUser({ email, password });

      localStorage.setItem("gummi_token", result.token);
      localStorage.setItem("gummi_user", JSON.stringify(result));

      router.push(result.admin ? "/admin" : "/home");
    } catch (error) {
      setMessage(
        error instanceof Error ? error.message : "Something went wrong"
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <AuthShell
      title="Welcome back"
      subtitle="Log in to continue building your proof profile."
      quote="Your work becomes your signal. Pick up where you left off."
      footer={
        <>
          New to Gummi?{" "}
          <a href="/register" className="link font-medium">
            Create an account
          </a>
        </>
      }
    >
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

        <div>
          <div className="flex items-baseline justify-between">
            <label htmlFor="password" className="label">
              Password
            </label>
            <Link href="/forgot-password" className="link text-xs">
              Forgot password?
            </Link>
          </div>
          <input
            id="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            type="password"
            autoComplete="current-password"
            placeholder="Your password"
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
          {loading ? "Opening your workspace…" : "Log in"}
        </button>
      </form>
    </AuthShell>
  );
}
