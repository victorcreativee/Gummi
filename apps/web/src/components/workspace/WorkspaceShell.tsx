"use client";

import Link from "next/link";
import type { ReactNode } from "react";
import { useRouter } from "next/navigation";
import WorkspaceSidebar, { type WorkspaceSection } from "./WorkspaceSidebar";
import AccountChip from "./AccountChip";
import Logo from "../ui/Logo";
import { LogoutIcon, TargetIcon } from "../ui/Icons";
import { canBuild, signOut, useStoredUser } from "../../lib/session";

type WorkspaceShellProps = {
  active: WorkspaceSection;
  /** Breadcrumb shown in the top bar. */
  title: ReactNode;
  children: ReactNode;
};

/** Sidebar + top bar around a workspace page. Readable signed out; actions need a login. */
export default function WorkspaceShell({ active, title, children }: WorkspaceShellProps) {
  const router = useRouter();
  const user = useStoredUser();

  function handleLogout() {
    signOut();
    router.push("/login");
  }

  return (
    <div className="flex min-h-screen bg-canvas text-ink">
      <WorkspaceSidebar
        active={active}
        onNewProof={user && canBuild(user.role) ? () => router.push("/dashboard#ledger") : undefined}
        onLogout={handleLogout}
      />

      <div className="min-w-0 flex-1">
        <div className="sticky top-0 z-20 flex h-12 items-center justify-between gap-3 border-b border-line bg-canvas/85 px-4 backdrop-blur md:px-6">
          <div className="flex min-w-0 items-center gap-3">
            <span className="lg:hidden">
              <Logo href="/home" />
            </span>
            <div className="hidden min-w-0 truncate text-sm text-ink lg:block">{title}</div>
          </div>
          <div className="flex items-center gap-1">
            <Link href="/challenges" className="btn btn-ghost btn-sm lg:hidden">
              <TargetIcon size={14} />
              Challenges
            </Link>
            {user ? (
              <>
                <button
                  onClick={handleLogout}
                  aria-label="Log out"
                  className="btn btn-ghost btn-sm lg:hidden"
                >
                  <LogoutIcon size={14} />
                </button>
                <AccountChip fullName={user.fullName} role={user.role} />
              </>
            ) : (
              <a href="/login" className="btn btn-secondary btn-sm">
                Log in
              </a>
            )}
          </div>
        </div>

        {children}
      </div>
    </div>
  );
}
