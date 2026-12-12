"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import CareerPicker from "../project/CareerPicker";
import { ventures, type Project, type VentureInput, type VentureStage } from "../../lib/api";
import { VENTURE_STAGES as STAGES } from "../../lib/format";


/** Launching a venture from a completed project, or editing one. */
export default function VentureForm({
  ventureId,
  initial,
  projectId,
}: {
  ventureId?: string;
  initial?: VentureInput;
  projectId?: string;
}) {
  const router = useRouter();
  const [projects, setProjects] = useState<Project[] | null>(ventureId ? [] : null);
  const [chosenProject, setChosenProject] = useState(projectId ?? "");
  const [name, setName] = useState(initial?.name ?? "");
  const [tagline, setTagline] = useState(initial?.tagline ?? "");
  const [story, setStory] = useState(initial?.story ?? "");
  const [careers, setCareers] = useState<string[]>(initial?.careers ?? []);
  const [stage, setStage] = useState<VentureStage>(initial?.stage ?? "PROTOTYPE");
  const [website, setWebsite] = useState(initial?.website ?? "");
  const [lookingFor, setLookingFor] = useState(initial?.lookingFor ?? "");
  const [seeking, setSeeking] = useState(initial?.seekingFunding ?? false);
  const [amount, setAmount] = useState(initial?.fundingAmount ? String(initial.fundingAmount) : "");
  const [currency, setCurrency] = useState(initial?.fundingCurrency ?? "USD");
  const [use, setUse] = useState(initial?.fundingUse ?? "");
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  useEffect(() => {
    if (ventureId) return;
    ventures
      .launchable()
      .then((found) => {
        setProjects(found);
        setChosenProject((current) => current || found[0]?.id || "");
      })
      .catch(() => setProjects([]));
  }, [ventureId]);

  async function save(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    const data: VentureInput = {
      projectId: ventureId ? undefined : chosenProject,
      name,
      tagline,
      story,
      careers,
      stage,
      website: website || undefined,
      lookingFor: lookingFor || undefined,
      seekingFunding: seeking,
      fundingAmount: seeking && amount ? Number(amount) : undefined,
      fundingCurrency: seeking && amount ? currency : undefined,
      fundingUse: seeking ? use || undefined : undefined,
    };
    try {
      const saved = ventureId ? await ventures.update(ventureId, data) : await ventures.launch(data);
      router.push(`/ventures/${saved.venture.id}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't save the venture");
      setSaving(false);
    }
  }

  if (!ventureId && projects !== null && projects.length === 0) {
    return (
      <div className="mt-8 rounded-lg border border-line p-5 text-sm text-ink-2">
        <p className="font-medium text-ink">A venture grows from a project you&apos;ve finished.</p>
        <p className="mt-1">
          Lead a project with at least one teammate, deliver it, and mark it completed. Then you can launch a venture from
          it, and your team&apos;s record comes with you.
        </p>
        <Link href="/projects" className="btn btn-secondary btn-sm mt-4">
          Go to Projects
        </Link>
      </div>
    );
  }

  return (
    <form onSubmit={save} className="mt-8 space-y-6">
      {!ventureId && (
        <div>
          <label htmlFor="venture-project" className="label">
            Grows from
          </label>
          <select
            id="venture-project"
            value={chosenProject}
            onChange={(e) => setChosenProject(e.target.value)}
            required
            className="input"
          >
            {projects === null && <option value="">Loading your projects…</option>}
            {projects?.map((p) => (
              <option key={p.id} value={p.id}>
                {p.title}
              </option>
            ))}
          </select>
          <p className="hint">A completed project you led. Its team and ratings show on the venture.</p>
        </div>
      )}

      <div className="grid gap-6 sm:grid-cols-2">
        <div>
          <label htmlFor="venture-name" className="label">
            Name
          </label>
          <input id="venture-name" value={name} onChange={(e) => setName(e.target.value)} required maxLength={80} placeholder="Soko Book" className="input" />
        </div>
        <div>
          <label htmlFor="venture-stage" className="label">
            Stage
          </label>
          <select id="venture-stage" value={stage} onChange={(e) => setStage(e.target.value as VentureStage)} className="input">
            {STAGES.map((s) => (
              <option key={s.value} value={s.value}>
                {s.label}
              </option>
            ))}
          </select>
          <p className="hint">{STAGES.find((s) => s.value === stage)?.detail}</p>
        </div>
      </div>

      <div>
        <label htmlFor="venture-tagline" className="label">
          What it does, in one line
        </label>
        <input
          id="venture-tagline"
          value={tagline}
          onChange={(e) => setTagline(e.target.value)}
          required
          maxLength={140}
          placeholder="Market stall bookings by SMS for Kimironko traders"
          className="input"
        />
      </div>

      <div>
        <label htmlFor="venture-story" className="label">
          The story
        </label>
        <textarea
          id="venture-story"
          value={story}
          onChange={(e) => setStory(e.target.value)}
          required
          minLength={50}
          maxLength={2000}
          rows={5}
          placeholder="Who it's for, what you built together on Gummi, and what happened after."
          className="textarea"
        />
        <p className="hint">{story.trim().length < 50 ? "At least 50 characters." : `${story.trim().length} / 2000`}</p>
      </div>

      <CareerPicker
        id="venture-careers"
        value={careers}
        onChange={setCareers}
        label="Fields"
        hint="Partners filter ventures by field."
      />

      <div className="grid gap-6 sm:grid-cols-2">
        <div>
          <label htmlFor="venture-looking" className="label">
            Looking for <span className="font-normal text-ink-3">(optional)</span>
          </label>
          <input
            id="venture-looking"
            value={lookingFor}
            onChange={(e) => setLookingFor(e.target.value)}
            maxLength={255}
            placeholder="Backend developer, field sales"
            className="input"
          />
        </div>
        <div>
          <label htmlFor="venture-website" className="label">
            Website <span className="font-normal text-ink-3">(optional)</span>
          </label>
          <input
            id="venture-website"
            type="url"
            value={website}
            onChange={(e) => setWebsite(e.target.value)}
            maxLength={300}
            placeholder="https://"
            className="input"
          />
        </div>
      </div>

      <fieldset className="rounded-lg border border-line p-4">
        <label className="flex items-start gap-3 text-sm">
          <input type="checkbox" checked={seeking} onChange={(e) => setSeeking(e.target.checked)} className="mt-0.5" />
          <span>
            <span className="font-medium">We&apos;re looking for funding</span>
            <span className="block text-ink-3">Partners can filter for ventures that are raising.</span>
          </span>
        </label>
        {seeking && (
          <div className="mt-4 space-y-4">
            <div>
              <label htmlFor="venture-amount" className="label">
                How much <span className="font-normal text-ink-3">(optional)</span>
              </label>
              <div className="flex gap-2">
                <input
                  id="venture-amount"
                  type="number"
                  min={1}
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  className="input min-w-0 flex-1"
                />
                <select aria-label="Currency" value={currency} onChange={(e) => setCurrency(e.target.value)} className="input w-24">
                  <option value="USD">USD</option>
                  <option value="RWF">RWF</option>
                </select>
              </div>
            </div>
            <div>
              <label htmlFor="venture-use" className="label">
                What it&apos;s for <span className="font-normal text-ink-3">(optional)</span>
              </label>
              <textarea
                id="venture-use"
                value={use}
                onChange={(e) => setUse(e.target.value)}
                maxLength={500}
                rows={2}
                placeholder="Six months of SMS costs and a part-time developer."
                className="textarea"
              />
            </div>
          </div>
        )}
      </fieldset>

      {message && (
        <p role="alert" className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
          {message}
        </p>
      )}

      <div className="flex justify-end gap-2 border-t border-line pt-6">
        <Link href={ventureId ? `/ventures/${ventureId}` : "/ventures"} className="btn btn-ghost">
          Cancel
        </Link>
        <button disabled={saving || (!ventureId && !chosenProject)} className="btn btn-primary">
          {saving ? "Saving…" : ventureId ? "Save changes" : "Launch venture"}
        </button>
      </div>
    </form>
  );
}
