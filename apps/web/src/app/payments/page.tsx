"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import Badge from "../../components/ui/Badge";
import { payments, type MyMoney } from "../../lib/api";
import { formatCents, formatDate, formatPrice } from "../../lib/format";
import { useStoredUser } from "../../lib/session";

const PAID_LABELS: Record<string, { label: string; tone: "ok" | "warn" | "neutral" | "brand" }> = {
  PAID: { label: "Held by Gummi", tone: "brand" },
  RELEASED: { label: "Paid out", tone: "ok" },
  REFUNDED: { label: "Refunded", tone: "neutral" },
  FAILED: { label: "Not completed", tone: "neutral" },
};

/** What you've paid, what you've earned, and where Gummi sends your earnings. */
export default function PaymentsPage() {
  const user = useStoredUser();
  const [money, setMoney] = useState<MyMoney | null>(null);
  const [network, setNetwork] = useState("MTN");
  const [phone, setPhone] = useState("");
  const [name, setName] = useState("");
  const [message, setMessage] = useState("");
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    if (!user?.id) return;
    payments
      .mine()
      .then((m) => {
        setMoney(m);
        if (m.payoutMethod) {
          setNetwork(m.payoutMethod.network);
          setPhone(m.payoutMethod.phone);
          setName(m.payoutMethod.accountName);
        }
      })
      .catch(() => setMoney(null));
  }, [user?.id]);

  async function save(event: FormEvent) {
    event.preventDefault();
    setMessage("");
    setSaved(false);
    try {
      setMoney(await payments.setPayoutMethod(network, phone, name));
      setSaved(true);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't save your payout details");
    }
  }

  const owed = money?.earned.filter((p) => p.status === "OWED") ?? [];

  return (
    <WorkspaceShell active="journey" title="Payments">
      <main className="page-form">
        <h1 className="font-serif text-4xl tracking-tight md:text-5xl">Payments</h1>
        <p className="mt-2 text-ink-2">
          Money you pay is held by Gummi until the work is done. Money you earn is sent to your mobile money account.
        </p>

        {!user ? (
          <p className="mt-8 text-sm">
            <Link href="/login" className="link font-medium">
              Log in
            </Link>{" "}
            to see your payments.
          </p>
        ) : money ? (
          <>
            {money.testMode && (
              <p className="mt-6 rounded-md border border-warn/40 px-3 py-2 text-sm text-ink-2">
                Test mode: Gummi is running without payment keys, so no real money moves.
              </p>
            )}

            <section className="mt-10">
              <h2 className="text-lg font-semibold tracking-tight">Your earnings</h2>
              {money.earned.length === 0 ? (
                <p className="mt-2 text-sm text-ink-3">Nothing yet. Earnings appear here when a client confirms your work, or a paid session ends.</p>
              ) : (
                <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
                  {money.earned.map((p) => (
                    <li key={p.id} className="flex items-center gap-3 px-4 py-3">
                      <div className="min-w-0 flex-1">
                        <p className="truncate text-sm font-medium">{p.title}</p>
                        <p className="text-xs text-ink-3">
                          {p.status === "SENT" ? `Sent ${formatDate(p.sentAt!)}` : `Released ${formatDate(p.createdAt)}`}
                        </p>
                      </div>
                      <span className="text-sm font-semibold tabular-nums">{formatCents(p.amountMinor, p.currency)}</span>
                      <Badge tone={p.status === "SENT" ? "ok" : "warn"}>{p.status === "SENT" ? "Sent" : "On its way"}</Badge>
                    </li>
                  ))}
                </ul>
              )}
            </section>

            <section className="mt-10">
              <h2 className="text-lg font-semibold tracking-tight">Where to send your earnings</h2>
              <p className="mt-1 text-sm text-ink-2">
                {owed.length > 0 && !money.payoutMethod
                  ? "You have money waiting. Add your mobile money details so Gummi can send it."
                  : "Gummi sends earnings to Rwandan mobile money."}
              </p>
              <form onSubmit={save} className="mt-4 space-y-4 rounded-lg border border-line p-5">
                <div className="grid gap-4 sm:grid-cols-2">
                  <div>
                    <label htmlFor="network" className="label">
                      Network
                    </label>
                    <select id="network" value={network} onChange={(e) => setNetwork(e.target.value)} className="input">
                      <option value="MTN">MTN Mobile Money</option>
                      <option value="MPS">Other network (MPS)</option>
                    </select>
                  </div>
                  <div>
                    <label htmlFor="phone" className="label">
                      Mobile number
                    </label>
                    <input id="phone" value={phone} onChange={(e) => setPhone(e.target.value)} required placeholder="0788 123 456" className="input" />
                  </div>
                </div>
                <div>
                  <label htmlFor="account-name" className="label">
                    Name on the account
                  </label>
                  <input id="account-name" value={name} onChange={(e) => setName(e.target.value)} required maxLength={120} className="input" />
                </div>
                {message && (
                  <p role="alert" className="text-sm text-danger">
                    {message}
                  </p>
                )}
                <div className="flex items-center justify-end gap-3">
                  {saved && <span className="text-sm text-ok">Saved</span>}
                  <button className="btn btn-primary btn-sm">Save</button>
                </div>
              </form>
              <p className="mt-2 text-xs text-ink-3">Only you and the people who run Gummi see these details.</p>
            </section>

            <section className="mt-10">
              <h2 className="text-lg font-semibold tracking-tight">What you&apos;ve paid</h2>
              {money.paid.length === 0 ? (
                <p className="mt-2 text-sm text-ink-3">No payments yet.</p>
              ) : (
                <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
                  {money.paid.map((p) => (
                    <li key={p.id} className="flex items-center gap-3 px-4 py-3">
                      <div className="min-w-0 flex-1">
                        <p className="truncate text-sm font-medium">{p.title}</p>
                        <p className="text-xs text-ink-3">
                          {formatDate(p.paidAt ?? p.createdAt)}
                          {p.note ? ` · ${p.note}` : ""}
                        </p>
                      </div>
                      <span className="text-sm font-semibold tabular-nums">{formatPrice(p.amount, p.currency)}</span>
                      <Badge tone={PAID_LABELS[p.status]?.tone ?? "neutral"}>{PAID_LABELS[p.status]?.label ?? p.status}</Badge>
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </>
        ) : null}
      </main>
    </WorkspaceShell>
  );
}
