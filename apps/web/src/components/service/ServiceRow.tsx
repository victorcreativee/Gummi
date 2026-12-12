import Link from "next/link";
import type { Service } from "../../lib/api";
import { categoryLabel, formatDays, formatPrice } from "../../lib/format";

/** A service in a list: what it is, who does it, the price and how others found it. */
export default function ServiceRow({ service, hideOwner = false }: { service: Service; hideOwner?: boolean }) {
  return (
    <li>
      <Link href={`/services/${service.id}`} className="flex h-full flex-col px-4 py-4 hover:bg-paper">
        <div className="flex items-start justify-between gap-4">
          <div className="min-w-0">
            <p className="text-xs text-ink-3">
              {categoryLabel(service.career)}
              {!service.active && " · Paused"}
            </p>
            <p className="mt-1.5 font-medium">{service.title}</p>
            {!hideOwner && <p className="mt-0.5 text-sm text-ink-2">{service.ownerName}</p>}
          </div>
          <p className="shrink-0 text-right font-semibold tabular-nums">{formatPrice(service.price, service.currency)}</p>
        </div>
        <p className="mt-2 line-clamp-2 text-sm text-ink-2">{service.summary}</p>
        <div className="mt-auto flex flex-wrap justify-between gap-x-4 gap-y-1 pt-3 text-xs text-ink-3 tabular-nums">
          <span>Delivered in {formatDays(service.deliveryDays)}</span>
          <span>
            {service.rating != null
              ? `${service.rating.toFixed(1)} from ${service.ratingCount} ${service.ratingCount === 1 ? "review" : "reviews"}`
              : service.completedCount > 0
                ? `${service.completedCount} done`
                : "New"}
          </span>
        </div>
      </Link>
    </li>
  );
}
