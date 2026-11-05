import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import { PinIcon } from "../ui/Icons";

type ProfilePreviewProps = {
  name: string;
  roleLabel: string;
  headline: string;
  location: string;
  availability: string;
  skills: string[];
  builder: boolean;
};

/** The real profile, filling in as they answer, so every question visibly earns its place. */
export default function ProfilePreview({
  name,
  roleLabel,
  headline,
  location,
  availability,
  skills,
  builder,
}: ProfilePreviewProps) {
  return (
    <div className="w-full max-w-sm">
      <p className="font-serif text-lg text-ink-2 italic">Your profile, so far</p>
      <div className="mt-3 rounded-xl border border-line bg-canvas p-5 shadow-[0_24px_50px_-30px_rgba(40,30,15,0.35)]">
        <div className="flex items-center gap-3">
          <Avatar name={name} size={44} />
          <div className="min-w-0">
            <p className="truncate font-semibold">{name}</p>
            <p className="text-xs text-ink-3">{roleLabel}</p>
          </div>
        </div>

        <p className={`mt-4 text-sm leading-6 ${headline ? "text-ink" : "text-ink-3"}`}>
          {headline || "Your headline will go here"}
        </p>

        {(location || availability) && (
          <p className="mt-2 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-ink-2">
            {location && (
              <span className="inline-flex items-center gap-1">
                <PinIcon size={12} /> {location}
              </span>
            )}
            {availability && <span>{availability}</span>}
          </p>
        )}

        {builder && (
          <>
            <div className="mt-4 border-t border-line pt-4">
              <p className="eyebrow">Skills</p>
              {skills.length === 0 ? (
                <p className="mt-2 text-sm text-ink-3">None yet</p>
              ) : (
                <ul className="mt-2 space-y-1.5">
                  {skills.slice(0, 5).map((skill) => (
                    <li key={skill} className="flex items-center justify-between gap-2 text-[13px]">
                      <span className="min-w-0 truncate">{skill}</span>
                      <Badge>Claimed</Badge>
                    </li>
                  ))}
                  {skills.length > 5 && <li className="text-xs text-ink-3">and {skills.length - 5} more</li>}
                </ul>
              )}
            </div>
            <div className="mt-4 rounded-md border border-dashed border-line-2 px-3 py-3 text-center text-xs text-ink-3">
              Your first proof goes here. That&apos;s what turns “Claimed” into something people trust.
            </div>
          </>
        )}
      </div>
    </div>
  );
}
