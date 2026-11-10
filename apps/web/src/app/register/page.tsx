"use client";

import { FormEvent, useState } from "react";
import { registerUser } from "../../lib/api";
import { useRouter } from "next/navigation";
import AuthShell from "../../components/auth/AuthShell";
import { Role, SIGNUP_ROLES } from "../../lib/roles";

export default function RegisterPage() {
  const router = useRouter();
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState<Role>("MEMBER");

  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setLoading(true);
    setMessage("");

    try {
      const result = await registerUser({ fullName, email, password, role });

      localStorage.setItem("gummi_token", result.token);
      localStorage.setItem("gummi_user", JSON.stringify(result));

      router.push("/welcome");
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
      title="Create your proof profile"
      subtitle="Free to join. Add your skills, share real work, and let it speak for you."
      quote="No empty certificates. Just the things you've actually made."
      footer={
        <>
          Already have an account?{" "}
          <a href="/login" className="link font-medium">
            Log in
          </a>
        </>
      }
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        <fieldset>
          <legend className="label">I&apos;m joining as</legend>
          <div className="grid gap-2">
            {SIGNUP_ROLES.map((option) => (
              <label
                key={option.value}
                className={`flex cursor-pointer items-start gap-3 rounded-md border px-3 py-2.5 ${
                  role === option.value
                    ? "border-brand bg-brand-soft"
                    : "border-line hover:bg-paper"
                }`}
              >
                <input
                  type="radio"
                  name="role"
                  value={option.value}
                  checked={role === option.value}
                  onChange={() => setRole(option.value)}
                  className="mt-1 accent-[var(--brand)]"
                />
                <span>
                  <span className="block text-sm font-medium">{option.label}</span>
                  <span className="block text-xs text-ink-2">
                    {option.description}
                  </span>
                </span>
              </label>
            ))}
          </div>
          <p className="hint mt-2">
            Experienced professional? Join as a Member, then become a Professional in your career by
            showing your work. Expert status is earned from there.
          </p>
        </fieldset>

        <div>
          <label htmlFor="fullName" className="label">
            {role === "MEMBER" ? "Full name" : "Name of your organization"}
          </label>
          <input
            id="fullName"
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
            required
            autoComplete={role === "MEMBER" ? "name" : "organization"}
            placeholder={role === "MEMBER" ? "Amani Uwase" : "Kigali Studio"}
            className="input h-10"
          />
        </div>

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
          <label htmlFor="password" className="label">
            Password
          </label>
          <input
            id="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            type="password"
            minLength={8}
            autoComplete="new-password"
            placeholder="At least 8 characters"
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
          {loading ? "Creating your profile…" : "Create account"}
        </button>
      </form>
    </AuthShell>
  );
}
