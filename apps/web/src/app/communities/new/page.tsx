"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import ProfessionalGate from "../../../components/ui/ProfessionalGate";
import { DetailCrumb } from "../../../components/ui/Detail";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { communities } from "../../../lib/api";
import { useAccess } from "../../../lib/access";
import { CAREER_CATEGORIES } from "../../../lib/format";
import { useStoredUser } from "../../../lib/session";

export default function NewCommunityPage() {
  const router = useRouter();
  const user = useStoredUser();
  const { ready, member, careers } = useAccess();
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [career, setCareer] = useState("");
  const [city, setCity] = useState("");
  const [open, setOpen] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");
  const crumb = <DetailCrumb href="/communities" section="Communities" title="New" />;
  const allowed = user && (user.role === "EXPERT" || user.role === "ORGANIZATION" || (member && careers.length > 0));

  async function submit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    try {
      const community = await communities.create({ name, description, career: career || undefined, city: city || undefined, open });
      router.push(`/communities/${community.id}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not start the community");
      setSaving(false);
    }
  }

  return (
    <WorkspaceShell active="communities" title={crumb}>
      <main className="page-form">
        <Link href="/communities" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All communities
        </Link>
        <h1 className="mt-6 font-serif text-4xl tracking-tight">Start a community</h1>
        <p className="mt-2 text-ink-2">A place for people who do the same work, live in the same city, or want the same thing.</p>

        {!user ? (
          <p className="mt-8 text-sm">
            <Link href="/login" className="link font-medium">
              Log in
            </Link>{" "}
            to start a community.
          </p>
        ) : ready && !allowed ? (
          <div className="mt-8">
            <ProfessionalGate unlocks="start a community" />
          </div>
        ) : ready ? (
          <form onSubmit={submit} className="mt-8 space-y-6">
            <div>
              <label htmlFor="name" className="label">
                Name
              </label>
              <input id="name" value={name} onChange={(e) => setName(e.target.value)} required maxLength={80} placeholder="Kigali motion designers" className="input" />
            </div>
            <div>
              <label htmlFor="description" className="label">
                What it&apos;s for
              </label>
              <textarea
                id="description"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                required
                minLength={20}
                maxLength={1000}
                rows={4}
                placeholder="Who should join, what you'll share, and how people should treat each other here."
                className="textarea"
              />
            </div>
            <div className="grid gap-6 sm:grid-cols-2">
              <div>
                <label htmlFor="career" className="label">
                  Career <span className="font-normal text-ink-3">(optional)</span>
                </label>
                <select id="career" value={career} onChange={(e) => setCareer(e.target.value)} className="input">
                  <option value="">Every career</option>
                  {CAREER_CATEGORIES.map((c) => (
                    <option key={c.value} value={c.value}>
                      {c.label}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label htmlFor="city" className="label">
                  City <span className="font-normal text-ink-3">(optional)</span>
                </label>
                <input id="city" value={city} onChange={(e) => setCity(e.target.value)} maxLength={80} placeholder="Kigali" className="input" />
              </div>
            </div>
            <fieldset>
              <legend className="label">Who can join</legend>
              <div className="grid gap-2 sm:grid-cols-2">
                {[
                  { value: true, label: "Anyone", detail: "People join straight away." },
                  { value: false, label: "People I approve", detail: "They ask, and you decide. Posts stay members-only." },
                ].map((option) => (
                  <label
                    key={option.label}
                    className={`cursor-pointer rounded-md border px-3 py-2.5 ${open === option.value ? "border-brand bg-brand-soft" : "border-line hover:bg-paper"}`}
                  >
                    <input type="radio" name="open" checked={open === option.value} onChange={() => setOpen(option.value)} className="sr-only" />
                    <span className="block text-sm font-medium">{option.label}</span>
                    <span className="block text-xs text-ink-3">{option.detail}</span>
                  </label>
                ))}
              </div>
            </fieldset>
            {message && (
              <p role="alert" className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
                {message}
              </p>
            )}
            <div className="flex justify-end gap-2 border-t border-line pt-6">
              <Link href="/communities" className="btn btn-ghost">
                Cancel
              </Link>
              <button disabled={saving} className="btn btn-primary">
                {saving ? "Starting…" : "Start the community"}
              </button>
            </div>
          </form>
        ) : null}
      </main>
    </WorkspaceShell>
  );
}
