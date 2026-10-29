"use client";

import { useSyncExternalStore } from "react";

type LocalTimeProps = {
  iso: string;
  options?: Intl.DateTimeFormatOptions;
};

const noop = () => () => {};

/**
 * A moment shown in the viewer's own timezone. The server doesn't know it, so the
 * server render is empty and the browser fills it in.
 */
export default function LocalTime({ iso, options }: LocalTimeProps) {
  const text = useSyncExternalStore(
    noop,
    () => new Date(iso).toLocaleString("en-US", options),
    () => ""
  );
  return (
    <time dateTime={iso} suppressHydrationWarning>
      {text}
    </time>
  );
}

export const DAY_AND_TIME: Intl.DateTimeFormatOptions = {
  weekday: "short",
  month: "short",
  day: "numeric",
  hour: "numeric",
  minute: "2-digit",
};
