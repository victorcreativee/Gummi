import LocalTime from "../ui/LocalTime";

/** A tear-off calendar page: the date is what people choose a session by. */
export default function DateStub({ iso, muted = false }: { iso: string; muted?: boolean }) {
  return (
    <div className="flex w-16 shrink-0 flex-col items-center justify-center border-r border-line bg-paper px-1 py-4 text-center">
      <span className={`text-xs font-medium tracking-wide uppercase ${muted ? "text-ink-3" : "text-clay"}`}>
        <LocalTime iso={iso} options={{ month: "short" }} />
      </span>
      <span className={`mt-1 text-2xl leading-none font-semibold tabular-nums ${muted ? "text-ink-3" : ""}`}>
        <LocalTime iso={iso} options={{ day: "numeric" }} />
      </span>
      <span className="mt-1 text-xs text-ink-3">
        <LocalTime iso={iso} options={{ weekday: "short" }} />
      </span>
    </div>
  );
}
