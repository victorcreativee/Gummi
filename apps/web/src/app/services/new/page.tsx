"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import ServiceForm from "../../../components/service/ServiceForm";
import ProfessionalGate from "../../../components/ui/ProfessionalGate";
import { DetailCrumb } from "../../../components/ui/Detail";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { createService } from "../../../lib/api";
import { useAccess } from "../../../lib/access";
import { CAREER_CATEGORIES } from "../../../lib/format";
import { useStoredUser } from "../../../lib/session";

export default function NewServicePage() {
  const router = useRouter();
  const user = useStoredUser();
  const { ready, member, careers } = useAccess();
  const crumb = <DetailCrumb href="/services" section="Services" title="New" />;
  const expert = user?.role === "EXPERT";
  const offerable = expert ? CAREER_CATEGORIES.map((c) => c.value) : careers;

  if (!user || (!expert && !member)) {
    return (
      <WorkspaceShell active="services" title={crumb}>
        <main className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">Services are offered by Professionals and Experts</h1>
          <p className="mt-2 text-sm text-ink-2">{user ? "You can ask for any service you need." : "Log in to offer one."}</p>
          <Link href={user ? "/services" : "/login"} className="btn btn-primary mt-6">
            {user ? "Browse services" : "Log in"}
          </Link>
        </main>
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="services" title={crumb}>
      <main className="page-form">
        <Link href="/services" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All services
        </Link>
        <h1 className="mt-6 font-serif text-4xl tracking-tight">Offer a service</h1>
        <p className="mt-2 text-ink-2">Say what you&apos;ll do, for what price, and how long it takes.</p>
        {ready && offerable.length === 0 ? (
          <div className="mt-8">
            <ProfessionalGate unlocks="offer your work as a service" />
          </div>
        ) : ready ? (
          <ServiceForm
            careers={offerable}
            submitLabel="Offer this service"
            cancelHref="/services"
            onSubmit={async (values) => {
              const service = await createService(values);
              router.push(`/services/${service.id}`);
            }}
          />
        ) : null}
      </main>
    </WorkspaceShell>
  );
}
