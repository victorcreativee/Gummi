import Link from "next/link";
import WorkspaceShell from "../../../../components/workspace/WorkspaceShell";
import { DetailCrumb, DetailMissing, DetailTitle, PersonLink, Property, SectionTitle } from "../../../../components/ui/Detail";
import { ArrowLeftIcon } from "../../../../components/ui/Icons";
import AskMentor from "../../../../components/mentoring/AskMentor";
import { getMentor } from "../../../../lib/api";
import { categoryLabel, formatDate, mentorTitle } from "../../../../lib/format";

export default async function MentorPage({ params }: { params: Promise<{ offerId: string }> }) {
  const { offerId } = await params;
  const view = await getMentor(offerId).catch(() => null);
  const crumb = <DetailCrumb href="/learn/mentors" section="Mentors" title={view?.card.offer.mentorName || undefined} />;

  if (!view) {
    return (
      <WorkspaceShell active="learn" title={crumb}>
        <DetailMissing thing="mentor" href="/learn/mentors" back="All mentors" />
      </WorkspaceShell>
    );
  }
  const { card, wentOnToProfessional, thanks } = view;
  const { offer, spotsLeft, mentored, helped } = card;

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <article className="page-detail">
        <Link href="/learn/mentors" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All mentors
        </Link>

        <div className="detail-grid mt-10">
          <DetailTitle eyebrow={`Mentor · ${categoryLabel(offer.career)}`}>{offer.mentorName || "Gummi mentor"}</DetailTitle>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <dl className="border-y border-line py-3">
                <Property label="Profile">
                  <PersonLink id={offer.mentorId} name={offer.mentorName || "Gummi mentor"} detail={mentorTitle(offer.mentorRole)} />
                </Property>
                <Property label="Field">{categoryLabel(offer.career)}</Property>
                <Property label="Room for">
                  {!offer.open ? "Not taking anyone new" : spotsLeft > 0 ? `${spotsLeft} of ${offer.spots}` : "Full right now"}
                </Property>
                <Property label="Mentoring since">{formatDate(offer.createdAt)}</Property>
              </dl>
            </div>
          </aside>

          <div className="min-w-0">
            <p className="mt-8 text-[17px] leading-8 whitespace-pre-line text-ink-2">{offer.about}</p>

            <section className="mt-12 border-t border-line pt-10">
              <SectionTitle>Their record</SectionTitle>
              {mentored === 0 ? (
                <p className="mt-4 text-sm text-ink-2">New to mentoring on Gummi. You could be the first person they help.</p>
              ) : (
                <>
                  <dl
                    className={`mt-4 grid gap-px overflow-hidden rounded-lg border border-line bg-line ${
                      wentOnToProfessional > 0 ? "grid-cols-3" : "grid-cols-2"
                    }`}
                  >
                    <Stat value={mentored} label={mentored === 1 ? "member mentored" : "members mentored"} />
                    <Stat value={helped} label="said it helped" />
                    {wentOnToProfessional > 0 && <Stat value={wentOnToProfessional} label="became Professionals" />}
                  </dl>
                  <p className="mt-3 text-xs text-ink-3">
                    Counted from mentorships on Gummi. Only the members themselves can say whether it helped.
                  </p>
                </>
              )}
            </section>

            {thanks.length > 0 && (
              <section className="mt-12 border-t border-line pt-10">
                <SectionTitle count={thanks.length}>What people said</SectionTitle>
                <ul className="mt-4 space-y-4">
                  {thanks.map((t, i) => (
                    <li key={i} className="border-l-2 border-clay/40 pl-4">
                      <p className="text-sm whitespace-pre-line text-ink-2">{t.thanks}</p>
                      <p className="mt-1 text-xs text-ink-3">
                        {t.menteeName} · {formatDate(t.endedAt)}
                      </p>
                    </li>
                  ))}
                </ul>
              </section>
            )}

            <div className="mt-12">
              <AskMentor offer={offer} spotsLeft={spotsLeft} />
            </div>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}

function Stat({ value, label }: { value: number; label: string }) {
  return (
    <div className="bg-canvas px-3 py-3">
      <dt className="sr-only">{label}</dt>
      <dd>
        <span className="block text-xl font-semibold tabular-nums">{value}</span>
        <span className="block text-xs text-ink-3">{label}</span>
      </dd>
    </div>
  );
}
