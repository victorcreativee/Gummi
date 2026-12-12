"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { createProject } from "../../../lib/api";
import { canStartProjects, useStoredUser } from "../../../lib/session";
import { useAccess } from "../../../lib/access";
import ProfessionalGate from "../../../components/ui/ProfessionalGate";
import CareerPicker from "../../../components/project/CareerPicker";

const DESCRIPTION_MIN = 30;

export default function NewProjectPage() {
  const router = useRouter();
  const user = useStoredUser();
  const { ready, professional } = useAccess();
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [neededRoles, setNeededRoles] = useState("");
  const [careers, setCareers] = useState<string[]>([]);
  const [teamSize, setTeamSize] = useState(4);
  const [leadRole, setLeadRole] = useState("");
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  const crumb = (
    <span>
      <Link href="/projects" className="text-ink-3 hover:text-ink">
        Projects
      </Link>
      <span className="text-ink-3"> / </span>New
    </span>
  );

  if (!user || !canStartProjects(user.role)) {
    return (
      <WorkspaceShell active="projects" title={crumb}>
        <main className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">
            {user
              ? "Partners back projects rather than run them"
              : "Log in to start a project"}
          </h1>
          <p className="mt-2 text-sm text-ink-2">
            {user
              ? "Browse teams and see how they deliver."
              : "Members, Experts and Organizations can start one."}
          </p>
          <Link
            href={user ? "/projects" : "/login"}
            className="btn btn-primary mt-6"
          >
            {user ? "Browse projects" : "Log in"}
          </Link>
        </main>
      </WorkspaceShell>
    );
  }

  if (ready && !professional) {
    return (
      <WorkspaceShell active="projects" title={crumb}>
        <main className="page-form">
          <ProfessionalGate unlocks="start a project and lead a team" />
        </main>
      </WorkspaceShell>
    );
  }

  const isOrganization = user.role === "ORGANIZATION";

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (description.trim().length < DESCRIPTION_MIN) {
      setMessage(
        `Say a little more about the project (at least ${DESCRIPTION_MIN} characters).`,
      );
      return;
    }

    setSaving(true);
    setMessage("");
    try {
      const project = await createProject({
        title,
        description,
        neededRoles: neededRoles || undefined,
        careers,
        teamSize,
        leadRole: leadRole || undefined,
      });
      router.push(`/projects/${project.id}`);
    } catch (error) {
      setMessage(
        error instanceof Error ? error.message : "Could not start the project",
      );
      setSaving(false);
    }
  }

  return (
    <WorkspaceShell active="projects" title={crumb}>
      <main className="page-form">
        <Link href="/projects" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All projects
        </Link>

        <h1 className="mt-6 text-3xl font-semibold tracking-tight">
          Start a project
        </h1>
        <p className="mt-2 text-sm text-ink-2">
          Describe what you&apos;ll build and who you need. People ask to join,
          Gummi suggests proven people you can invite, and you choose your team.
        </p>

        <form onSubmit={handleSubmit} className="mt-8 space-y-6">
          <div>
            <label htmlFor="title" className="label">
              Project name
            </label>
            <input
              id="title"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              required
              maxLength={160}
              placeholder="SMS bookings for local salons"
              className="input"
            />
          </div>

          <div>
            <label htmlFor="description" className="label">
              What you&apos;ll build
            </label>
            <textarea
              id="description"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              required
              maxLength={2000}
              rows={5}
              placeholder="The problem, who it's for, and what done looks like."
              className="textarea"
            />
            <p className="hint">
              {description.trim().length < DESCRIPTION_MIN
                ? `At least ${DESCRIPTION_MIN} characters.`
                : `${description.trim().length} / 2000`}
            </p>
          </div>

          <div>
            <label htmlFor="neededRoles" className="label">
              Roles you need{" "}
              <span className="font-normal text-ink-3">(optional)</span>
            </label>
            <input
              id="neededRoles"
              value={neededRoles}
              onChange={(e) => setNeededRoles(e.target.value)}
              maxLength={255}
              placeholder="Backend Developer, UI Designer"
              className="input"
            />
            <p className="hint">
              Separate roles with commas. Gummi matches these words against
              people&apos;s work.
            </p>
          </div>

          <CareerPicker value={careers} onChange={setCareers} />

          <div className="grid gap-6 sm:grid-cols-2">
            <div>
              <label htmlFor="teamSize" className="label">
                Team size
              </label>
              <select
                id="teamSize"
                value={teamSize}
                onChange={(e) => setTeamSize(Number(e.target.value))}
                className="input"
              >
                {Array.from({ length: 11 }, (_, i) => i + 2).map((size) => (
                  <option key={size} value={size}>
                    {size} people
                  </option>
                ))}
              </select>
              <p className="hint">Including you.</p>
            </div>
            <div>
              <label htmlFor="leadRole" className="label">
                Your role{" "}
                <span className="font-normal text-ink-3">(optional)</span>
              </label>
              <input
                id="leadRole"
                value={leadRole}
                onChange={(e) => setLeadRole(e.target.value)}
                maxLength={80}
                placeholder={isOrganization ? "Sponsor" : "Lead"}
                className="input"
              />
            </div>
          </div>

          {message && (
            <p
              role="alert"
              className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
            >
              {message}
            </p>
          )}

          <div className="flex justify-end gap-2 border-t border-line pt-6">
            <Link href="/projects" className="btn btn-ghost">
              Cancel
            </Link>
            <button disabled={saving} className="btn btn-primary">
              {saving ? "Starting…" : "Start project"}
            </button>
          </div>
        </form>
      </main>
    </WorkspaceShell>
  );
}
