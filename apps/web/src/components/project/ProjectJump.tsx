"use client";

import { useEffect, useState } from "react";
import JumpAction from "../ui/JumpAction";
import { getMyMembership, type ProjectMember } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

/**
 * The sidebar's main action on a recruiting project. The public team list hides invites and
 * declined requests, so the viewer's own place is checked before offering "Ask to join".
 */
export default function ProjectJump({ projectId, excludeIds }: { projectId: string; excludeIds: string[] }) {
  const user = useStoredUser();
  const userId = user?.id;
  const [mine, setMine] = useState<ProjectMember | null | undefined>(undefined);

  useEffect(() => {
    if (!userId || excludeIds.includes(userId)) return;
    getMyMembership(projectId)
      .then((member) => setMine(member ?? null))
      .catch(() => setMine(null));
  }, [userId, projectId, excludeIds]);

  if (userId && !excludeIds.includes(userId)) {
    if (mine === undefined || mine?.status === "DECLINED") return null;
    if (mine?.status === "INVITED") {
      return <JumpAction label="Answer the invite" target="join" loginLabel="Log in to join" excludeIds={[]} />;
    }
  }
  return <JumpAction label="Ask to join" target="join" loginLabel="Log in to join" excludeIds={excludeIds} />;
}
