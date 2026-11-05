"use client";

import { useState } from "react";
import { CheckIcon, ExternalIcon } from "../ui/Icons";

/** A profile is meant to be shared, so copying its link is one click. */
export default function ShareProfile() {
  const [copied, setCopied] = useState(false);

  function copy() {
    navigator.clipboard
      .writeText(window.location.href)
      .then(() => {
        setCopied(true);
        setTimeout(() => setCopied(false), 2000);
      })
      .catch(() => {});
  }

  return (
    <button type="button" onClick={copy} className="btn btn-ghost btn-sm">
      {copied ? <CheckIcon size={14} /> : <ExternalIcon size={14} />}
      {copied ? "Link copied" : "Copy link"}
    </button>
  );
}
