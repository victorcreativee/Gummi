"use client";

import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import Modal from "../ui/Modal";
import { updateProject, type Project } from "../../lib/api";
import CareerPicker from "./CareerPicker";

const DESCRIPTION_MIN = 30;

/** The lead can change the pitch, roles and team size until the project is completed. */
export default function EditProjectButton({ project }: { project: Project }) {
  const [open, setOpen] = useState(false);

  return (
    <>
      <button type="button" onClick={() => setOpen(true)} className="btn btn-secondary btn-sm">
        Edit project
      </button>
      <Modal
        open={open}
        onClose={() => setOpen(false)}
        title="Edit project"
        description="Changes show to everyone browsing projects."
        width="max-w-2xl"
      >
        {open && <EditProjectForm project={project} onDone={() => setOpen(false)} />}
      </Modal>
    </>
  );
}

function EditProjectForm({ project, onDone }: { project: Project; onDone: () => void }) {
  const router = useRouter();
  const [title, setTitle] = useState(project.title);
  const [description, setDescription] = useState(project.description || "");
  const [neededRoles, setNeededRoles] = useState(project.neededRoles || "");
  const [careers, setCareers] = useState<string[]>(project.careers ?? []);
  const [teamSize, setTeamSize] = useState(project.teamSize);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  // The team can't shrink below the people already on it.
  const smallest = Math.max(2, project.memberCount);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (description.trim().length < DESCRIPTION_MIN) {
      setMessage(`Say a little more about the project (at least ${DESCRIPTION_MIN} characters).`);
      return;
    }
    setSaving(true);
    setMessage("");
    try {
      await updateProject(project.id, {
        title,
        description,
        neededRoles: neededRoles || undefined,
        careers,
        teamSize,
      });
      onDone();
      router.refresh();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not save the project");
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      <div>
        <label htmlFor="editTitle" className="label">
          Project name
        </label>
        <input
          id="editTitle"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
          maxLength={160}
          className="input"
        />
      </div>

      <div>
        <label htmlFor="editDescription" className="label">
          What you&apos;ll build
        </label>
        <textarea
          id="editDescription"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          required
          maxLength={2000}
          rows={5}
          className="textarea"
        />
        <p className="hint">{description.trim().length} / 2000</p>
      </div>

      <div className="grid gap-5 sm:grid-cols-[1fr_180px]">
        <div>
          <label htmlFor="editRoles" className="label">
            Roles you need <span className="font-normal text-ink-3">(optional)</span>
          </label>
          <input
            id="editRoles"
            value={neededRoles}
            onChange={(e) => setNeededRoles(e.target.value)}
            maxLength={255}
            placeholder="Backend Developer, UI Designer"
            className="input"
          />
          <p className="hint">Separate roles with commas. Clear it once you&apos;re set.</p>
        </div>
        <CareerPicker id="editCareers" value={careers} onChange={setCareers} />
        <div>
          <label htmlFor="editTeamSize" className="label">
            Team size
          </label>
          <select
            id="editTeamSize"
            value={teamSize}
            onChange={(e) => setTeamSize(Number(e.target.value))}
            className="input"
          >
            {Array.from({ length: 13 - smallest }, (_, i) => i + smallest).map((size) => (
              <option key={size} value={size}>
                {size} people
              </option>
            ))}
          </select>
          <p className="hint">
            {project.memberCount} on the team now.
          </p>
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

      <div className="flex justify-end gap-2 border-t border-line pt-4">
        <button type="button" onClick={onDone} className="btn btn-ghost">
          Cancel
        </button>
        <button disabled={saving} className="btn btn-primary">
          {saving ? "Saving…" : "Save changes"}
        </button>
      </div>
    </form>
  );
}
