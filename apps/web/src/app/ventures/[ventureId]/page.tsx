import Link from "next/link";
import SaveButton from "../../../components/ui/SaveButton";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import {
  DetailCrumb,
  DetailMissing,
  DetailTitle,
  PersonLink,
  Property,
  SectionTitle,
} from "../../../components/ui/Detail";
import VenturePanel from "../../../components/venture/VenturePanel";
import WatchButton from "../../../components/scout/WatchButton";
import VentureUpdates from "../../../components/scout/VentureUpdates";
import Badge from "../../../components/ui/Badge";
import {
  ArrowLeftIcon,
  CheckIcon,
  ExternalIcon,
} from "../../../components/ui/Icons";
import { getVenture, scout, type VentureUpdate } from "../../../lib/api";
import {
  VENTURE_STAGES,
  categoryLabel,
  formatDate,
  formatPrice,
  splitList,
} from "../../../lib/format";

export default async function VenturePage({
  params,
}: {
  params: Promise<{ ventureId: string }>;
}) {
  const { ventureId } = await params;
  const [card, updates] = await Promise.all([
    getVenture(ventureId).catch(() => null),
    scout.updates(ventureId).catch((): VentureUpdate[] => []),
  ]);
  const crumb = (
    <DetailCrumb
      href="/ventures"
      section="Ventures"
      title={card?.venture.name}
    />
  );

  if (!card) {
    return (
      <WorkspaceShell active="opportunities" title={crumb}>
        <DetailMissing thing="venture" href="/ventures" back="All ventures" />
      </WorkspaceShell>
    );
  }
  const { venture, founders, signals } = card;
  const roles = splitList(venture.lookingFor);

  return (
    <WorkspaceShell active="opportunities" title={crumb}>
      <article className="page-detail">
        <div className="flex items-center justify-between gap-3">
          <Link href="/ventures" className="btn btn-ghost btn-sm -ml-2.5">
            <ArrowLeftIcon size={14} /> All ventures
          </Link>
          <SaveButton
            kind="VENTURE"
            targetId={venture.id}
            title={venture.name}
          />
        </div>

        <div className="detail-grid mt-10">
          <DetailTitle
            eyebrow={`Venture · ${VENTURE_STAGES.find((s) => s.value === venture.stage)?.label}`}
          >
            {venture.name}
          </DetailTitle>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <dl className="border-y border-line py-3">
                <Property label="Founded by">
                  <PersonLink
                    id={venture.founderId}
                    name={venture.founderName || "Gummi member"}
                  />
                </Property>
                {venture.careers.length > 0 && (
                  <Property label="Fields">
                    {venture.careers.map(categoryLabel).join(", ")}
                  </Property>
                )}
                <Property label="Grew from">
                  <Link
                    href={`/projects/${venture.projectId}`}
                    className="hover:underline"
                  >
                    {card.projectTitle || "A Gummi project"}
                  </Link>
                </Property>
                {venture.seekingFunding && (
                  <Property label="Raising">
                    {venture.fundingAmount ? (
                      formatPrice(
                        venture.fundingAmount,
                        venture.fundingCurrency || "USD",
                      )
                    ) : (
                      <Badge tone="brand">Yes</Badge>
                    )}
                  </Property>
                )}
                {venture.website && (
                  <Property label="Website">
                    <a
                      href={venture.website}
                      target="_blank"
                      rel="noopener noreferrer nofollow"
                      className="inline-flex items-center gap-1 hover:underline"
                    >
                      {venture.website
                        .replace(/^https?:\/\//, "")
                        .replace(/\/$/, "")}
                      <ExternalIcon size={12} />
                    </a>
                  </Property>
                )}
                <Property label="Launched">
                  {formatDate(venture.createdAt)}
                </Property>
              </dl>
              <WatchButton ventureId={venture.id} />
            </div>
          </aside>

          <div className="min-w-0">
            <p className="mt-8 text-xl leading-8 text-ink">{venture.tagline}</p>
            <p className="mt-4 text-[17px] leading-8 whitespace-pre-line text-ink-2">
              {venture.story}
            </p>

            <VentureUpdates
              ventureId={venture.id}
              founderId={venture.founderId}
              initial={updates}
            />

            <section className="mt-12 border-t border-line pt-10">
              <SectionTitle>Why this team</SectionTitle>
              <ul className="mt-4 space-y-2">
                {signals.map((signal) => (
                  <li
                    key={signal}
                    className="flex items-start gap-2 text-sm text-ink-2"
                  >
                    <CheckIcon size={14} className="mt-1 shrink-0 text-ok" />
                    {signal}
                  </li>
                ))}
              </ul>
              <p className="mt-3 text-xs text-ink-3">
                Taken from their work on Gummi: the project, and what teammates
                said about each other.
              </p>
            </section>

            <section className="mt-12 border-t border-line pt-10">
              <SectionTitle count={founders.length}>Founders</SectionTitle>
              <ul className="mt-4 divide-y divide-line rounded-lg border border-line">
                {founders.map((f) => (
                  <li key={f.id} className="px-4 py-3">
                    <PersonLink
                      id={f.userId}
                      name={f.name || "Gummi member"}
                      detail={f.role}
                    />
                  </li>
                ))}
              </ul>
            </section>

            {(roles.length > 0 || venture.fundingUse) && (
              <section className="mt-12 border-t border-line pt-10">
                <SectionTitle>What they need</SectionTitle>
                {roles.length > 0 && (
                  <div className="mt-4 flex flex-wrap items-center gap-1.5">
                    <span className="text-sm text-ink-3">People:</span>
                    {roles.map((role) => (
                      <span
                        key={role}
                        className="rounded-md bg-paper-2 px-1.5 py-0.5 text-xs text-ink-2"
                      >
                        {role}
                      </span>
                    ))}
                  </div>
                )}
                {venture.fundingUse && (
                  <p className="mt-3 text-sm text-ink-2">
                    <span className="text-ink-3">Funding for: </span>
                    {venture.fundingUse}
                  </p>
                )}
              </section>
            )}

            <div className="mt-12">
              <VenturePanel venture={venture} />
            </div>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}
