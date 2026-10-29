type LogoProps = {
  href?: string;
  className?: string;
};

/** Wordmark inspired by the official logo: ink letters, a blue check in the "M". */
export default function Logo({ href = "/", className = "" }: LogoProps) {
  return (
    <a
      href={href}
      aria-label="GUMMI home"
      className={`inline-flex items-center gap-2 text-ink ${className}`}
    >
      <span className="grid h-6 w-6 place-items-center rounded-md bg-ink">
        <svg viewBox="0 0 16 16" className="h-3.5 w-3.5" aria-hidden>
          <path
            d="M3.5 8.5l3 3 6-7"
            fill="none"
            stroke="var(--brand)"
            strokeWidth="2.2"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
      </span>
      <span className="text-[15px] font-semibold tracking-[0.12em]">GUMMI</span>
    </a>
  );
}
