import { UserIcon } from "./Icons";

const PALETTE = [
  { bg: "#FDECC8", fg: "#7A4F00" },
  { bg: "#DBEDDB", fg: "#2B593F" },
  { bg: "#D3E5EF", fg: "#1F4E6B" },
  { bg: "#E8DEEE", fg: "#5A3E73" },
  { bg: "#FADEC9", fg: "#7A3E12" },
  { bg: "#FFE2DD", fg: "#8A2E21" },
];

function pick(seed: string) {
  let hash = 0;
  for (let i = 0; i < seed.length; i++) {
    hash = (hash * 31 + seed.charCodeAt(i)) | 0;
  }
  return PALETTE[Math.abs(hash) % PALETTE.length];
}

function initials(name: string) {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "G";
  if (parts.length === 1) return parts[0][0].toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

type AvatarProps = {
  name?: string | null;
  size?: number;
  className?: string;
};

/** Soft, warm initials avatar — the colour is stable per person. */
export default function Avatar({ name, size = 32, className = "" }: AvatarProps) {
  const label = name?.trim() || "";
  const color = pick(label || "GUMMI");

  return (
    <span
      aria-hidden
      className={`inline-grid shrink-0 place-items-center rounded-full font-semibold select-none ${className}`}
      style={{
        width: size,
        height: size,
        fontSize: Math.max(11, Math.round(size * 0.38)),
        backgroundColor: color.bg,
        color: color.fg,
      }}
    >
      {label ? (
        initials(label)
      ) : (
        <UserIcon size={Math.round(size * 0.5)} />
      )}
    </span>
  );
}
