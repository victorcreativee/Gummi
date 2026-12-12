"use client";

import Link from "next/link";
import { use, useEffect, useState } from "react";
import WorkspaceShell from "../../../../../components/workspace/WorkspaceShell";
import PathForm from "../../../../../components/learn/PathForm";
import { ArrowLeftIcon } from "../../../../../components/ui/Icons";
import { getPath, type PathView } from "../../../../../lib/api";
import { useStoredUser } from "../../../../../lib/session";

export default function EditPathPage({ params }: { params: Promise<{ pathId: string }> }) {
  const { pathId } = use(params);
  const user = useStoredUser();
  const [view, setView] = useState<PathView | null>(null);
  const [missing, setMissing] = useState(false);

  useEffect(() => {
    getPath(pathId)
      .then(setView)
      .catch(() => setMissing(true));
  }, [pathId]);

  const crumb = (
    <span>
      <Link href={`/learn/paths/${pathId}`} className="text-ink-3 hover:text-ink">
        {view?.path.title ?? "Path"}
      </Link>
      <span className="text-ink-3"> / </span>Edit
    </span>
  );
  const mine = view && user?.id === view.path.creatorId;

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <main className="page-form">
        <Link href={`/learn/paths/${pathId}`} className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> Back to the path
        </Link>
        {missing ? (
          <p className="mt-8 text-sm text-ink-2">We couldn&apos;t find that path.</p>
        ) : !view ? (
          <p className="mt-8 text-sm text-ink-3">Loading…</p>
        ) : !mine ? (
          <p className="mt-8 text-sm text-ink-2">Only the Expert who made this path can change it.</p>
        ) : (
          <>
            <h1 className="mt-6 text-3xl font-semibold tracking-tight">Edit path</h1>
            <p className="mt-2 text-sm text-ink-2">
              Steps you keep stay linked to what followers have already done. Removing a step removes it for them too.
            </p>
            <PathForm
              pathId={pathId}
              initial={{
                title: view.path.title,
                summary: view.path.summary,
                career: view.path.career,
                steps: view.steps.map((s) => ({
                  id: s.id,
                  kind: s.kind,
                  title: s.title,
                  detail: s.detail ?? undefined,
                  challengeId: s.challengeId ?? undefined,
                  format: s.format ?? undefined,
                })),
              }}
            />
          </>
        )}
      </main>
    </WorkspaceShell>
  );
}
