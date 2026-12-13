"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import Avatar from "../ui/Avatar";
import {
  BriefcaseIcon,
  UserIcon,
  ChevronDownIcon,
  ExternalIcon,
  LogoutIcon,
  RouteIcon,
  TargetIcon,
  ToolIcon,
} from "../ui/Icons";
import { NAV, type WorkspaceSection } from "./WorkspaceSidebar";
import { ROLE_LABELS, normalizeRole } from "../../lib/roles";
import { setTheme, useThemeChoice, type ThemeChoice } from "../../lib/theme";

type AccountMenuProps = {
  userId: string;
  fullName?: string;
  role?: string;
  active: WorkspaceSection;
  isAdmin?: boolean;
  onLogout: () => void;
};

const THEMES: { value: ThemeChoice; label: string }[] = [
  { value: "light", label: "Light" },
  { value: "dark", label: "Dark" },
  { value: "system", label: "Auto" },
];

const item =
  "flex w-full items-center gap-2.5 rounded-md px-2 py-1.5 text-left text-sm text-ink-2 hover:bg-paper-2 hover:text-ink";

/** The signed-in person, with their pages and log out. On phones it also carries the navigation. */
export default function AccountMenu({
  userId,
  fullName,
  role,
  active,
  isAdmin = false,
  onLogout,
}: AccountMenuProps) {
  const [open, setOpen] = useState(false);
  const menu = useRef<HTMLDivElement>(null);
  const theme = useThemeChoice();

  useEffect(() => {
    if (!open) return;
    function onClick(event: MouseEvent) {
      if (!menu.current?.contains(event.target as Node)) setOpen(false);
    }
    function onKey(event: KeyboardEvent) {
      if (event.key === "Escape") setOpen(false);
    }
    document.addEventListener("mousedown", onClick);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("mousedown", onClick);
      document.removeEventListener("keydown", onKey);
    };
  }, [open]);

  const roleLabel = ROLE_LABELS[normalizeRole(role)];

  return (
    <div ref={menu} className="relative ml-1">
      <button
        type="button"
        onClick={() => setOpen((value) => !value)}
        aria-haspopup="menu"
        aria-expanded={open}
        className="flex items-center gap-2 rounded-md py-1 pr-1.5 pl-1 hover:bg-paper-2 sm:pl-2"
      >
        <span className="hidden text-right leading-tight sm:block">
          <span className="block max-w-40 truncate text-sm font-medium text-ink">
            {fullName || "You"}
          </span>
          <span className="block text-xs text-ink-3">{roleLabel}</span>
        </span>
        <Avatar name={fullName} size={28} />
        <ChevronDownIcon size={14} className="text-ink-3" />
      </button>

      {open && (
        <div
          role="menu"
          className="absolute right-0 z-40 mt-1.5 w-60 rounded-lg border border-line bg-canvas p-1.5 shadow-[0_12px_32px_-12px_rgba(31,35,40,0.25)]"
        >
          <div className="flex items-center gap-2.5 px-2 py-2">
            <Avatar name={fullName} size={32} />
            <div className="min-w-0">
              <p className="truncate text-sm font-medium">
                {fullName || "You"}
              </p>
              <p className="text-xs text-ink-3">{roleLabel}</p>
            </div>
          </div>

          <div className="my-1 border-t border-line" />
          <Link
            href="/dashboard"
            role="menuitem"
            className={item}
            onClick={() => setOpen(false)}
          >
            <RouteIcon size={15} /> My Journey
          </Link>
          <Link
            href={`/profile/${userId}`}
            role="menuitem"
            className={item}
            onClick={() => setOpen(false)}
          >
            <ExternalIcon size={15} /> Public profile
          </Link>
          <Link
            href="/payments"
            role="menuitem"
            className={item}
            onClick={() => setOpen(false)}
          >
            <BriefcaseIcon size={15} /> Payments
          </Link>
          <Link
            href="/settings/account"
            role="menuitem"
            className={item}
            onClick={() => setOpen(false)}
          >
            <UserIcon size={15} /> Account
          </Link>
          {isAdmin && (
            <Link
              href="/admin"
              role="menuitem"
              className={item}
              onClick={() => setOpen(false)}
            >
              <ToolIcon size={15} /> Admin
            </Link>
          )}
          {normalizeRole(role) === "EXPERT" && (
            <Link
              href="/train"
              role="menuitem"
              className={item}
              onClick={() => setOpen(false)}
            >
              <TargetIcon size={15} /> Train the evaluator
            </Link>
          )}

          {/* The sidebar is hidden on smaller screens, so its actions and sections live here. */}
          <div className="lg:hidden">
            <div className="my-1 border-t border-line" />
            {NAV.filter((n) => n.section !== "journey").map(
              ({ section, label, icon: Icon, href }) => (
                <Link
                  key={section}
                  href={href}
                  role="menuitem"
                  aria-current={active === section ? "page" : undefined}
                  className={`${item} ${active === section ? "bg-paper-2 font-medium text-ink" : ""}`}
                  onClick={() => setOpen(false)}
                >
                  <Icon size={15} /> {label}
                </Link>
              ),
            )}
          </div>

          <div className="my-1 border-t border-line" />
          <div className="flex items-center justify-between gap-3 px-2 py-1.5">
            <span className="text-sm text-ink-2">Theme</span>
            <div
              role="group"
              aria-label="Theme"
              className="flex rounded-md bg-paper-2 p-0.5"
            >
              {THEMES.map(({ value, label }) => (
                <button
                  key={value}
                  type="button"
                  aria-pressed={theme === value}
                  onClick={() => setTheme(value)}
                  className={`rounded px-2 py-0.5 text-xs ${
                    theme === value
                      ? "bg-canvas font-medium text-ink shadow-sm"
                      : "text-ink-3 hover:text-ink"
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>

          <div className="my-1 border-t border-line" />
          <button
            type="button"
            role="menuitem"
            onClick={onLogout}
            className={item}
          >
            <LogoutIcon size={15} /> Log out
          </button>
        </div>
      )}
    </div>
  );
}
