"use client";

import { useEffect, useState } from "react";

/** Light or dark for the home page: follows the system until the visitor picks, then remembers. */
export default function ThemeToggle() {
  const [dark, setDark] = useState<boolean | null>(null);

  useEffect(() => {
    const page = document.getElementById("lp");
    const query = window.matchMedia("(prefers-color-scheme: dark)");
    const read = () => setDark(page?.dataset.theme === "dark" || (!page?.dataset.theme && query.matches));
    read();
    query.addEventListener("change", read);
    return () => query.removeEventListener("change", read);
  }, []);

  function toggle() {
    const page = document.getElementById("lp");
    if (!page) return;
    const next = dark ? "light" : "dark";
    page.dataset.theme = next;
    try {
      localStorage.setItem("gummi-theme", next);
    } catch {
      // Private windows can block storage; the switch still works for this visit.
    }
    setDark(!dark);
  }

  return (
    <button
      type="button"
      onClick={toggle}
      className="theme-toggle"
      aria-label={dark ? "Switch to light mode" : "Switch to dark mode"}
      title="Switch theme"
    >
      <svg className="icon-sun" viewBox="0 0 24 24" aria-hidden="true">
        <circle cx="12" cy="12" r="4" />
        <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" />
      </svg>
      <svg className="icon-moon" viewBox="0 0 24 24" aria-hidden="true">
        <path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z" />
      </svg>
    </button>
  );
}
