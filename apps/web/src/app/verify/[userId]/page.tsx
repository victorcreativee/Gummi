import type { Metadata } from "next";
import Link from "next/link";
import Logo from "../../../components/ui/Logo";
import RecordActions from "../../../components/profile/RecordActions";
import {
  getCollaborationRecord,
  getPerson,
  getProfessionalRecord,
  getReputation,
  getUserProofs,
  type ExploreProof,
  type ProfessionalStandingLine,
} from "../../../lib/api";
import { ROLE_LABELS, normalizeRole } from "../../../lib/roles";
import { categoryLabel } from "../../../lib/format";

type Props = { params: Promise<{ userId: string }> };

const KIGALI = "Africa/Kigali";
const day = new Intl.DateTimeFormat("en-GB", {
  day: "numeric",
  month: "long",
  year: "numeric",
  timeZone: KIGALI,
});
const moment = new Intl.DateTimeFormat("en-GB", {
  day: "numeric",
  month: "long",
  year: "numeric",
  hour: "2-digit",
  minute: "2-digit",
  timeZone: KIGALI,
  timeZoneName: "short",
});

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { userId } = await params;
  const person = await getPerson(userId).catch(() => null);
  return {
    title: person
      ? `${person.fullName} · Verified record · GUMMI`
      : "Verified record · GUMMI",
  };
}

/**
 * A one-page record anyone can check: read live on every visit, so a status that was earned
 * later, or taken away, shows as it is now. Made to be linked from a CV or printed to PDF.
 */
export default async function VerifiedRecordPage({ params }: Props) {
  const { userId } = await params;
  const [person, standing, proofs, reputation, record] = await Promise.all([
    getPerson(userId).catch(() => null),
    getProfessionalRecord(userId).catch((): ProfessionalStandingLine[] => []),
    getUserProofs(userId).catch((): ExploreProof[] => []),
    getReputation(userId).catch(() => null),
    getCollaborationRecord(userId).catch(() => null),
  ]);
  const checkedAt = new Date();

  if (!person) {
    return (
      <main className="mx-auto max-w-2xl px-6 py-16">
        <Logo />
        <h1 className="mt-10 text-xl font-semibold">No record here</h1>
        <p className="mt-2 text-sm text-ink-2">
          There&apos;s no GUMMI member at this address. Check the link you were
          given.
        </p>
      </main>
    );
  }

  const verified = (proofs as ExploreProof[]).filter(
    (p) => p.reviewStatus === "VERIFIED",
  );
  const rated =
    reputation && reputation.ratingCount > 0 && reputation.overall != null;

  return (
    <main className="mx-auto max-w-2xl px-6 py-10 print:max-w-none print:px-0 print:py-0">
      <div className="flex items-center justify-between gap-4">
        <Logo />
        <RecordActions />
      </div>

      <header className="mt-10 border-b border-line pb-6">
        <p className="eyebrow">Verified record</p>
        <h1 className="mt-2 font-serif text-4xl leading-tight tracking-tight">
          {person.fullName}
        </h1>
        <p className="mt-1 text-sm text-ink-2">
          {ROLE_LABELS[normalizeRole(person.role)]} on GUMMI since{" "}
          {day.format(new Date(person.joinedAt))}
        </p>
      </header>

      <section className="mt-8">
        <h2 className="text-sm font-semibold">Professional standing</h2>
        <p className="mt-1 text-xs text-ink-3">
          Earned through GUMMI&apos;s evaluation of real work in the field, not
          self-declared.
        </p>
        {standing.length > 0 ? (
          <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
            {standing.map((s) => (
              <li
                key={s.career}
                className="flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1 px-4 py-3 text-sm"
              >
                <span className="font-medium">
                  {s.expert ? "Expert" : "Professional"} in{" "}
                  {categoryLabel(s.career)}
                </span>
                <span className="text-xs text-ink-3">
                  {s.professionalAt
                    ? `Professional since ${day.format(new Date(s.professionalAt))}`
                    : "Professional"}
                </span>
              </li>
            ))}
          </ul>
        ) : (
          <p className="mt-3 text-sm text-ink-2">
            Not yet Professional in any field.
          </p>
        )}
      </section>

      <section className="mt-8">
        <h2 className="text-sm font-semibold">
          Verified work{" "}
          <span className="font-normal text-ink-3">{verified.length}</span>
        </h2>
        <p className="mt-1 text-xs text-ink-3">
          Proofs that passed review by other members.
        </p>
        {verified.length > 0 ? (
          <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
            {verified.slice(0, 10).map((p) => (
              <li key={p.id} className="px-4 py-3">
                <Link
                  href={`/proofs/${p.id}`}
                  className="text-sm font-medium hover:underline"
                >
                  {p.title}
                </Link>
                <p className="text-xs text-ink-3">
                  {categoryLabel(p.careerCategory)}
                </p>
              </li>
            ))}
          </ul>
        ) : (
          <p className="mt-3 text-sm text-ink-2">No verified proofs yet.</p>
        )}
        {verified.length > 10 && (
          <p className="mt-2 text-xs text-ink-3">
            And {verified.length - 10} more on their profile.
          </p>
        )}
      </section>

      <section className="mt-8">
        <h2 className="text-sm font-semibold">Working with a team</h2>
        <p className="mt-1 text-xs text-ink-3">
          From teammates&apos; ratings after finished projects.
        </p>
        <dl className="mt-3 grid grid-cols-2 gap-px overflow-hidden rounded-lg border border-line bg-line sm:grid-cols-3">
          {[
            [
              "Team rating",
              rated
                ? `${reputation!.overall!.toFixed(1)} / 5`
                : "Not rated yet",
            ],
            ["Ratings", String(reputation?.ratingCount ?? 0)],
            ["Projects finished", String(record?.completedProjects ?? 0)],
            ...(record?.onTimeRate != null
              ? [["Tasks on time", `${Math.round(record.onTimeRate * 100)}%`]]
              : []),
            ...(record && record.workedAgain > 0
              ? [["Teammates who came back", String(record.workedAgain)]]
              : []),
          ].map(([label, value]) => (
            <div key={label} className="bg-canvas px-4 py-3">
              <dt className="text-xs text-ink-3">{label}</dt>
              <dd className="mt-0.5 text-sm font-medium tabular-nums">
                {value}
              </dd>
            </div>
          ))}
        </dl>
      </section>

      <footer className="mt-10 border-t border-line pt-4 text-xs text-ink-3">
        <p>Read live from GUMMI on {moment.format(checkedAt)}.</p>
        <p className="mt-1">
          This page is always current: open the same link to check it again. A
          printed copy shows the record on the day it was printed.
        </p>
        <p className="mt-1 print:hidden">
          <Link href={`/profile/${userId}`} className="link">
            See {person.fullName}&apos;s full profile
          </Link>
        </p>
      </footer>
    </main>
  );
}
