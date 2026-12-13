"use client";

import { useEffect, useState } from "react";
import { notificationSettings } from "../../lib/api";

/** Quietens one community's notifications for this person. They still land in the list, already read. */
export default function MuteButton({ communityId }: { communityId: string }) {
  const [muted, setMuted] = useState<boolean | null>(null);

  useEffect(() => {
    notificationSettings
      .communityMuted(communityId)
      .then((r) => setMuted(r.muted))
      .catch(() => setMuted(null));
  }, [communityId]);

  if (muted === null) return null;

  return (
    <button
      type="button"
      onClick={() =>
        notificationSettings
          .muteCommunity(communityId, !muted)
          .then(() => setMuted(!muted))
          .catch(() => {})
      }
      aria-pressed={muted}
      className="btn btn-ghost btn-sm"
    >
      {muted ? "Unmute" : "Mute"}
    </button>
  );
}
