type LogoProps = {
  href?: string;
  className?: string;
};

/** The official GUMMI mark and wordmark, with light-on-dark versions for dark mode. */
export default function Logo({ href = "/", className = "" }: LogoProps) {
  return (
    <a href={href} aria-label="GUMMI home" className={`inline-flex items-center gap-2 ${className}`}>
      <picture className="flex shrink-0">
        <source srcSet="/brand/gummi-mark-dark.png" media="(prefers-color-scheme: dark)" />
        <img src="/brand/gummi-mark.png" alt="" width={24} height={24} className="h-6 w-6" />
      </picture>
      <picture className="flex">
        <source srcSet="/brand/gummi-wordmark-dark.png" media="(prefers-color-scheme: dark)" />
        <img src="/brand/gummi-wordmark.png" alt="GUMMI" height={14} className="h-3.5 w-auto" />
      </picture>
    </a>
  );
}
