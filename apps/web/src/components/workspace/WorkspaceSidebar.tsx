import Link from "next/link";
import Logo from "../ui/Logo";
import {
  BookIcon,
  BriefcaseIcon,
  CompassIcon,
  FolderIcon,
  HomeIcon,
  RouteIcon,
  TargetIcon,
  ToolIcon,
  UserIcon,
} from "../ui/Icons";

export type WorkspaceSection =
  | "home"
  | "explore"
  | "learn"
  | "challenges"
  | "projects"
  | "opportunities"
  | "services"
  | "communities"
  | "journey";

type WorkspaceSidebarProps = {
  active: WorkspaceSection;
};

// The blueprint's navigation, in its order: the Member's journey, not the services behind it.
export const NAV = [
  { section: "home", label: "Home", icon: HomeIcon, href: "/home" },
  { section: "explore", label: "Explore", icon: CompassIcon, href: "/explore" },
  { section: "learn", label: "Learn", icon: BookIcon, href: "/learn" },
  { section: "challenges", label: "Challenges", icon: TargetIcon, href: "/challenges" },
  { section: "projects", label: "Projects", icon: FolderIcon, href: "/projects" },
  { section: "opportunities", label: "Opportunities", icon: BriefcaseIcon, href: "/opportunities" },
  { section: "services", label: "Services", icon: ToolIcon, href: "/services" },
  { section: "communities", label: "Communities", icon: UserIcon, href: "/communities" },
  { section: "journey", label: "My Journey", icon: RouteIcon, href: "/dashboard" },
] as const;

/** Notion-style workspace sidebar. */
export default function WorkspaceSidebar({ active }: WorkspaceSidebarProps) {
  return (
    <aside className="sticky top-0 hidden h-screen w-60 shrink-0 flex-col border-r border-line bg-paper lg:flex">
      <div className="flex h-14 items-center px-4">
        <Logo href="/home" />
      </div>

      <nav className="mt-3 px-2">
        <p className="px-2 pb-1 text-xs font-medium text-ink-3">Workspace</p>
        {NAV.map(({ section, label, icon: Icon, href }) => (
          <Link
            key={label}
            href={href}
            aria-current={active === section ? "page" : undefined}
            className={`flex items-center gap-2.5 rounded-md px-2 py-1.5 text-sm ${
              active === section
                ? "bg-paper-2 font-medium text-ink"
                : "text-ink-2 hover:bg-paper-2"
            }`}
          >
            <Icon size={15} />
            {label}
          </Link>
        ))}
      </nav>
    </aside>
  );
}
