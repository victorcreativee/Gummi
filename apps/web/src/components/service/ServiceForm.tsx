"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import type { ServiceInput } from "../../lib/api";
import { CAREER_CATEGORIES } from "../../lib/format";

type ServiceFormProps = {
  /** The careers this person may offer in. */
  careers: string[];
  initial?: ServiceInput;
  submitLabel: string;
  cancelHref: string;
  onSubmit: (values: ServiceInput) => Promise<void>;
};

const DAYS = [1, 2, 3, 5, 7, 10, 14, 21, 30];

/** Offering and editing a service share one form. */
export default function ServiceForm({ careers, initial, submitLabel, cancelHref, onSubmit }: ServiceFormProps) {
  const [values, setValues] = useState<ServiceInput>(
    initial ?? { career: careers[0] ?? "", title: "", summary: "", includes: "", price: 50000, currency: "RWF", deliveryDays: 7 }
  );
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");
  const options = CAREER_CATEGORIES.filter((c) => careers.includes(c.value) || c.value === initial?.career);
  const days = DAYS.includes(values.deliveryDays) ? DAYS : [...DAYS, values.deliveryDays].sort((a, b) => a - b);

  function set<K extends keyof ServiceInput>(key: K, value: ServiceInput[K]) {
    setValues((current) => ({ ...current, [key]: value }));
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    try {
      await onSubmit(values);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not save your service");
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="mt-8 space-y-6">
      <div>
        <label htmlFor="career" className="label">
          Career
        </label>
        <select id="career" value={values.career} onChange={(e) => set("career", e.target.value)} className="input">
          {options.map(({ value, label }) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
        <p className="hint">You can offer services in the careers you&apos;re a Professional in.</p>
      </div>

      <div>
        <label htmlFor="title" className="label">
          What you&apos;ll do
        </label>
        <input
          id="title"
          value={values.title}
          onChange={(e) => set("title", e.target.value)}
          required
          maxLength={120}
          placeholder="A 30-second animated explainer"
          className="input"
        />
      </div>

      <div>
        <label htmlFor="summary" className="label">
          Who it&apos;s for and how you work
        </label>
        <textarea
          id="summary"
          value={values.summary}
          onChange={(e) => set("summary", e.target.value)}
          required
          minLength={40}
          maxLength={1500}
          rows={4}
          placeholder="The kind of client this suits, what you need from them, and how the work goes."
          className="textarea"
        />
      </div>

      <div>
        <label htmlFor="includes" className="label">
          What&apos;s included
        </label>
        <textarea
          id="includes"
          value={values.includes}
          onChange={(e) => set("includes", e.target.value)}
          required
          maxLength={1500}
          rows={4}
          placeholder={"Script and storyboard\nOne round of changes\nFiles for web and social"}
          className="textarea"
        />
        <p className="hint">One item per line.</p>
      </div>

      <div className="grid gap-6 sm:grid-cols-2">
        <div>
          <label htmlFor="price" className="label">
            Price
          </label>
          <div className="flex gap-2">
            <input
              id="price"
              type="number"
              min={values.currency === "RWF" ? 500 : 1}
              max={values.currency === "RWF" ? 100000000 : 100000}
              value={values.price}
              onChange={(e) => set("price", Number(e.target.value))}
              required
              className="input min-w-0 flex-1"
            />
            <select aria-label="Currency" value={values.currency} onChange={(e) => set("currency", e.target.value)} className="input w-24">
              <option value="RWF">RWF</option>
              <option value="USD">USD</option>
            </select>
          </div>
        </div>
        <div>
          <label htmlFor="days" className="label">
            Delivered within
          </label>
          <select id="days" value={values.deliveryDays} onChange={(e) => set("deliveryDays", Number(e.target.value))} className="input">
            {days.map((d) => (
              <option key={d} value={d}>
                {d} {d === 1 ? "day" : "days"}
              </option>
            ))}
          </select>
        </div>
      </div>

      <p className="rounded-md border border-line bg-paper px-3 py-2.5 text-sm text-ink-2">
        Clients pay through Gummi once you accept, by mobile money or card. Gummi holds the money until they confirm the
        work is done, then pays it to you, less Gummi&apos;s 12%.
      </p>

      {message && (
        <p role="alert" className="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
          {message}
        </p>
      )}

      <div className="flex justify-end gap-2 border-t border-line pt-6">
        <Link href={cancelHref} className="btn btn-ghost">
          Cancel
        </Link>
        <button disabled={saving} className="btn btn-primary">
          {saving ? "Saving…" : submitLabel}
        </button>
      </div>
    </form>
  );
}
