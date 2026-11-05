const SEAT = 12;
/** Past this a row of seats says less than the number does. */
const MOST_SEATS = 12;

/** A team as a row of Imigongo diamonds: filled seats are taken, open ones are outlined. */
export default function TeamSeats({ taken, size }: { taken: number; size: number }) {
  if (size < 1 || size > MOST_SEATS) return null;
  return (
    <svg width={size * SEAT} height={SEAT} viewBox={`0 0 ${size * SEAT} ${SEAT}`} aria-hidden="true" className="shrink-0">
      {Array.from({ length: size }, (_, seat) => {
        const x = seat * SEAT + SEAT / 2;
        return (
          <path
            key={seat}
            d={`M${x} 1.5 L${x + 4.5} 6 L${x} 10.5 L${x - 4.5} 6 Z`}
            fill={seat < taken ? "var(--clay)" : "none"}
            stroke={seat < taken ? "var(--clay)" : "var(--line-2)"}
            strokeWidth="1.2"
          />
        );
      })}
    </svg>
  );
}
