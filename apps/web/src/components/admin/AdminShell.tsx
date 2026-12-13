"use client";

import Link from "next/link";
import type { ReactNode } from "react";
import { useRouter } from "next/navigation";
import Logo from "../ui/Logo";
import { BriefcaseIcon, CompassIcon, FolderIcon, LogoutIcon, RouteIcon, TargetIcon, ToolIcon, UserIcon } from "../ui/Icons";
import { setTheme, useThemeChoice, type ThemeChoice } from "../../lib/theme";
import { signOut, useStoredUser } from "../../lib/session";

export type AdminSection = "pulse" | "reports" | "copies" | "people" | "payouts" | "evaluator" | "questions";

export const ADMIN_NAV: { section: AdminSection; label: string; icon: typeof UserIcon }[] = [
  { section: "reports", label: "Reports", icon: TargetIcon },
  { section: "pulse", label: "Pulse", icon: CompassIcon },
  { section: "copies", label: "Possible copies", icon: FolderIcon },
  { section: "people", label: "People", icon: UserIcon },
  { section: "payouts", label: "Payouts", icon: BriefcaseIcon },
  { section: "evaluator", label: "Evaluator", icon: RouteIcon },
  { section: "questions", label: "Test questions", icon: ToolIcon },
];

const THEMES: { value: ThemeChoice; label: string }[] = [
  { value: "light", label: "Light" },
  { value: "dark", label: "Dark" },
  { value: "system", label: "Auto" },
];

/** The admin's own workspace: running Gummi, not using it, so none of the member's pages. */
export default function AdminShell({
  active,
  openReports = 0,
  children,
}: {
  active: AdminSection;
  openReports?: number;
  children: ReactNode;
}) {
  const router = useRouter();
  const user = useStoredUser();
  const theme = useThemeChoice();

  function logout() {
    signOut();
    router.push("/login");
  }

  const links = ADMIN_NAV.map(({ section, label, icon: Icon }) => {
    const current = active === section;
    return { section, label, Icon, current, count: section === "reports" ? openReports : 0 };
  });

  return (
    <div className="flex min-h-screen bg-canvas text-ink">
      <aside className="sticky top-0 hidden h-screen w-60 shrink-0 flex-col border-r border-line bg-paper lg:flex">
        <div className="flex h-14 items-center gap-2 px-4">
          <Logo href="/admin" />
          <span className="rounded border border-line px-1.5 py-0.5 text-[11px] font-medium text-ink-2">Admin</span>
        </div>
        <nav className="mt-3 px-2" aria-label="Admin">
          {links.map(({ section, label, Icon, current, count }) => (
            <Link
              key={section}
              href={`/admin?section=${section}`}
              aria-current={current ? "page" : undefined}
              className={`flex items-center gap-2.5 rounded-md px-2 py-1.5 text-sm ${
                current ? "bg-paper-2 font-medium text-ink" : "text-ink-2 hover:bg-paper-2"
              }`}
            >
              <Icon size={15} />
              <span className="flex-1">{label}</span>
              {count > 0 && <span className="text-xs font-medium text-warn tabular-nums">{count}</span>}
            </Link>
          ))}
        </nav>

        <div className="mt-auto space-y-1 border-t border-line p-2">
          <Link href="/explore" className="flex items-center gap-2.5 rounded-md px-2 py-1.5 text-sm text-ink-2 hover:bg-paper-2">
            <CompassIcon size={15} /> See Gummi as members do
          </Link>
          <div className="flex items-center justify-between gap-2 px-2 py-1.5">
            <span className="text-sm text-ink-2">Theme</span>
            <div role="group" aria-label="Theme" className="flex rounded-md bg-paper-2 p-0.5">
              {THEMES.map(({ value, label }) => (
                <button
                  key={value}
                  type="button"
                  aria-pressed={theme === value}
                  onClick={() => setTheme(value)}
                  className={`rounded px-2 py-0.5 text-xs ${
                    theme === value ? "bg-canvas font-medium text-ink shadow-sm" : "text-ink-3 hover:text-ink"
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>
          <button
            type="button"
            onClick={logout}
            className="flex w-full items-center gap-2.5 rounded-md px-2 py-1.5 text-left text-sm text-ink-2 hover:bg-paper-2"
          >
            <LogoutIcon size={15} /> Log out
            <span className="ml-auto truncate text-xs text-ink-3">{user?.fullName}</span>
          </button>
        </div>
      </aside>

      <div className="min-w-0 flex-1">
        {/* Phones: the same sections, across the top. */}
        <div className="sticky top-0 z-20 border-b border-line bg-canvas/90 backdrop-blur lg:hidden">
          <div className="flex h-12 items-center justify-between px-4">
            <span className="flex items-center gap-2">
              <Logo href="/admin" />
              <span className="rounded border border-line px-1.5 py-0.5 text-[11px] font-medium text-ink-2">Admin</span>
            </span>
            <button type="button" onClick={logout} className="btn btn-ghost btn-sm" aria-label="Log out">
              <LogoutIcon size={15} />
            </button>
          </div>
          <nav className="flex gap-1 overflow-x-auto px-3 pb-2" aria-label="Admin">
            {links.map(({ section, label, current, count }) => (
              <Link
                key={section}
                href={`/admin?section=${section}`}
                aria-current={current ? "page" : undefined}
                className={`shrink-0 rounded-md px-2.5 py-1 text-sm ${current ? "bg-ink text-canvas" : "text-ink-2 hover:bg-paper-2"}`}
              >
                {label}
                {count > 0 && ` (${count})`}
              </Link>
            ))}
          </nav>
        </div>
        {children}
      </div>
    </div>
  );
}
