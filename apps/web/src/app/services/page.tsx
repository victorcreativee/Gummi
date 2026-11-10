import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import FilterChips from "../../components/ui/FilterChips";
import EmptyPanel from "../../components/ui/EmptyPanel";
import ServiceRow from "../../components/service/ServiceRow";
import OfferServiceButton from "../../components/service/OfferServiceButton";
import MyServiceRequests from "../../components/service/MyServiceRequests";
import { getServices, type Service } from "../../lib/api";
import { CAREER_CATEGORIES, categoryLabel } from "../../lib/format";

type ServicesPageProps = {
  searchParams: Promise<{ career?: string }>;
};

export default async function ServicesPage({ searchParams }: ServicesPageProps) {
  const { career } = await searchParams;
  const selected = CAREER_CATEGORIES.some((c) => c.value === career) ? career : undefined;
  const services = await getServices({ career: selected }).catch((): Service[] => []);
  const filters = [{ value: undefined, label: "All careers" }, ...CAREER_CATEGORIES];

  return (
    <WorkspaceShell active="services" title="Services">
      <main className="page">
        <PageIntro title="Hire people who've proved it." action={<OfferServiceButton />}>
          Every service here is offered by a Professional who passed Gummi&apos;s checks in that career. Ask for what
          you need and agree the details together.
        </PageIntro>

        <MyServiceRequests />

        <FilterChips
          label="Filter by career"
          items={filters.map(({ value, label }) => ({
            label,
            href: value ? `/services?career=${value}` : "/services",
            active: value === selected,
          }))}
        />

        {services.length > 0 ? (
          <ul className="card-list mt-6">
            {services.map((service) => (
              <ServiceRow key={service.id} service={service} />
            ))}
          </ul>
        ) : (
          <EmptyPanel title={`No services${selected ? ` in ${categoryLabel(selected)}` : ""} yet`}>
            Professionals offer their work here once they&apos;ve passed the checks in their career.
          </EmptyPanel>
        )}
      </main>
    </WorkspaceShell>
  );
}
