import Avatar from "../ui/Avatar";
import { ROLE_LABELS, normalizeRole } from "../../lib/roles";

type AccountChipProps = {
  fullName?: string;
  role?: string;
};

/** Who's signed in, shown in the top-right of workspace pages. */
export default function AccountChip({ fullName, role }: AccountChipProps) {
  return (
    <a
      href="/dashboard"
      className="ml-1 flex items-center gap-2.5 rounded-md py-1 pr-1 pl-2 hover:bg-paper-2"
    >
      <span className="hidden text-right leading-tight sm:block">
        <span className="block max-w-40 truncate text-sm font-medium text-ink">
          {fullName || "You"}
        </span>
        <span className="block text-xs text-ink-3">
          {ROLE_LABELS[normalizeRole(role)]}
        </span>
      </span>
      <Avatar name={fullName} size={28} />
    </a>
  );
}
