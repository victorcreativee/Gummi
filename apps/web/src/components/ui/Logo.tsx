/* eslint-disable @next/next/no-img-element -- the light and dark logos are swapped by the theme */
type LogoProps = {
  href?: string;
  className?: string;
};

/** The official GUMMI mark and wordmark, with light-on-dark versions for dark mode. */
export default function Logo({ href = "/", className = "" }: LogoProps) {
  return (
    <a href={href} aria-label="Gummi home" className={`inline-flex items-center gap-2 ${className}`}>
      <img src="/brand/gummi-mark.png" alt="" width={24} height={24} className="only-light h-6 w-6 shrink-0" />
      <img src="/brand/gummi-mark-dark.png" alt="" width={24} height={24} className="only-dark h-6 w-6 shrink-0" />
      <img src="/brand/gummi-wordmark.png" alt="GUMMI" height={14} className="only-light h-3.5 w-auto" />
      <img src="/brand/gummi-wordmark-dark.png" alt="GUMMI" height={14} className="only-dark h-3.5 w-auto" />
    </a>
  );
}
