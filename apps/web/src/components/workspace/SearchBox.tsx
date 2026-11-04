"use client";

import { useEffect, useRef } from "react";
import { SearchIcon } from "../ui/Icons";

/**
 * Search across people, projects and challenges from any page. Results open in Explore.
 * Press / or ⌘K to jump to it.
 */
export default function SearchBox() {
  const input = useRef<HTMLInputElement>(null);

  useEffect(() => {
    function onKey(event: KeyboardEvent) {
      const typing = event.target instanceof HTMLElement && event.target.closest("input, textarea, select, [contenteditable]");
      if ((event.key === "k" && (event.metaKey || event.ctrlKey)) || (event.key === "/" && !typing)) {
        event.preventDefault();
        input.current?.focus();
        input.current?.select();
      }
    }
    document.addEventListener("keydown", onKey);
    return () => document.removeEventListener("keydown", onKey);
  }, []);

  return (
    <form action="/explore" role="search" className="relative w-full">
      <SearchIcon
        size={15}
        className="pointer-events-none absolute top-1/2 left-2.5 -translate-y-1/2 text-ink-3"
      />
      <input
        ref={input}
        name="q"
        type="search"
        aria-label="Search GUMMI"
        placeholder="Search people, projects, challenges"
        className="h-8 w-full rounded-md border border-line bg-paper pr-12 pl-8 text-sm text-ink outline-none placeholder:text-ink-3 hover:border-line-2 focus:border-brand focus:bg-canvas focus:ring-3 focus:ring-brand/15"
      />
      <kbd className="kbd pointer-events-none absolute top-1/2 right-2 -translate-y-1/2">⌘K</kbd>
    </form>
  );
}
