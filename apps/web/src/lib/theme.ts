"use client";

import { useSyncExternalStore } from "react";

export type ThemeChoice = "light" | "dark" | "system";

const KEY = "gummi-theme";
const CHANGED = "gummi-theme-changed";

function subscribe(onChange: () => void) {
  const system = window.matchMedia("(prefers-color-scheme: dark)");
  window.addEventListener(CHANGED, onChange);
  window.addEventListener("storage", onChange);
  system.addEventListener("change", onChange);
  return () => {
    window.removeEventListener(CHANGED, onChange);
    window.removeEventListener("storage", onChange);
    system.removeEventListener("change", onChange);
  };
}

function savedChoice(): ThemeChoice {
  try {
    const saved = localStorage.getItem(KEY);
    return saved === "light" || saved === "dark" ? saved : "system";
  } catch {
    return "system";
  }
}

/** Saves the choice and applies it at once. "system" follows the device again. */
export function setTheme(choice: ThemeChoice) {
  try {
    if (choice === "system") localStorage.removeItem(KEY);
    else localStorage.setItem(KEY, choice);
  } catch {
    // Private windows can block storage; the switch still works for this visit.
  }
  if (choice === "system") delete document.documentElement.dataset.theme;
  else document.documentElement.dataset.theme = choice;
  window.dispatchEvent(new Event(CHANGED));
}

export function useThemeChoice() {
  return useSyncExternalStore(subscribe, savedChoice, () => "system" as ThemeChoice);
}

/** Whether the page is dark right now, whichever way that was decided. */
export function useIsDark() {
  return useSyncExternalStore(
    subscribe,
    () => {
      const choice = savedChoice();
      return choice === "system" ? window.matchMedia("(prefers-color-scheme: dark)").matches : choice === "dark";
    },
    () => false
  );
}
