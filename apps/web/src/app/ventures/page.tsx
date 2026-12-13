import Link from "next/link";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import FilterChips from "../../components/ui/FilterChips";
import EmptyPanel from "../../components/ui/EmptyPanel";
import LaunchVentureButton from "../../components/venture/LaunchVentureButton";
import { getVentures, type VentureCard } from "../../lib/api";
import {
  CAREER_CATEGORIES,
  VENTURE_STAGES,
  categoryLabel,
  formatPrice,
} from "../../lib/format";

type Search = { career?: string; funding?: string; sort?: string };

export default async function VenturesPage({
  searchParams,
}: {
  searchParams: Promise<Search>;
}) {
  const { career, funding, sort } = await searchParams;
  const selected = CAREER_CATEGORIES.some((c) => c.value === career)
    ? career
    : undefined;
  const raising = funding === "true";
  const newest = sort === "new";
  const found = await getVentures({
    career: selected,
    funding: raising,
    sort: newest ? "new" : undefined,
  }).catch((): VentureCard[] => []);

  const link = (next: Partial<Search>) => {
    const q = new URLSearchParams();
    const merged = {
      career: selected,
      funding: raising ? "true" : undefined,
      sort: newest ? "new" : undefined,
      ...next,
    };
    Object.entries(merged).forEach(([k, v]) => v && q.set(k, v));
    const text = q.toString();
    return `/ventures${text ? `?${text}` : ""}`;
  };

  return (
    <WorkspaceShell active="opportunities" title="Ventures">
      <main className="page">
        <PageIntro
          title="Teams that delivered, now building something."
          action={<LaunchVentureButton />}
        >
          Every venture here grew from a project its team finished on Gummi.
          They&apos;re ranked by that record (what they delivered and what
          teammates said about each other), not by who they know. Partners and
          Experts can{" "}
          <Link href="/ventures/watching" className="link">
            watch ventures
          </Link>{" "}
          to follow their progress.
        </PageIntro>

        <FilterChips
          label="Show"
          items={[
            {
              label: "Most proven",
              href: link({ sort: undefined }),
              active: !newest,
            },
            { label: "Newest", href: link({ sort: "new" }), active: newest },
            {
              label: "Raising funding",
              href: link({ funding: raising ? undefined : "true" }),
              active: raising,
            },
          ]}
        />
        <div className="mt-2">
          <FilterChips
            label="Filter by field"
            items={[
              { value: undefined, label: "All fields" },
              ...CAREER_CATEGORIES,
            ].map(({ value, label }) => ({
              label,
              href: link({ career: value }),
              active: value === selected,
            }))}
          />
        </div>

        {found.length > 0 ? (
          <ul className="card-list mt-6">
            {found.map(({ venture, founders, signals }) => (
              <li key={venture.id}>
                <Link
                  href={`/ventures/${venture.id}`}
                  className="flex h-full flex-col px-4 py-4 hover:bg-paper"
                >
                  <p className="text-xs text-ink-3">
                    {
                      VENTURE_STAGES.find((s) => s.value === venture.stage)
                        ?.label
                    }
                    {venture.careers.length > 0 &&
                      ` · ${venture.careers.map(categoryLabel).join(", ")}`}
                  </p>
                  <p className="mt-1 font-medium">{venture.name}</p>
                  <p className="mt-1 line-clamp-2 text-sm text-ink-2">
                    {venture.tagline}
                  </p>
                  <ul className="mt-3 space-y-0.5 text-xs text-ink-3">
                    {signals.slice(1).map((s) => (
                      <li key={s}>{s}</li>
                    ))}
                  </ul>
                  <div className="mt-auto flex flex-wrap justify-between gap-x-4 gap-y-1 pt-3 text-xs text-ink-3">
                    <span>
                      {founders
                        .map((f) => f.name)
                        .filter(Boolean)
                        .join(", ")}
                    </span>
                    {venture.seekingFunding && (
                      <span className="text-ink-2">
                        Raising
                        {venture.fundingAmount
                          ? ` ${formatPrice(venture.fundingAmount, venture.fundingCurrency || "USD")}`
                          : ""}
                      </span>
                    )}
                  </div>
                </Link>
              </li>
            ))}
          </ul>
        ) : (
          <EmptyPanel title="No ventures here yet">
            Ventures grow from completed projects. Finish one with your team,
            and you can launch from it.
          </EmptyPanel>
        )}
      </main>
    </WorkspaceShell>
  );
}
