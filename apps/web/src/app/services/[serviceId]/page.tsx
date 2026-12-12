import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import ServicePanel from "../../../components/service/ServicePanel";
import ReportButton from "../../../components/ui/ReportButton";
import { DetailCrumb, DetailMissing, DetailTitle, PersonLink, Property, SectionTitle } from "../../../components/ui/Detail";
import Link from "next/link";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import { getPerson, getProfessionalCareers, getService, getServiceReviews, type ServiceReview } from "../../../lib/api";
import { categoryLabel, formatDate, formatDays, formatPrice } from "../../../lib/format";

type ServicePageProps = {
  params: Promise<{ serviceId: string }>;
};

export default async function ServicePage({ params }: ServicePageProps) {
  const { serviceId } = await params;
  const [service, reviews] = await Promise.all([
    getService(serviceId).catch(() => null),
    getServiceReviews(serviceId).catch((): ServiceReview[] => []),
  ]);
  const crumb = <DetailCrumb href="/services" section="Services" title={service?.title} />;

  if (!service) {
    return (
      <WorkspaceShell active="services" title={crumb}>
        <DetailMissing thing="service" href="/services" back="All services" />
      </WorkspaceShell>
    );
  }

  const [careers, owner] = await Promise.all([
    getProfessionalCareers(service.ownerId).catch((): string[] => []),
    getPerson(service.ownerId).catch(() => null),
  ]);
  const standing =
    owner?.role === "EXPERT" ? "Expert" : careers.includes(service.career) ? `Professional in ${categoryLabel(service.career)}` : undefined;
  const includes = service.includes.split("\n").map((line) => line.replace(/^[-•*]\s*/, "").trim()).filter(Boolean);

  return (
    <WorkspaceShell active="services" title={crumb}>
      <article className="page-detail">
        <Link href="/services" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All services
        </Link>

        <div className="detail-grid mt-10">
          <DetailTitle eyebrow={categoryLabel(service.career)}>{service.title}</DetailTitle>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <div className="flex items-baseline justify-between gap-3 rounded-lg border border-line px-4 py-3">
                <p className="text-2xl font-semibold tabular-nums">{formatPrice(service.price, service.currency)}</p>
                <p className="text-sm text-ink-2">Delivered in {formatDays(service.deliveryDays)}</p>
              </div>
              <div className="mt-3">
                <ServicePanel service={service} />
              </div>
              <dl className="mt-4 border-y border-line py-3">
                <Property label="By">
                  <PersonLink
                    id={service.ownerId}
                    name={service.ownerName}
                    detail={standing}
                  />
                </Property>
                <Property label="Reviews">
                  <span className="tabular-nums">
                    {service.rating != null ? `${service.rating.toFixed(1)} from ${service.ratingCount}` : "None yet"}
                  </span>
                </Property>
                <Property label="Done">
                  <span className="tabular-nums">
                    {service.completedCount} {service.completedCount === 1 ? "time" : "times"}
                  </span>
                </Property>
                <Property label="Offered">{formatDate(service.createdAt)}</Property>
              </dl>
              <div className="mt-3">
                <ReportButton targetType="SERVICE" targetId={service.id} targetOwnerId={service.ownerId} targetTitle={service.title} />
              </div>
            </div>
          </aside>

          <div className="min-w-0">
            <p className="mt-8 text-[17px] leading-8 whitespace-pre-line text-ink">{service.summary}</p>

            <section className="mt-10">
              <SectionTitle>What&apos;s included</SectionTitle>
              <ul className="mt-3 space-y-2">
                {includes.map((item) => (
                  <li key={item} className="flex gap-3 text-[17px] leading-7">
                    <svg width="10" height="10" viewBox="0 0 10 10" aria-hidden="true" className="mt-2.5 shrink-0">
                      <path d="M5 1 L9 5 L5 9 L1 5 Z" fill="var(--clay)" />
                    </svg>
                    {item}
                  </li>
                ))}
              </ul>
            </section>

            <section className="mt-16 border-t border-line pt-10">
              <SectionTitle count={reviews.length}>Reviews</SectionTitle>
              {reviews.length > 0 ? (
                <ul className="mt-4 space-y-5">
                  {reviews.map((review, index) => (
                    <li key={index}>
                      <p className="text-sm font-medium">
                        {review.clientName} <span className="font-normal text-ink-3 tabular-nums">· {review.rating} of 5</span>
                      </p>
                      {review.review && <p className="mt-1 text-sm text-ink-2">{review.review}</p>}
                      <p className="mt-0.5 text-xs text-ink-3">{formatDate(review.at)}</p>
                    </li>
                  ))}
                </ul>
              ) : (
                <p className="mt-3 text-sm text-ink-3">Reviews come only from finished work.</p>
              )}
            </section>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}
