"use client";

import Link from "next/link";
import { use, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../../components/workspace/WorkspaceShell";
import ServiceForm from "../../../../components/service/ServiceForm";
import { DetailCrumb } from "../../../../components/ui/Detail";
import { getService, updateService, type Service } from "../../../../lib/api";
import { useAccess } from "../../../../lib/access";
import { CAREER_CATEGORIES } from "../../../../lib/format";
import { useStoredUser } from "../../../../lib/session";

export default function EditServicePage({ params }: { params: Promise<{ serviceId: string }> }) {
  const { serviceId } = use(params);
  const router = useRouter();
  const user = useStoredUser();
  const { careers } = useAccess();
  const [service, setService] = useState<Service | null>(null);

  useEffect(() => {
    getService(serviceId).then(setService).catch(() => setService(null));
  }, [serviceId]);

  const crumb = <DetailCrumb href="/services" section="Services" title={service?.title} />;
  const offerable = user?.role === "EXPERT" ? CAREER_CATEGORIES.map((c) => c.value) : careers;

  return (
    <WorkspaceShell active="services" title={crumb}>
      <main className="page-form">
        {service && user?.id === service.ownerId ? (
          <>
            <h1 className="font-serif text-4xl tracking-tight">Edit your service</h1>
            <ServiceForm
              careers={offerable}
              initial={{
                career: service.career,
                title: service.title,
                summary: service.summary,
                includes: service.includes,
                price: service.price,
                currency: service.currency,
                deliveryDays: service.deliveryDays,
              }}
              submitLabel="Save changes"
              cancelHref={`/services/${service.id}`}
              onSubmit={async (values) => {
                await updateService(service.id, values);
                router.push(`/services/${service.id}`);
              }}
            />
          </>
        ) : service ? (
          <p className="text-sm text-ink-2">
            Only its owner can edit this service.{" "}
            <Link href={`/services/${service.id}`} className="link">
              Back to the service
            </Link>
          </p>
        ) : null}
      </main>
    </WorkspaceShell>
  );
}
