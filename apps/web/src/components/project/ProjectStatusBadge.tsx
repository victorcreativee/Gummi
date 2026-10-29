import Badge from "../ui/Badge";
import { PROJECT_STATUS_LABELS } from "../../lib/format";

const TONES = {
  LOOKING_FOR_MEMBERS: "brand",
  IN_PROGRESS: "warn",
  COMPLETED: "ok",
} as const;

export default function ProjectStatusBadge({ status }: { status: keyof typeof TONES }) {
  return (
    <Badge tone={TONES[status] || "neutral"} dot>
      {PROJECT_STATUS_LABELS[status] || status}
    </Badge>
  );
}
