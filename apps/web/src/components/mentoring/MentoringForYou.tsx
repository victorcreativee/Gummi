"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { mentoring, type MyMentoring } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

/** One line on Learn about someone's mentoring: asks waiting on them, or who they're working with. */
export default function MentoringForYou() {
  const user = useStoredUser();
  const userId = user?.id;
  const [data, setData] = useState<MyMentoring | null>(null);

  useEffect(() => {
    if (!userId) return;
    mentoring.mine().then(setData).catch(() => setData(null));
  }, [userId]);

  if (!data) return null;
  const asks = data.asMentor.filter((l) => l.mentorship.status === "ASKED").length;
  const mentees = data.asMentor.filter((l) => l.mentorship.status === "ACTIVE").length;
  const mentors = data.asMentee.filter((l) => l.mentorship.status === "ACTIVE").length;
  const feedback = data.asMentee.filter((l) => l.mentorship.status === "ENDED" && l.mentorship.helpful == null).length;

  const parts: string[] = [];
  if (asks) parts.push(asks === 1 ? "1 person asked you to mentor them" : `${asks} people asked you to mentor them`);
  if (feedback) parts.push("say how your mentoring went");
  if (mentors) parts.push(mentors === 1 ? "1 mentor" : `${mentors} mentors`);
  if (mentees) parts.push(mentees === 1 ? "you mentor 1 person" : `you mentor ${mentees} people`);

  let text: string;
  if (parts.length > 0) text = parts.join(" · ");
  else if (user?.role === "MEMBER" && data.canMentorIn.length === 0) text = "Find a mentor a few steps ahead of you in your field.";
  else if (data.canMentorIn.length > 0 && data.offers.length === 0) text = "You can mentor new members in your field.";
  else return null;

  return (
    <Link
      href={parts.length > 0 || data.canMentorIn.length > 0 ? "/learn/mentoring" : "/learn/mentors"}
      className={`mt-8 flex items-center justify-between gap-3 rounded-lg border px-4 py-3 text-sm hover:bg-paper ${
        asks || feedback ? "border-clay/40" : "border-line"
      }`}
    >
      <span className="min-w-0">
        <span className="font-medium">Mentoring</span>
        <span className="text-ink-2"> · {text.charAt(0).toUpperCase() + text.slice(1)}</span>
      </span>
      <span className="shrink-0 text-ink-3">Open</span>
    </Link>
  );
}
