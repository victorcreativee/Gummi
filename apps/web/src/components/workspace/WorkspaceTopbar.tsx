import Link from "next/link";
import Logo from "../ui/Logo";
import Avatar from "../ui/Avatar";
import { SearchIcon } from "../ui/Icons";

type WorkspaceTopbarProps = {
  fullName?: string;
};

export default function WorkspaceTopbar({ fullName }: WorkspaceTopbarProps) {
  return (
    <header className="sticky top-0 z-30 border-b border-line bg-canvas/85 backdrop-blur">
      <div className="mx-auto flex h-14 max-w-6xl items-center justify-between gap-4 px-4 md:px-6">
        <div className="flex items-center gap-8">
          <Logo href="/home" />
          <nav className="hidden items-center gap-1 text-sm lg:flex">
            <a href="/home" className="btn btn-ghost btn-sm">
              Home
            </a>
            <Link href="/explore" className="btn btn-ghost btn-sm">
              Explore
            </Link>
            <Link href="/learn" className="btn btn-ghost btn-sm">
              Learn
            </Link>
            <Link href="/challenges" className="btn btn-ghost btn-sm">
              Challenges
            </Link>
            <Link href="/projects" className="btn btn-ghost btn-sm">
              Projects
            </Link>
            <Link href="/opportunities" className="btn btn-ghost btn-sm">
              Opportunities
            </Link>
            <a href="/dashboard" className="btn btn-ghost btn-sm">
              My Journey
            </a>
          </nav>
        </div>

        <div className="flex items-center gap-3">
          <form action="/explore" className="relative hidden xl:block">
            <SearchIcon
              size={14}
              className="pointer-events-none absolute top-1/2 left-3 -translate-y-1/2 text-ink-3"
            />
            <input
              name="q"
              aria-label="Search people"
              placeholder="Search people and skills"
              className="input h-8 w-56 bg-paper pl-8"
            />
          </form>
          <a href="/dashboard" aria-label="Your workspace">
            <Avatar name={fullName} size={28} />
          </a>
        </div>
      </div>
    </header>
  );
}
