"use client";

import { useEffect, useState } from "react";
import Badge from "../ui/Badge";
import { SparkIcon } from "../ui/Icons";
import { getMySkillEvaluation, requestSkillEvaluation, type MySkillEvaluation } from "../../lib/api";

const EVIDENCE = {
  STRONG: { tone: "ok", label: "Strong" },
  ADEQUATE: { tone: "warn", label: "Adequate" },
  THIN: { tone: "neutral", label: "Thin" },
} as const;

const POLL_MS = 3000;
const MAX_POLLS = 40;

/** The AI's written view, private to you. It stays out of sight until an API key is set. */
export default function AiSkillEvaluation({ version }: { version: string }) {
  const [evaluation, setEvaluation] = useState<MySkillEvaluation | null>(null);
  const [polls, setPolls] = useState(0);
  const [message, setMessage] = useState("");

  useEffect(() => {
    getMySkillEvaluation().then(setEvaluation).catch(() => setEvaluation(null));
  }, [version]);

  const running = evaluation?.status === "PENDING" && polls < MAX_POLLS;
  useEffect(() => {
    if (!running) return;
    const timer = setTimeout(() => {
      getMySkillEvaluation().then(setEvaluation).catch(() => setEvaluation(null));
      setPolls((count) => count + 1);
    }, POLL_MS);
    return () => clearTimeout(timer);
  }, [running, polls]);

  if (!evaluation?.available) return null;

  function start() {
    setMessage("");
    setPolls(0);
    requestSkillEvaluation()
      .then(setEvaluation)
      .catch((error) => setMessage(error instanceof Error ? error.message : "Could not start your evaluation"));
  }

  const reading = evaluation.reading;

  return (
    <div className="card mt-3 p-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="flex items-center gap-2 text-sm font-medium">
          <SparkIcon size={15} className="text-brand" /> AI evaluation
        </p>
        {running ? (
          <span className="text-xs text-ink-3">Reading your work…</span>
        ) : (
          (!reading || !evaluation.current) && (
            <button type="button" onClick={start} className="btn btn-secondary btn-sm">
              {reading ? "Update evaluation" : "Evaluate my skills"}
            </button>
          )
        )}
      </div>
      <p className="mt-1 text-xs text-ink-3">
        Private to you. It reads your work and suggests what to improve; only people&apos;s reviews change
        your levels.
      </p>

      {evaluation.status === "FAILED" && !running && (
        <p className="mt-3 text-sm text-danger">The evaluation didn&apos;t finish. Please try again.</p>
      )}
      {message && (
        <p role="alert" className="mt-3 text-sm text-danger">
          {message}
        </p>
      )}

      {reading && (
        <div className="mt-3 space-y-3 border-t border-line pt-3">
          <p className="text-sm leading-6 text-ink">{reading.overall}</p>
          <ul className="space-y-3">
            {reading.skills.map((item) => (
              <li key={item.skill}>
                <div className="flex items-center gap-2">
                  <p className="text-sm font-medium">{item.skill}</p>
                  <Badge tone={EVIDENCE[item.evidence].tone}>{EVIDENCE[item.evidence].label}</Badge>
                </div>
                <p className="mt-1 text-sm leading-6 text-ink-2">{item.finding}</p>
                <p className="mt-0.5 text-xs text-ink-3">Next: {item.nextStep}</p>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
