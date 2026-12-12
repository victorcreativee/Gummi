"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { getUserProofs, mentoring, type MentorOffer, type Mentorship } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

type MyProof = { id: string; title: string };

/** On a mentor's page: ask them, or see where your ask stands. */
export default function AskMentor({ offer, spotsLeft }: { offer: MentorOffer; spotsLeft: number }) {
  const router = useRouter();
  const user = useStoredUser();
  const userId = user?.id;
  const [existing, setExisting] = useState<Mentorship | null | undefined>(undefined);
  const [proofs, setProofs] = useState<MyProof[]>([]);
  const [goal, setGoal] = useState("");
  const [proofId, setProofId] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  useEffect(() => {
    if (!userId) return;
    mentoring
      .mine()
      .then((mine) => {
        // The most recent one with this mentor in this field. A "no" only counts for 30 days.
        const now = Date.now();
        const latest = mine.asMentee.map((l) => l.mentorship).find((m) => m.offerId === offer.id) ?? null;
        const stale = latest?.status === "DECLINED" && latest.endedAt && now - new Date(latest.endedAt).getTime() >= 30 * 86400000;
        setExisting(stale ? null : latest);
      })
      .catch(() => setExisting(null));
    getUserProofs(userId)
      .then((list: MyProof[]) => setProofs(list))
      .catch(() => setProofs([]));
  }, [userId, offer.id]);

  async function send(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setMessage("");
    try {
      const saved = await mentoring.ask(offer.id, goal, proofId || undefined);
      router.push(`/learn/mentoring/${saved.id}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't send your ask");
      setBusy(false);
    }
  }

  const name = offer.mentorName || "this mentor";
  const first = name.split(" ")[0];

  if (!user) {
    return (
      <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
        <Link href="/login" className="link font-medium">
          Log in
        </Link>{" "}
        to ask {first} to mentor you.
      </p>
    );
  }
  if (user.id === offer.mentorId) {
    return (
      <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
        This is how members see your offer.{" "}
        <Link href="/learn/mentoring" className="link font-medium">
          Change it
        </Link>
      </p>
    );
  }
  if (user.role !== "MEMBER") {
    return (
      <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
        Mentoring is for members finding their feet in a field.
      </p>
    );
  }
  if (existing === undefined) return null;

  if (existing && existing.status !== "ENDED") {
    const text =
      existing.status === "ASKED"
        ? `You asked ${first}. They'll answer soon.`
        : existing.status === "ACTIVE"
          ? `${first} is mentoring you.`
          : `${first} couldn't take you on this time. Another mentor in this field might.`;
    return (
      <div className="flex flex-col gap-3 rounded-lg border border-line p-4 sm:flex-row sm:items-center sm:justify-between">
        <p className="text-sm text-ink-2">{text}</p>
        {existing.status === "DECLINED" ? (
          <Link href={`/learn/mentors?career=${offer.career}`} className="btn btn-secondary btn-sm shrink-0">
            Other mentors
          </Link>
        ) : (
          <Link href={`/learn/mentoring/${existing.id}`} className="btn btn-secondary btn-sm shrink-0">
            Open
          </Link>
        )}
      </div>
    );
  }
  if (!offer.open) {
    return (
      <p className="rounded-lg border border-line bg-paper px-4 py-3 text-sm text-ink-2">
        {first} isn&apos;t taking anyone new right now.
      </p>
    );
  }

  return (
    <form onSubmit={send} className="space-y-4 rounded-lg border border-line p-5">
      <div>
        <h3 className="text-sm font-semibold">Ask {first} to mentor you</h3>
        <p className="mt-1 text-sm text-ink-2">
          {spotsLeft > 0
            ? "Only they see this. If they say yes, you'll plan your first talk together."
            : "Their spots are full right now. You can still ask, and they'll answer when someone finishes."}
        </p>
      </div>
      <div>
        <label htmlFor="mentor-goal" className="label">
          What you&apos;re working towards
        </label>
        <textarea
          id="mentor-goal"
          value={goal}
          onChange={(e) => setGoal(e.target.value)}
          required
          minLength={30}
          maxLength={600}
          rows={4}
          placeholder="Where you are now, where you want to be, and where you're stuck."
          className="textarea"
        />
        <p className="hint">{goal.trim().length < 30 ? "At least 30 characters." : `${goal.trim().length} / 600`}</p>
      </div>
      <div>
        <label htmlFor="mentor-proof" className="label">
          Work to show them <span className="font-normal text-ink-3">(optional)</span>
        </label>
        <select id="mentor-proof" value={proofId} onChange={(e) => setProofId(e.target.value)} className="input">
          <option value="">{proofs.length === 0 ? "You haven't posted any proof yet" : "None"}</option>
          {proofs.map((p) => (
            <option key={p.id} value={p.id}>
              {p.title}
            </option>
          ))}
        </select>
        <p className="hint">It helps them see where you are now.</p>
      </div>
      {message && (
        <p role="alert" className="text-sm text-danger">
          {message}
        </p>
      )}
      <div className="flex justify-end">
        <button disabled={busy} className="btn btn-primary btn-sm">
          {busy ? "Sending…" : `Ask ${first}`}
        </button>
      </div>
    </form>
  );
}
