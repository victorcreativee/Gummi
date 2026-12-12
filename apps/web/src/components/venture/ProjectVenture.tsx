"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { getVentures, ventures, type Project, type VentureCard } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

/** On a completed project: the venture it became, or, for its lead, the way to launch one. */
export default function ProjectVenture({ project }: { project: Project }) {
  const user = useStoredUser();
  const userId = user?.id;
  const [venture, setVenture] = useState<VentureCard | null>(null);
  const [canLaunch, setCanLaunch] = useState(false);

  useEffect(() => {
    getVentures()
      .then((all) => setVenture(all.find((v) => v.venture.projectId === project.id) ?? null))
      .catch(() => setVenture(null));
  }, [project.id]);

  useEffect(() => {
    if (!userId || userId !== project.ownerId) return;
    ventures
      .launchable()
      .then((found) => setCanLaunch(found.some((p) => p.id === project.id)))
      .catch(() => setCanLaunch(false));
  }, [userId, project.id, project.ownerId]);

  if (venture) {
    return (
      <p className="rounded-lg border border-line px-4 py-3 text-sm text-ink-2">
        This project grew into{" "}
        <Link href={`/ventures/${venture.venture.id}`} className="link font-medium">
          {venture.venture.name}
        </Link>
        .
      </p>
    );
  }
  if (!canLaunch) return null;
  return (
    <section className="flex flex-col gap-3 rounded-lg border border-clay/40 p-5 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <h3 className="text-sm font-semibold">Keep building it?</h3>
        <p className="mt-1 text-sm text-ink-2">
          Launch a venture from this project. Your team&apos;s record comes with it, and Partners can find you.
        </p>
      </div>
      <Link href={`/ventures/new?project=${project.id}`} className="btn btn-primary btn-sm shrink-0">
        Launch a venture
      </Link>
    </section>
  );
}
