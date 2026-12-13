"use client";

import { useState } from "react";
import { exportMyData } from "../../lib/api";

/** Saves everything GUMMI keeps about you as one JSON file. */
export default function DownloadMyData() {
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<{ ok: boolean; text: string } | null>(
    null,
  );

  async function download() {
    setBusy(true);
    setMessage(null);
    try {
      const data = await exportMyData();
      const blob = new Blob([JSON.stringify(data, null, 2)], {
        type: "application/json",
      });
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = `gummi-data-${new Date().toISOString().slice(0, 10)}.json`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      URL.revokeObjectURL(url);
      const missing = Array.isArray(data.unavailable)
        ? (data.unavailable as string[])
        : [];
      setMessage(
        missing.length
          ? {
              ok: false,
              text: `Downloaded, but some parts couldn't be read just now: ${missing.join(", ")}. Try again later for those.`,
            }
          : { ok: true, text: "Downloaded." },
      );
    } catch (e) {
      setMessage({
        ok: false,
        text: e instanceof Error ? e.message : "Couldn't prepare your data",
      });
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="rounded-lg border border-line p-4">
      <h2 className="text-sm font-semibold">Your data</h2>
      <p className="mt-1 text-sm text-ink-2">
        Download everything GUMMI keeps about you: your account, profile,
        proofs, projects, learning, applications, communities, notifications,
        saved items and payments, as one JSON file. Your password is never
        included.
      </p>
      <button
        type="button"
        className="btn btn-secondary btn-sm mt-3"
        onClick={download}
        disabled={busy}
      >
        {busy ? "Preparing…" : "Download my data"}
      </button>
      {message && (
        <p
          role="status"
          className={`mt-2 text-xs ${message.ok ? "text-ok" : "text-danger"}`}
        >
          {message.text}
        </p>
      )}
    </section>
  );
}
