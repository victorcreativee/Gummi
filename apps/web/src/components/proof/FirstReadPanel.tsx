"use client";

import { useEffect, useState } from "react";
import Badge from "../ui/Badge";
import { SparkIcon } from "../ui/Icons";
import { getFirstRead, type FirstRead } from "../../lib/api";

const EVIDENCE = {
  STRONG: { tone: "ok", label: "Strong evidence" },
  ADEQUATE: { tone: "warn", label: "Adequate evidence" },
  THIN: { tone: "neutral", label: "Thin evidence" },
} as const;

const POLL_MS = 3000;
const MAX_POLLS = 40;

function List({ title, items }: { title: string; items: string[] }) {
  if (items.length === 0) return null;
  return (
    <div>
      <p className="text-xs font-medium text-ink-3">{title}</p>
      <ul className="mt-1.5 list-disc space-y-1 pl-4 text-sm text-ink-2">
        {items.map((item) => (
          <li key={item}>{item}</li>
        ))}
      </ul>
    </div>
  );
}

/**
 * The AI's first read of a proof, to help reviewers. It stays out of sight unless it has
 * something to show: no key, a failure or no request all render nothing.
 */
export default function FirstReadPanel({ proofId }: { proofId: string }) {
  const [read, setRead] = useState<FirstRead | null>(null);

  useEffect(() => {
    let polls = 0;
    let timer: ReturnType<typeof setTimeout>;
    let live = true;

    function load() {
      getFirstRead(proofId)
        .then((value) => {
          if (!live) return;
          setRead(value);
          if (value?.status === "PENDING" && ++polls < MAX_POLLS) {
            timer = setTimeout(load, POLL_MS);
          }
        })
        .catch(() => {});
    }
    load();
    return () => {
      live = false;
      clearTimeout(timer);
    };
  }, [proofId]);

  if (read?.status === "PENDING") {
    return (
      <p className="flex items-center gap-2 rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-3">
        <span className="h-3.5 w-3.5 animate-spin rounded-full border-2 border-line border-t-brand" />
        Preparing a first read for reviewers…
      </p>
    );
  }
  if (read?.status !== "READY") return null;

  const evidence = read.evidence ? EVIDENCE[read.evidence] : null;
  return (
    <section className="rounded-lg border border-line bg-paper p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h3 className="flex items-center gap-2 text-sm font-semibold">
          <SparkIcon size={15} className="text-brand" />
          First read for reviewers
        </h3>
        {evidence && <Badge tone={evidence.tone}>{evidence.label}</Badge>}
      </div>
      {read.summary && <p className="mt-3 text-sm leading-6 text-ink">{read.summary}</p>}
      <div className="mt-4 grid gap-4 sm:grid-cols-2">
        <List title="What works" items={read.strengths} />
        <List title="What's missing" items={read.gaps} />
      </div>
      {read.reviewerChecks.length > 0 && (
        <div className="mt-4 border-t border-line pt-4">
          <List title="Check when you review" items={read.reviewerChecks} />
        </div>
      )}
      <p className="mt-4 text-xs text-ink-3">
        Written by AI from the submission alone. It doesn&apos;t count toward verification: peers and
        Experts decide.
      </p>
    </section>
  );
}
