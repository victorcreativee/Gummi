"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Modal from "../ui/Modal";
import ProofForm from "./ProofForm";
import { PencilIcon } from "../ui/Icons";
import { deleteProof, updateProof, type ProofInput } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

type OwnerActionsProps = {
  proofId: string;
  ownerId: string;
  reviewCount: number;
  isChallengeAnswer: boolean;
  current: ProofInput;
};

/** Edit (until the first review) and delete, for the person who shared the proof. */
export default function OwnerActions({ proofId, ownerId, reviewCount, isChallengeAnswer, current }: OwnerActionsProps) {
  const router = useRouter();
  const user = useStoredUser();
  const [editing, setEditing] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [message, setMessage] = useState("");

  if (!user || user.id !== ownerId) return null;
  const editable = reviewCount === 0;

  async function handleSave(values: ProofInput) {
    await updateProof(proofId, values);
    setEditing(false);
    router.refresh();
  }

  async function handleDelete() {
    const warning =
      reviewCount > 0
        ? `Delete this proof? Its ${reviewCount} ${reviewCount === 1 ? "review" : "reviews"} will be deleted too. This can't be undone.`
        : "Delete this proof? This can't be undone.";
    if (!window.confirm(warning)) return;

    setDeleting(true);
    setMessage("");
    try {
      await deleteProof(proofId);
      router.push("/dashboard#ledger");
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Could not delete the proof");
      setDeleting(false);
    }
  }

  return (
    <div className="mt-6">
      <div className="flex flex-wrap items-center gap-2">
        {editable ? (
          <button type="button" onClick={() => setEditing(true)} className="btn btn-secondary btn-sm">
            <PencilIcon size={13} /> Edit
          </button>
        ) : (
          <span className="text-xs text-ink-3">Reviewed proofs can&apos;t be edited, so reviews stay fair.</span>
        )}
        <button
          type="button"
          onClick={handleDelete}
          disabled={deleting}
          className="btn btn-ghost btn-sm text-danger"
        >
          {deleting ? "Deleting…" : "Delete"}
        </button>
      </div>
      {message && (
        <p role="alert" className="mt-3 text-sm text-danger">
          {message}
        </p>
      )}

      <Modal
        open={editing}
        onClose={() => setEditing(false)}
        title="Edit proof"
        description="You can edit until the first review arrives."
        width="max-w-2xl"
      >
        {editing && (
          <ProofForm
            initial={current}
            lockedFieldAndType={isChallengeAnswer}
            submitLabel="Save changes"
            submittingLabel="Saving…"
            onSubmit={handleSave}
            onCancel={() => setEditing(false)}
          />
        )}
      </Modal>
    </div>
  );
}
