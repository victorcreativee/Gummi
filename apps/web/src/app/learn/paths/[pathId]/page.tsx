import Link from "next/link";
import WorkspaceShell from "../../../../components/workspace/WorkspaceShell";
import { DetailCrumb, DetailMissing, DetailTitle, PersonLink, Property, SectionTitle } from "../../../../components/ui/Detail";
import PathSteps from "../../../../components/learn/PathSteps";
import Badge from "../../../../components/ui/Badge";
import { ArrowLeftIcon } from "../../../../components/ui/Icons";
import { getPath } from "../../../../lib/api";
import { categoryLabel, formatDate } from "../../../../lib/format";

export default async function PathPage({ params }: { params: Promise<{ pathId: string }> }) {
  const { pathId } = await params;
  const view = await getPath(pathId).catch(() => null);
  const crumb = <DetailCrumb href="/learn/paths" section="Paths" title={view?.path.title} />;

  if (!view) {
    return (
      <WorkspaceShell active="learn" title={crumb}>
        <DetailMissing thing="path" href="/learn/paths" back="All paths" />
      </WorkspaceShell>
    );
  }
  const { path, steps } = view;

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <article className="page-detail">
        <Link href="/learn/paths" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All paths
        </Link>

        <div className="detail-grid mt-10">
          <DetailTitle eyebrow={`Learning path · ${categoryLabel(path.career)}`}>{path.title}</DetailTitle>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <dl className="border-y border-line py-3">
                {!path.published && (
                  <Property label="Status">
                    <Badge tone="neutral">Draft</Badge>
                  </Property>
                )}
                <Property label="Made by">
                  <PersonLink id={path.creatorId} name={path.creatorName || "Gummi Expert"} detail="Expert" />
                </Property>
                <Property label="Field">{categoryLabel(path.career)}</Property>
                <Property label="Steps">{steps.length}</Property>
                {path.published && (
                  <Property label="Following">
                    {path.followerCount === 1 ? "1 person" : `${path.followerCount} people`}
                  </Property>
                )}
                {path.updatedAt && <Property label="Updated">{formatDate(path.updatedAt)}</Property>}
              </dl>
            </div>
          </aside>

          <div className="min-w-0">
            <p className="mt-8 text-[17px] leading-8 whitespace-pre-line text-ink">{path.summary}</p>
            <section className="mt-12 border-t border-line pt-10">
              <SectionTitle count={steps.length}>Steps</SectionTitle>
              <div className="mt-4">
                <PathSteps path={path} steps={steps} />
              </div>
            </section>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}
