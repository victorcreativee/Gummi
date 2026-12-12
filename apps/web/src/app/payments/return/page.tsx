"use client";

import Link from "next/link";
import { use, useEffect, useState } from "react";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import { payments, type PaymentResult } from "../../../lib/api";
import { formatPrice } from "../../../lib/format";
import { useStoredUser } from "../../../lib/session";

/** Flutterwave sends tx_ref, transaction_id and status; Pesapal sends OrderMerchantReference and OrderTrackingId. */
type Params = {
  tx_ref?: string;
  transaction_id?: string;
  status?: string;
  OrderMerchantReference?: string;
  OrderTrackingId?: string;
};

/** Where the checkout sends people back. Gummi asks the provider itself before saying anything is paid. */
export default function PaymentReturnPage({ searchParams }: { searchParams: Promise<Params> }) {
  const params = use(searchParams);
  const txRef = params.tx_ref ?? params.OrderMerchantReference;
  const transactionId = params.transaction_id ?? params.OrderTrackingId;
  const status = params.status;
  const user = useStoredUser();
  const [result, setResult] = useState<PaymentResult | null>(null);
  const [message, setMessage] = useState("");
  const cancelled = status === "cancelled" || status === "failed";

  useEffect(() => {
    if (!user?.id || !txRef || cancelled) return;
    payments
      .confirm(txRef, transactionId)
      .then(setResult)
      .catch((error) => setMessage(error instanceof Error ? error.message : "We couldn't check the payment"));
  }, [user?.id, txRef, transactionId, cancelled]);

  const paid = result && ["PAID", "RELEASED"].includes(result.status);
  const refunded = result?.status === "REFUNDED";

  return (
    <WorkspaceShell active="home" title="Payment">
      <main className="mx-auto max-w-md px-4 py-24 text-center">
        {cancelled ? (
          <>
            <h1 className="font-serif text-4xl tracking-tight">Payment not made</h1>
            <p className="mt-3 text-ink-2">Nothing was charged. You can try again whenever you&apos;re ready.</p>
          </>
        ) : message ? (
          <>
            <h1 className="font-serif text-4xl tracking-tight">We couldn&apos;t check it</h1>
            <p className="mt-3 text-ink-2">{message}</p>
          </>
        ) : !result ? (
          <p className="text-ink-2">Checking your payment…</p>
        ) : paid ? (
          <>
            <h1 className="font-serif text-4xl tracking-tight">Paid.</h1>
            <p className="mt-3 text-ink-2">
              {formatPrice(result.amount, result.currency)} for “{result.title}”. Gummi holds it until the work is done.
            </p>
          </>
        ) : refunded ? (
          <>
            <h1 className="font-serif text-4xl tracking-tight">Refunded</h1>
            <p className="mt-3 text-ink-2">
              Your payment went through, but “{result.title}” was no longer available, so it&apos;s on its way back to you.
            </p>
          </>
        ) : (
          <>
            <h1 className="font-serif text-4xl tracking-tight">Still confirming</h1>
            <p className="mt-3 text-ink-2">
              The payment hasn&apos;t been confirmed yet. Mobile money can take a minute: approve it on your phone, then check
              your payments page shortly.
            </p>
          </>
        )}
        <div className="mt-8 flex justify-center gap-2">
          {result?.back && (
            <Link href={result.back} className="btn btn-primary">
              Back to “{result.title}”
            </Link>
          )}
          <Link href="/payments" className="btn btn-secondary">
            Your payments
          </Link>
        </div>
      </main>
    </WorkspaceShell>
  );
}
