"use client";

import Link from "next/link";
import { FormEvent, ReactNode, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import { CheckIcon } from "../ui/Icons";
import {
  applyToOpportunity,
  closeOpportunity,
  decideApplication,
  getEligibility,
  getMyApplications,
  getOpportunityApplications,
  getUserProofs,
  respondToApplication,
  type ApplicationStatus,
  type Eligibility,
  type Opportunity,
  type OpportunityApplication,
  type Trust,
} from "../../lib/api";
import { useAccess } from "../../lib/access";
import ProfessionalGate from "../ui/ProfessionalGate";
import { APPLICATION_STATUS_LABELS, categoryLabel, formatDate } from "../../lib/format";
import { canBuild, useStoredUser } from "../../lib/session";

type ProofSummary = { id: string; title: string; reviewStatus?: string };

function Note({ children }: { children: ReactNode }) {
  return (
    <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">{children}</p>
  );
}

function ErrorText({ message }: { message: string }) {
  if (!message) return null;
  return (
    <p
      role="alert"
      className="mt-4 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
    >
      {message}
    </p>
  );
}

function TrustLine({ trust }: { trust: Trust }) {
  return (
    <span className="tabular-nums">
      {trust.verifiedProofs} verified {trust.verifiedProofs === 1 ? "proof" : "proofs"} ·{" "}
      {trust.collaborationScore != null
        ? `${trust.collaborationScore.toFixed(1)} collaboration from ${trust.collaborationRatings} ${
            trust.collaborationRatings === 1 ? "rating" : "ratings"
          }`
        : "no teammate ratings yet"}
    </span>
  );
}

/** Applying, or (for the poster) reviewing who applied. */
export default function OpportunityPanel({ opportunity }: { opportunity: Opportunity }) {
  const user = useStoredUser();

  if (!user) {
    return (
      <Note>
        <Link href="/login" className="link font-medium">
          Log in
        </Link>{" "}
        to see if this opportunity is unlocked for you.
      </Note>
    );
  }
  if (user.id === opportunity.posterId) {
    return <PosterView opportunity={opportunity} />;
  }
  if (!canBuild(user.role)) {
    return <Note>Opportunities are for Members and Experts.</Note>;
  }
  return <ApplicantView opportunity={opportunity} userId={user.id} />;
}

function ApplicantView({ opportunity, userId }: { opportunity: Opportunity; userId: string }) {
  const [version, setVersion] = useState(0);
  const [loaded, setLoaded] = useState(false);
  const { ready, professionalIn } = useAccess();
  const [application, setApplication] = useState<OpportunityApplication | null>(null);
  const [eligibility, setEligibility] = useState<Eligibility | null>(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  useEffect(() => {
    Promise.all([
      getMyApplications().catch(() => []),
      getEligibility(opportunity.id, userId).catch(() => null),
    ]).then(([mine, eligible]) => {
      setApplication(mine.find((m) => m.application.opportunityId === opportunity.id)?.application || null);
      setEligibility(eligible);
      setLoaded(true);
    });
  }, [opportunity.id, userId, version]);

  async function respond(status: "ACCEPTED" | "WITHDRAWN") {
    setBusy(true);
    setMessage("");
    try {
      await respondToApplication(application!.id, status);
      setVersion((v) => v + 1);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not update your application");
    } finally {
      setBusy(false);
    }
  }

  if (!loaded) return null;

  if (application) {
    const settled = ["ACCEPTED", "DECLINED", "WITHDRAWN"].includes(application.status);
    return (
      <section className="rounded-lg border border-line p-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h3 className="text-sm font-semibold">Your application</h3>
          <Badge tone={application.status === "OFFERED" ? "warn" : application.status === "ACCEPTED" ? "ok" : "neutral"}>
            {APPLICATION_STATUS_LABELS[application.status]}
          </Badge>
        </div>
        <p className="mt-1 text-sm text-ink-2">
          {application.status === "OFFERED"
            ? `${opportunity.posterName} has made you an offer.`
            : application.status === "ACCEPTED"
              ? application.offerMessage
                ? "You accepted. Follow the next steps below."
                : `You accepted. ${opportunity.posterName} will be in touch about next steps.`
              : application.status === "DECLINED"
                ? "Not this time. Keep building; your trust grows with every proof and project."
                : application.status === "WITHDRAWN"
                  ? "You withdrew this application."
                  : `Sent ${formatDate(application.createdAt)}. ${opportunity.posterName} will reply here.`}
        </p>
        {application.offerMessage && ["OFFERED", "ACCEPTED"].includes(application.status) && (
          <div className="mt-3 rounded-md bg-paper px-3 py-2.5">
            <p className="text-xs font-medium text-ink-3">Next steps from {opportunity.posterName}</p>
            <p className="mt-1 text-sm whitespace-pre-line text-ink">{application.offerMessage}</p>
          </div>
        )}
        {!settled && (
          <div className="mt-4 flex flex-wrap justify-end gap-2">
            <button type="button" disabled={busy} onClick={() => respond("WITHDRAWN")} className="btn btn-ghost btn-sm">
              {application.status === "OFFERED" ? "Decline offer" : "Withdraw"}
            </button>
            {application.status === "OFFERED" && (
              <button type="button" disabled={busy} onClick={() => respond("ACCEPTED")} className="btn btn-primary btn-sm">
                Accept offer
              </button>
            )}
          </div>
        )}
        <ErrorText message={message} />
      </section>
    );
  }

  if (!opportunity.open) {
    return <Note>This opportunity has closed.</Note>;
  }

  if (ready && !professionalIn(opportunity.careerCategory)) {
    return <ProfessionalGate unlocks={`apply here, as a Professional in ${categoryLabel(opportunity.careerCategory)}`} />;
  }

  if (eligibility && !eligibility.eligible) {
    return (
      <section className="rounded-lg border border-line p-5">
        <h3 className="text-sm font-semibold">Not unlocked yet</h3>
        <p className="mt-1 text-sm text-ink-2">
          Verified proof and teammate ratings come from real work. Take on a challenge or join a team,
          and this opens when your record gets there.
        </p>
        <div className="mt-4 flex flex-wrap gap-2 border-t border-line pt-4 text-sm">
          <Link href="/challenges" className="btn btn-secondary btn-sm">
            Take on a challenge
          </Link>
          <Link href="/projects" className="btn btn-ghost btn-sm">
            Join a project
          </Link>
        </div>
      </section>
    );
  }

  return (
    <ApplyForm
      opportunityId={opportunity.id}
      userId={userId}
      trust={eligibility?.trust}
      onApplied={() => setVersion((v) => v + 1)}
    />
  );
}

function ApplyForm({
  opportunityId,
  userId,
  trust,
  onApplied,
}: {
  opportunityId: string;
  userId: string;
  trust?: Trust;
  onApplied: () => void;
}) {
  const [proofs, setProofs] = useState<ProofSummary[]>([]);
  const [chosen, setChosen] = useState<string[]>([]);
  const [note, setNote] = useState("");
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");

  useEffect(() => {
    getUserProofs(userId)
      .then((list: ProofSummary[]) => setProofs(list))
      .catch(() => setProofs([]));
  }, [userId]);

  function toggle(id: string) {
    setChosen((current) =>
      current.includes(id) ? current.filter((c) => c !== id) : current.length < 3 ? [...current, id] : current
    );
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    try {
      await applyToOpportunity(opportunityId, { note, proofIds: chosen });
      onApplied();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not send your application");
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="rounded-lg border border-line p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h3 className="text-sm font-semibold">Apply</h3>
        <Badge tone="ok" dot>
          Unlocked for you
        </Badge>
      </div>
      {trust && (
        <p className="mt-1 text-sm text-ink-2">
          Your application shows <TrustLine trust={trust} />.
        </p>
      )}

      <div className="mt-5">
        <label htmlFor="note" className="label">
          Why you&apos;re a fit
        </label>
        <textarea
          id="note"
          value={note}
          onChange={(e) => setNote(e.target.value)}
          required
          minLength={30}
          maxLength={1500}
          rows={4}
          placeholder="Point to the work that shows you can do this."
          className="textarea"
        />
      </div>

      {proofs.length > 0 && (
        <fieldset className="mt-4">
          <legend className="label">
            Proofs to show <span className="font-normal text-ink-3">(up to 3)</span>
          </legend>
          <ul className="space-y-1.5">
            {proofs.map((proof) => {
              const on = chosen.includes(proof.id);
              return (
                <li key={proof.id}>
                  <label
                    className={`flex cursor-pointer items-center gap-3 rounded-md border px-3 py-2 text-sm ${
                      on ? "border-brand bg-brand-soft" : "border-line hover:bg-paper"
                    }`}
                  >
                    <input type="checkbox" checked={on} onChange={() => toggle(proof.id)} className="sr-only" />
                    <span
                      className={`grid h-4 w-4 shrink-0 place-items-center rounded border ${
                        on ? "border-brand bg-brand text-white" : "border-line-2"
                      }`}
                    >
                      {on && <CheckIcon size={10} strokeWidth={3} />}
                    </span>
                    <span className="min-w-0 flex-1 truncate">{proof.title}</span>
                    {proof.reviewStatus === "VERIFIED" && <Badge tone="ok">Verified</Badge>}
                  </label>
                </li>
              );
            })}
          </ul>
        </fieldset>
      )}

      <ErrorText message={message} />

      <div className="mt-5 flex justify-end">
        <button disabled={saving} className="btn btn-primary btn-sm">
          {saving ? "Sending…" : "Send application"}
        </button>
      </div>
    </form>
  );
}

const NEXT_STEPS: Partial<Record<ApplicationStatus, { status: ApplicationStatus; label: string; primary?: boolean }[]>> = {
  APPLIED: [
    { status: "DECLINED", label: "Decline" },
    { status: "SHORTLISTED", label: "Shortlist" },
    { status: "OFFERED", label: "Make offer", primary: true },
  ],
  SHORTLISTED: [
    { status: "DECLINED", label: "Decline" },
    { status: "OFFERED", label: "Make offer", primary: true },
  ],
};

function PosterView({ opportunity }: { opportunity: Opportunity }) {
  const router = useRouter();
  const [version, setVersion] = useState(0);
  const [applications, setApplications] = useState<OpportunityApplication[] | null>(null);
  const [busy, setBusy] = useState("");
  const [message, setMessage] = useState("");
  const [offering, setOffering] = useState("");
  const [offerMessage, setOfferMessage] = useState("");

  useEffect(() => {
    getOpportunityApplications(opportunity.id)
      .then(setApplications)
      .catch(() => setApplications([]));
  }, [opportunity.id, version]);

  async function run(key: string, action: () => Promise<unknown>, refreshPage = false) {
    setBusy(key);
    setMessage("");
    try {
      await action();
      if (refreshPage) router.refresh();
      setVersion((v) => v + 1);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
    } finally {
      setBusy("");
    }
  }

  return (
    <section className="rounded-lg border border-line p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h3 className="text-sm font-semibold">
          Applications <span className="font-normal text-ink-3">{applications?.length ?? ""}</span>
        </h3>
        {opportunity.open && (
          <div className="flex flex-wrap gap-1.5">
            <Link href={`/opportunities/${opportunity.id}/edit`} className="btn btn-secondary btn-sm">
              Edit
            </Link>
            <button
              type="button"
              disabled={Boolean(busy)}
              onClick={() => {
                if (window.confirm("Close this opportunity? Nobody new will be able to apply.")) {
                  run("close", () => closeOpportunity(opportunity.id), true);
                }
              }}
              className="btn btn-ghost btn-sm"
            >
              Close to new applications
            </button>
          </div>
        )}
      </div>
      <p className="mt-0.5 text-sm text-ink-2">
        Only you see these. Each shows the trust the person had when they applied.
      </p>

      {applications === null ? null : applications.length === 0 ? (
        <p className="mt-4 text-sm text-ink-3">Nobody&apos;s applied yet. Give it a few days.</p>
      ) : (
        <ul className="mt-4 divide-y divide-line rounded-md border border-line">
          {applications.map((application) => (
            <li key={application.id} className="px-4 py-4">
              <div className="flex items-start gap-3">
                <Avatar name={application.applicantName} size={28} />
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <Link href={`/profile/${application.applicantId}`} className="text-sm font-medium hover:underline">
                      {application.applicantName}
                    </Link>
                    <Badge tone={application.status === "ACCEPTED" ? "ok" : application.status === "OFFERED" ? "warn" : "neutral"}>
                      {APPLICATION_STATUS_LABELS[application.status]}
                    </Badge>
                  </div>
                  <p className="mt-0.5 text-xs text-ink-3">
                    <TrustLine trust={application} /> · {formatDate(application.createdAt)}
                  </p>
                  <p className="mt-2 text-sm whitespace-pre-line text-ink">{application.note}</p>
                  {application.proofIds.length > 0 && (
                    <p className="mt-2 flex flex-wrap gap-1.5">
                      {application.proofIds.map((proofId, index) => (
                        <Link
                          key={proofId}
                          href={`/proofs/${proofId}`}
                          className="rounded-md bg-paper-2 px-2 py-0.5 text-xs text-ink-2 hover:text-ink"
                        >
                          Proof {index + 1}
                        </Link>
                      ))}
                    </p>
                  )}
                  {application.offerMessage && ["OFFERED", "ACCEPTED"].includes(application.status) && (
                    <p className="mt-2 rounded-md bg-paper px-3 py-2 text-xs whitespace-pre-line text-ink-2">
                      <span className="font-medium text-ink-3">Your next steps: </span>
                      {application.offerMessage}
                    </p>
                  )}
                  {offering === application.id ? (
                    <form
                      className="mt-3 rounded-md border border-line p-3"
                      onSubmit={(event) => {
                        event.preventDefault();
                        run(`${application.id}-OFFERED`, async () => {
                          await decideApplication(application.id, "OFFERED", offerMessage.trim() || undefined);
                          setOffering("");
                          setOfferMessage("");
                        });
                      }}
                    >
                      <label htmlFor={`offer-${application.id}`} className="label">
                        Next steps for {application.applicantName.split(" ")[0]}
                      </label>
                      <textarea
                        id={`offer-${application.id}`}
                        value={offerMessage}
                        onChange={(e) => setOfferMessage(e.target.value)}
                        maxLength={1000}
                        rows={3}
                        placeholder="How to reach you, a start date, what to prepare."
                        className="textarea"
                      />
                      <p className="hint">Only they see this, with your offer.</p>
                      <div className="mt-3 flex justify-end gap-1.5">
                        <button type="button" onClick={() => setOffering("")} className="btn btn-ghost btn-sm">
                          Cancel
                        </button>
                        <button disabled={Boolean(busy)} className="btn btn-primary btn-sm">
                          Send offer
                        </button>
                      </div>
                    </form>
                  ) : (
                    NEXT_STEPS[application.status] && (
                      <div className="mt-3 flex flex-wrap justify-end gap-1.5">
                        {NEXT_STEPS[application.status]!.map(({ status, label, primary }) => (
                          <button
                            key={status}
                            type="button"
                            disabled={Boolean(busy)}
                            onClick={() =>
                              status === "OFFERED"
                                ? setOffering(application.id)
                                : run(`${application.id}-${status}`, () => decideApplication(application.id, status))
                            }
                            className={`btn btn-sm ${primary ? "btn-primary" : status === "DECLINED" ? "btn-ghost" : "btn-secondary"}`}
                          >
                            {label}
                          </button>
                        ))}
                      </div>
                    )
                  )}
                </div>
              </div>
            </li>
          ))}
        </ul>
      )}

      <ErrorText message={message} />
    </section>
  );
}
