"use client";

import Link from "next/link";
import type { ReactNode } from "react";
import { useRouter } from "next/navigation";
import WorkspaceSidebar, { type WorkspaceSection } from "./WorkspaceSidebar";
import AccountMenu from "./AccountMenu";
import NotificationBell from "./NotificationBell";
import MessagesLink from "./MessagesLink";
import SearchBox from "./SearchBox";
import Logo from "../ui/Logo";
import { PlusIcon, SearchIcon } from "../ui/Icons";
import { canBuild, signOut, useStoredUser } from "../../lib/session";

type WorkspaceShellProps = {
  active: WorkspaceSection;
  /** Breadcrumb shown in the top bar. */
  title: ReactNode;
  /** Page-specific buttons, shown before the account menu. */
  actions?: ReactNode;
  /** Where "New proof" goes; by default the proof ledger on My Journey. */
  onNewProof?: () => void;
  children: ReactNode;
};

/** Sidebar + top bar around a workspace page. Readable signed out; actions need a login. */
export default function WorkspaceShell({ active, title, actions, onNewProof, children }: WorkspaceShellProps) {
  const router = useRouter();
  const user = useStoredUser();

  function handleLogout() {
    signOut();
    router.push("/login");
  }

  return (
    <div className="flex min-h-screen bg-canvas text-ink">
      <WorkspaceSidebar active={active} />

      <div className="min-w-0 flex-1">
        <div className="sticky top-0 z-20 grid h-12 grid-cols-[minmax(0,1fr)_auto] items-center gap-3 border-b border-line bg-canvas/85 px-4 backdrop-blur md:grid-cols-[minmax(0,1fr)_minmax(12rem,28rem)_auto] md:px-6 xl:grid-cols-[minmax(0,1fr)_28rem_minmax(0,1fr)]">
          <div className="flex min-w-0 items-center gap-3">
            <span className="lg:hidden">
              <Logo href="/home" />
            </span>
            <div className="hidden min-w-0 truncate text-sm text-ink lg:block">{title}</div>
          </div>

          <div className="hidden md:block">
            <SearchBox />
          </div>

          <div className="flex items-center justify-end gap-1">
            {/* Phones: Explore has the full search. */}
            <Link href="/explore" aria-label="Search" className="btn btn-ghost btn-sm md:hidden">
              <SearchIcon size={16} />
            </Link>
            {actions}
            {user?.admin && (
              <Link href="/admin" className="btn btn-secondary btn-sm mr-1">
                Back to admin
              </Link>
            )}
            {user && !user.admin && canBuild(user.role) && (
              <button
                type="button"
                onClick={onNewProof ?? (() => router.push("/dashboard?new=proof"))}
                aria-label="New proof"
                className="btn btn-primary btn-sm mr-1"
              >
                <PlusIcon size={14} />
                <span className="hidden sm:inline">New proof</span>
              </button>
            )}
            {user && !user.admin && <MessagesLink />}
            {user && <NotificationBell />}
            {user ? (
              <AccountMenu
                userId={user.id}
                fullName={user.fullName}
                role={user.role}
                active={active}
                isAdmin={user.admin}
                onLogout={handleLogout}
              />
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
