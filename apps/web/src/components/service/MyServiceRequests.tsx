"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Badge from "../ui/Badge";
import { getMyServiceRequests, type ServiceRequest } from "../../lib/api";
import { SERVICE_REQUEST_LABELS, serviceRequestTone } from "../../lib/format";
import { useStoredUser } from "../../lib/session";

function List({ title, requests, other }: { title: string; requests: ServiceRequest[]; other: (r: ServiceRequest) => string }) {
  if (requests.length === 0) return null;
  return (
    <section className="mt-8">
      <h2 className="text-sm font-semibold">{title}</h2>
      <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
        {requests.map((request) => (
          <li key={request.id}>
            <Link href={`/services/requests/${request.id}`} className="flex items-center gap-4 px-4 py-3 hover:bg-paper">
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium">{request.serviceTitle}</p>
                <p className="mt-0.5 text-xs text-ink-3">{other(request)}</p>
              </div>
              <Badge tone={serviceRequestTone(request.status)}>{SERVICE_REQUEST_LABELS[request.status]}</Badge>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}

/** Work in motion: requests someone made, and requests made of their services, until they settle. */
export default function MyServiceRequests() {
  const user = useStoredUser();
  const [mine, setMine] = useState<{ asked: ServiceRequest[]; received: ServiceRequest[] } | null>(null);

  useEffect(() => {
    if (!user?.id) return;
    getMyServiceRequests().then(setMine).catch(() => setMine(null));
  }, [user?.id]);

  if (!mine) return null;
  const live = (r: ServiceRequest) => ["REQUESTED", "ACCEPTED", "DELIVERED"].includes(r.status) || (r.status === "COMPLETED" && r.rating == null);
  return (
    <>
      <List title="Requests for your services" requests={mine.received.filter(live)} other={(r) => `From ${r.clientName}`} />
      <List title="Your requests" requests={mine.asked.filter(live)} other={(r) => `With ${r.ownerName}`} />
    </>
  );
}
