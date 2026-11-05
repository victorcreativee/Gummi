"use client";

import Link from "next/link";
import Requirement from "../ui/Requirement";
import { useAccess } from "../../lib/access";
import { categoryLabel } from "../../lib/format";

/** For Members: the careers they're a Professional in, or the way to the first one. */
export default function UnlockPath() {
  const { member, careers } = useAccess();
  if (!member) return null;

  return (
    <section>
      <h2 className="text-sm font-semibold">Professional status</h2>
      {careers.length > 0 ? (
        <ul className="mt-3 space-y-2.5">
          {careers.map((career) => (
            <Requirement key={career} label={categoryLabel(career)} met />
          ))}
        </ul>
      ) : (
        <p className="mt-2 text-ink-2">
          Pass the three checks in a career to join teams, start projects, apply for work and teach.
        </p>
      )}
      <Link href="/professional" className="link mt-3 inline-block">
        {careers.length > 0 ? "Add another career" : "Get evaluated"}
      </Link>
    </section>
  );
}
