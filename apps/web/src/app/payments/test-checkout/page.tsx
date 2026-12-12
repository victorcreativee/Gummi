"use client";

import { use, useState } from "react";
import { useRouter } from "next/navigation";
import { payments } from "../../../lib/api";

/**
 * Only reachable when Gummi runs on a computer without payment keys. It stands in for the
 * real checkout so the whole flow can be tried, and says plainly that no money moves.
 */
export default function TestCheckoutPage({ searchParams }: { searchParams: Promise<{ tx_ref?: string }> }) {
  const { tx_ref: txRef } = use(searchParams);
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  async function pay() {
    if (!txRef) return;
    setBusy(true);
    setMessage("");
    try {
      await payments.completeTest(txRef);
      router.push(`/payments/return?tx_ref=${encodeURIComponent(txRef)}&status=successful`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't complete the test payment");
      setBusy(false);
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center bg-canvas px-4 text-ink">
      <div className="w-full max-w-sm rounded-lg border border-warn/40 p-6">
        <p className="text-xs font-semibold tracking-wide text-warn uppercase">Test checkout</p>
        <h1 className="mt-2 text-xl font-semibold">No money moves here</h1>
        <p className="mt-2 text-sm text-ink-2">
          Gummi is running without payment keys, so this page stands in for the real checkout. Add Pesapal or
          Flutterwave keys to infrastructure/payments.env and people will pay by mobile money or card instead.
        </p>
        {message && (
          <p role="alert" className="mt-3 text-sm text-danger">
            {message}
          </p>
        )}
        <div className="mt-6 flex gap-2">
          <button type="button" disabled={busy || !txRef} onClick={pay} className="btn btn-primary flex-1">
            Pay (test)
          </button>
          <button
            type="button"
            onClick={() => router.push(`/payments/return?tx_ref=${encodeURIComponent(txRef ?? "")}&status=cancelled`)}
            className="btn btn-ghost"
          >
            Cancel
          </button>
        </div>
      </div>
    </main>
  );
}
