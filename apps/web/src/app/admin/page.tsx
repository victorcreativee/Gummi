"use client";

import Link from "next/link";
import { use, useCallback, useEffect, useMemo, useState } from "react";
import AdminShell, { ADMIN_NAV, type AdminSection } from "../../components/admin/AdminShell";
import Badge from "../../components/ui/Badge";
import PossibleCopies from "../../components/admin/PossibleCopies";
import PulseTable from "../../components/admin/PulseTable";
import { admin, type AdminPerson, type AdminReport, type EvaluatorOverview } from "../../lib/api";
import { CAREER_CATEGORIES, categoryLabel, formatCents, formatDate } from "../../lib/format";
import { ROLE_LABELS, normalizeRole } from "../../lib/roles";
import { useStoredUser } from "../../lib/session";


const REASONS: Record<string, string> = {
  FAKE_WORK: "Not theirs or not real",
  COPIED: "Copied",
  ABUSE: "Abusive or unsafe",
  SPAM: "Spam or a scam",
  OTHER: "Something else",
};

const KINDS: Record<string, string> = {
  PROOF: "Proof",
  SERVICE: "Service",
  PERSON: "Person",
  COMMUNITY: "Community",
  COMMUNITY_POST: "Community post",
};

const HEADINGS: Record<AdminSection, { title: string; detail: string }> = {
  pulse: {
    title: "Is the loop moving?",
    detail: "Joins, proofs, reviews, Professionals, applications, hires and projects, week by week. Counts only, never names.",
  },
  reports: {
    title: "What members flagged.",
    detail: "Open reports first. Check the work before acting: removing, suspending and revoking are final for the person.",
  },
  copies: {
    title: "Work that looks like someone else's.",
    detail: "Gummi flags a proof when it links to the same work as an earlier one, or its write-up is nearly the same. Compare the two before deciding.",
  },
  payouts: {
    title: "Money owed to people.",
    detail: "Released payments waiting to be sent. Send each one by mobile money, then record the transfer reference here.",
  },
  people: {
    title: "Everyone on Gummi.",
    detail: "Find anyone by name, suspend or restore an account, or take back Expert status.",
  },
  evaluator: {
    title: "How the evaluator decides.",
    detail: "Each career's numbers and standard, and the latest decisions. Revoke a Professional caught with fake work.",
  },
  questions: {
    title: "The tests behind Professional.",
    detail: "Retire questions that are wrong, too easy or have leaked. Experts write new ones on their training page.",
  },
};

function link(report: AdminReport) {
  if (report.targetLink) return report.targetLink;
  if (report.targetType === "COMMUNITY") return `/communities/${report.targetId}`;
  return report.targetType === "PROOF"
    ? `/proofs/${report.targetId}`
    : report.targetType === "SERVICE"
      ? `/services/${report.targetId}`
      : `/profile/${report.targetId}`;
}

function Stat({ label, value }: { label: string; value: number | string }) {
  return (
    <div>
      <p className="text-2xl font-semibold tabular-nums">{value}</p>
      <p className="text-xs text-ink-3">{label}</p>
    </div>
  );
}

/** For the people who run Gummi: reports, accounts, and how the evaluator is deciding. */
export default function AdminPage({ searchParams }: { searchParams: Promise<{ section?: string }> }) {
  const { section } = use(searchParams);
  const tab: AdminSection = ADMIN_NAV.some((n) => n.section === section) ? (section as AdminSection) : "reports";
  const user = useStoredUser();
  const [people, setPeople] = useState<AdminPerson[]>([]);
  const [reports, setReports] = useState<AdminReport[]>([]);
  const [evaluator, setEvaluator] = useState<EvaluatorOverview | null>(null);
  const [career, setCareer] = useState(CAREER_CATEGORIES[0].value);
  const [questions, setQuestions] = useState<{ id: string; prompt: string; answers: string[]; starter: boolean }[]>([]);
  const [filter, setFilter] = useState("");
  const [payouts, setPayouts] = useState<Awaited<ReturnType<typeof admin.payouts>>>([]);
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    Promise.all([admin.people(), admin.reports(), admin.evaluator()])
      .then(([p, r, e]) => {
        setPeople(p);
        setReports(r);
        setEvaluator(e);
      })
      .catch((error) => setMessage(error instanceof Error ? error.message : "Could not load the dashboard"));
  }, []);

  useEffect(() => {
    if (user?.admin) load();
  }, [user?.admin, load]);

  useEffect(() => {
    if (!user?.admin || tab !== "payouts") return;
    admin.payouts().then(setPayouts).catch(() => setPayouts([]));
  }, [user?.admin, tab, busy]);

  useEffect(() => {
    if (!user?.admin || tab !== "questions") return;
    admin.questions(career).then(setQuestions).catch(() => setQuestions([]));
  }, [user?.admin, tab, career]);

  const names = useMemo(() => new Map(people.map((p) => [p.id, p.fullName])), [people]);

  async function run(action: () => Promise<unknown>, confirmText?: string) {
    if (confirmText && !window.confirm(confirmText)) return;
    setBusy(true);
    setMessage("");
    try {
      await action();
      load();
      if (tab === "questions") setQuestions(await admin.questions(career));
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
    } finally {
      setBusy(false);
    }
  }

  if (!user?.admin) {
    return (
      <main className="mx-auto max-w-md px-4 py-24 text-center">
        <h1 className="text-xl font-semibold">This is for the people who run Gummi</h1>
        <Link href={user ? "/home" : "/login"} className="btn btn-primary mt-6">
          {user ? "Go home" : "Log in"}
        </Link>
      </main>
    );
  }

  const open = reports.filter((r) => r.status === "OPEN");
  // Admin accounts run Gummi; they aren't counted as members.
  const roleCount = (role: string) => people.filter((p) => !p.admin && normalizeRole(p.role) === role).length;
  const professionals = evaluator?.careers.reduce((sum, c) => sum + c.professionals, 0) ?? 0;
  const shownPeople = people.filter((p) => p.fullName.toLowerCase().includes(filter.trim().toLowerCase()));


  return (
    <AdminShell active={tab} openReports={open.length}>
      <main className="page">
        <p className="eyebrow">{ADMIN_NAV.find((n) => n.section === tab)?.label}</p>
        <h1 className="mt-2 font-serif text-4xl tracking-tight md:text-5xl">{HEADINGS[tab].title}</h1>
        <p className="mt-2 max-w-xl text-ink-2">{HEADINGS[tab].detail}</p>

        <section className="mt-8 grid grid-cols-2 gap-6 border-y border-line py-5 sm:grid-cols-5">
          <Stat label="Open reports" value={open.length} />
          <Stat label="Members" value={roleCount("MEMBER")} />
          <Stat label="Professionals" value={professionals} />
          <Stat label="Experts" value={roleCount("EXPERT")} />
          <Stat label="Organizations and Partners" value={roleCount("ORGANIZATION") + roleCount("PARTNER")} />
        </section>


        {message && (
          <p role="alert" className="mt-8 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger">
            {message}
          </p>
        )}

        {tab === "reports" && (
          <ul className="mt-8 space-y-3">
            {reports.length === 0 && <p className="text-sm text-ink-3">No reports yet.</p>}
            {reports.map((report) => (
              <li key={report.id} className={`rounded-lg border border-line p-4 ${report.status === "OPEN" ? "" : "opacity-70"}`}>
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="min-w-0">
                    <p className="text-xs text-ink-3">
                      {KINDS[report.targetType]} ·{" "}
                      {REASONS[report.reason]} · reported by {report.reporterName} on {formatDate(report.createdAt)}
                    </p>
                    <Link href={link(report)} className="mt-1 block font-medium hover:underline">
                      {report.targetTitle}
                    </Link>
                    {report.note && <p className="mt-1 text-sm text-ink-2">{report.note}</p>}
                    {report.status !== "OPEN" && (
                      <p className="mt-1 text-xs text-ink-3">
                        {report.status === "ACTED" ? "Acted on" : "Dismissed"}
                        {report.resolution ? `: ${report.resolution}` : ""}
                      </p>
                    )}
                  </div>
                  {report.status === "OPEN" && <Badge tone="warn">Open</Badge>}
                </div>
                {report.status === "OPEN" && (
                  <div className="mt-3 flex flex-wrap gap-2 border-t border-line pt-3">
                    {report.targetType === "PROOF" && (
                      <button
                        type="button"
                        disabled={busy}
                        className="btn btn-secondary btn-sm"
                        onClick={() =>
                          run(async () => {
                            await admin.removeProof(report.targetId, REASONS[report.reason]);
                            await admin.resolve(report.id, "ACTED", "Proof removed");
                          }, "Remove this proof? It stops counting everywhere, including evaluations.")
                        }
                      >
                        Remove proof
                      </button>
                    )}
                    {report.targetType === "SERVICE" && (
                      <button
                        type="button"
                        disabled={busy}
                        className="btn btn-secondary btn-sm"
                        onClick={() =>
                          run(async () => {
                            await admin.removeService(report.targetId);
                            await admin.resolve(report.id, "ACTED", "Service removed");
                          }, "Remove this service? Its owner can't bring it back.")
                        }
                      >
                        Remove service
                      </button>
                    )}
                    {report.targetType === "COMMUNITY_POST" && (
                      <button
                        type="button"
                        disabled={busy}
                        className="btn btn-secondary btn-sm"
                        onClick={() =>
                          run(async () => {
                            await admin.removeCommunityPost(report.targetId);
                            await admin.resolve(report.id, "ACTED", "Post removed");
                          }, "Remove this post?")
                        }
                      >
                        Remove post
                      </button>
                    )}
                    {report.targetType === "COMMUNITY" && (
                      <button
                        type="button"
                        disabled={busy}
                        className="btn btn-secondary btn-sm"
                        onClick={() =>
                          run(async () => {
                            await admin.removeCommunity(report.targetId);
                            await admin.resolve(report.id, "ACTED", "Community removed");
                          }, "Remove this community? Nobody will be able to see it.")
                        }
                      >
                        Remove community
                      </button>
                    )}
                    {(report.targetOwnerId || report.targetType === "PERSON") && (
                      <button
                        type="button"
                        disabled={busy}
                        className="btn btn-ghost btn-sm"
                        onClick={() =>
                          run(async () => {
                            await admin.suspend(report.targetOwnerId || report.targetId, true);
                            await admin.resolve(report.id, "ACTED", "Account suspended");
                          }, "Suspend this account? They won't be able to log in.")
                        }
                      >
                        Suspend account
                      </button>
                    )}
                    <button
                      type="button"
                      disabled={busy}
                      className="btn btn-ghost btn-sm"
                      onClick={() => run(() => admin.resolve(report.id, "DISMISSED", "Nothing wrong found"))}
                    >
                      Dismiss
                    </button>
                  </div>
                )}
              </li>
            ))}
          </ul>
        )}

        {tab === "pulse" && <PulseTable />}
        {tab === "copies" && <PossibleCopies />}

        {tab === "payouts" && (
          <section className="mt-8">
            {payouts.length === 0 && <p className="text-sm text-ink-3">Nothing owed yet.</p>}
            <ul className="divide-y divide-line rounded-lg border border-line">
              {payouts.map(({ payout, method }) => (
                <li key={payout.id} className="flex flex-wrap items-center gap-3 px-4 py-3">
                  <div className="min-w-0 flex-1">
                    <p className="text-sm font-medium">
                      {names.get(payout.payeeId) || "Unknown member"} · {formatCents(payout.amountMinor, payout.currency)}
                    </p>
                    <p className="text-xs text-ink-3">
                      {payout.title} · released {formatDate(payout.createdAt)}
                      {"phone" in method && method.phone
                        ? ` · ${method.network} ${method.phone}, ${method.accountName}`
                        : " · no payout details yet"}
                    </p>
                  </div>
                  {payout.status === "SENT" ? (
                    <span className="text-xs text-ok">Sent · {payout.reference}</span>
                  ) : (
                    <button
                      type="button"
                      disabled={busy || !("phone" in method && method.phone)}
                      className="btn btn-secondary btn-sm"
                      onClick={() => {
                        const reference = window.prompt("The mobile money transfer reference:");
                        if (reference) run(() => admin.payoutSent(payout.id, reference));
                      }}
                    >
                      Record as sent
                    </button>
                  )}
                </li>
              ))}
            </ul>
          </section>
        )}

        {tab === "people" && (
          <section className="mt-8">
            <input
              type="search"
              value={filter}
              onChange={(e) => setFilter(e.target.value)}
              placeholder="Find someone by name"
              aria-label="Find someone by name"
              className="input max-w-sm"
            />
            <ul className="mt-4 divide-y divide-line rounded-lg border border-line">
              {shownPeople.map((person) => (
                <li key={person.id} className="flex flex-wrap items-center gap-3 px-4 py-3">
                  <div className="min-w-0 flex-1">
                    <Link href={`/profile/${person.id}`} className="text-sm font-medium hover:underline">
                      {person.fullName}
                    </Link>
                    <p className="text-xs text-ink-3">
                      {person.admin ? "Admin" : ROLE_LABELS[normalizeRole(person.role)]} · joined {formatDate(person.joinedAt)}
                    </p>
                  </div>
                  {person.suspended && <Badge tone="danger">Suspended</Badge>}
                  {!person.admin && (
                    <button
                      type="button"
                      disabled={busy}
                      className="btn btn-ghost btn-sm"
                      onClick={() =>
                        run(
                          () => admin.suspend(person.id, !person.suspended),
                          person.suspended ? undefined : `Suspend ${person.fullName}? They won't be able to log in.`
                        )
                      }
                    >
                      {person.suspended ? "Restore" : "Suspend"}
                    </button>
                  )}
                  {normalizeRole(person.role) === "EXPERT" && (
                    <button
                      type="button"
                      disabled={busy}
                      className="btn btn-ghost btn-sm"
                      onClick={() => run(() => admin.removeExpert(person.id), `Take Expert status from ${person.fullName}?`)}
                    >
                      Remove Expert
                    </button>
                  )}
                </li>
              ))}
            </ul>
          </section>
        )}

        {tab === "evaluator" && evaluator && (
          <section className="mt-8">
            <div className="overflow-x-auto rounded-lg border border-line">
              <table className="w-full min-w-[640px] text-sm">
                <thead className="bg-paper text-left text-xs text-ink-3">
                  <tr>
                    <th className="px-4 py-2 font-medium">Career</th>
                    <th className="px-4 py-2 font-medium">Evaluated</th>
                    <th className="px-4 py-2 font-medium">Write-ups passed</th>
                    <th className="px-4 py-2 font-medium">Professionals</th>
                    <th className="px-4 py-2 font-medium">Experts</th>
                    <th className="px-4 py-2 font-medium">Questions</th>
                    <th className="px-4 py-2 font-medium">Standard</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-line tabular-nums">
                  {evaluator.careers.map((c) => (
                    <tr key={c.career}>
                      <td className="px-4 py-2">{categoryLabel(c.career)}</td>
                      <td className="px-4 py-2">{c.evaluated}</td>
                      <td className="px-4 py-2">{c.writeUpsPassed}</td>
                      <td className="px-4 py-2">{c.professionals}</td>
                      <td className="px-4 py-2">{c.experts}</td>
                      <td className={`px-4 py-2 ${c.questions < 8 ? "text-danger" : ""}`}>{c.questions}</td>
                      <td className="px-4 py-2 text-ink-3">{c.standard}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <h2 className="mt-10 text-lg font-semibold tracking-tight">Latest decisions</h2>
            <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
              {evaluator.recent.length === 0 && <li className="px-4 py-3 text-sm text-ink-3">No decisions yet.</li>}
              {evaluator.recent.map((d) => (
                <li key={d.evaluationId} className="flex flex-wrap items-center gap-3 px-4 py-3">
                  <div className="min-w-0 flex-1">
                    <Link href={`/profile/${d.userId}`} className="text-sm font-medium hover:underline">
                      {names.get(d.userId) || "Unknown member"}
                    </Link>
                    <p className="text-xs text-ink-3 tabular-nums">
                      {categoryLabel(d.career)} · write-ups {d.score ?? "?"}/100 · {formatDate(d.at)} · {d.model}
                    </p>
                  </div>
                  <span className="text-xs text-ink-2">
                    {d.revoked
                      ? "Revoked"
                      : d.professional
                        ? "Professional"
                        : d.ownershipVerified
                          ? "Owns the work, test to go"
                          : d.writeUpPassed
                            ? "Write-ups passed"
                            : "Not yet"}
                  </span>
                  {d.professional && (
                    <button
                      type="button"
                      disabled={busy}
                      className="btn btn-ghost btn-sm"
                      onClick={() => {
                        const reason = window.prompt("Why is this status being taken back? The member won't be able to pass again in this career.");
                        if (reason) run(() => admin.revoke(d.userId, d.career, reason));
                      }}
                    >
                      Revoke
                    </button>
                  )}
                </li>
              ))}
            </ul>
          </section>
        )}

        {tab === "questions" && (
          <section className="mt-8">
            <label htmlFor="career" className="label">
              Career
            </label>
            <select id="career" value={career} onChange={(e) => setCareer(e.target.value)} className="input max-w-sm">
              {CAREER_CATEGORIES.map((c) => (
                <option key={c.value} value={c.value}>
                  {c.label}
                </option>
              ))}
            </select>
            <p className="mt-2 text-sm text-ink-2">
              {questions.length} in use. Each test needs 8, so retiring below that stops new tests in this career.
            </p>
            <ul className="mt-4 divide-y divide-line rounded-lg border border-line">
              {questions.map((q) => (
                <li key={q.id} className="flex items-start justify-between gap-4 px-4 py-3 text-sm">
                  <div className="min-w-0">
                    <p className="font-medium">{q.prompt}</p>
                    <p className="mt-0.5 text-ok">{q.answers[0]}</p>
                    <p className="mt-0.5 text-xs text-ink-3">
                      {q.starter ? "Starter question" : "Written by an Expert"} · {q.answers.slice(1).join(" · ")}
                    </p>
                  </div>
                  <button
                    type="button"
                    disabled={busy}
                    className="btn btn-ghost btn-sm shrink-0"
                    onClick={() => run(() => admin.retire(q.id), "Retire this question?")}
                  >
                    Retire
                  </button>
                </li>
              ))}
            </ul>
          </section>
        )}
      </main>
    </AdminShell>
  );
}
