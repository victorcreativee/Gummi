"use client";

import { useState } from "react";

/** Print (or save as PDF) and copy the link. Hidden on the printed page itself. */
export default function RecordActions() {
  const [copied, setCopied] = useState(false);

  async function copy() {
    try {
      await navigator.clipboard.writeText(window.location.href);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      setCopied(false);
    }
  }

  return (
    <div className="flex gap-2 print:hidden">
      <button type="button" className="btn btn-ghost btn-sm" onClick={copy}>
        {copied ? "Link copied" : "Copy link"}
      </button>
      <button
        type="button"
        className="btn btn-secondary btn-sm"
        onClick={() => window.print()}
      >
        Print or save as PDF
      </button>
    </div>
  );
}
