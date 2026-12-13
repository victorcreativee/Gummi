"use client";

import Link from "next/link";
import { FormEvent, use, useCallback, useEffect, useState } from "react";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import Avatar from "../../../components/ui/Avatar";
import ReportButton from "../../../components/ui/ReportButton";
import ManagePanel from "../../../components/community/ManagePanel";
import MuteButton from "../../../components/community/MuteButton";
import { DetailCrumb } from "../../../components/ui/Detail";
import { ArrowLeftIcon, ExternalIcon } from "../../../components/ui/Icons";
import {
  communities,
  type CommunityPost,
  type CommunityView,
} from "../../../lib/api";
import { categoryLabel, timeAgo } from "../../../lib/format";
import { useStoredUser } from "../../../lib/session";

function Composer({
  placeholder,
  onSend,
  small = false,
}: {
  placeholder: string;
  onSend: (body: string, link?: string) => Promise<boolean>;
  small?: boolean;
}) {
  const [body, setBody] = useState("");
  const [link, setLink] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    if (await onSend(body, link || undefined)) {
      setBody("");
      setLink("");
    }
    setBusy(false);
  }

  return (
    <form
      onSubmit={submit}
      className={small ? "mt-2" : "rounded-lg border border-line p-4"}
    >
      <textarea
        value={body}
        onChange={(e) => setBody(e.target.value)}
        maxLength={2000}
        rows={small ? 2 : 3}
        placeholder={placeholder}
        aria-label={placeholder}
        className="textarea"
      />
      <div className="mt-2 flex flex-wrap items-center gap-2">
        {!small && (
          <input
            type="url"
            value={link}
            onChange={(e) => setLink(e.target.value)}
            placeholder="Link (optional)"
            aria-label="Link (optional)"
            className="input min-w-0 flex-1"
          />
        )}
        <button
          disabled={busy || !body.trim()}
          className="btn btn-primary btn-sm ml-auto"
        >
          {small ? "Reply" : "Post"}
        </button>
      </div>
    </form>
  );
}

function Post({
  post,
  communityId,
  communityName,
  canReply,
  act,
  isReply = false,
}: {
  post: CommunityPost;
  communityId: string;
  communityName: string;
  canReply: boolean;
  act: (action: () => Promise<CommunityView>) => Promise<boolean>;
  isReply?: boolean;
}) {
  const [replying, setReplying] = useState(false);
  return (
    <li
      className={
        isReply
          ? "mt-4"
          : "border-t border-line py-5 first:border-t-0 first:pt-0"
      }
    >
      <div className="flex gap-3">
        <Avatar name={post.authorName} size={isReply ? 24 : 32} />
        <div className="min-w-0 flex-1">
          <p className="text-sm">
            <Link
              href={`/profile/${post.authorId}`}
              className="font-medium hover:underline"
            >
              {post.authorName}
            </Link>{" "}
            <span className="text-xs text-ink-3">{timeAgo(post.at)}</span>
            {post.pinned && (
              <span className="ml-2 text-xs font-medium text-ink-2">
                Pinned
              </span>
            )}
          </p>
          <p className="mt-1 text-sm whitespace-pre-line text-ink">
            {post.body}
          </p>
          {post.link && (
            <a
              href={post.link}
              target="_blank"
              rel="noreferrer noopener"
              className="link mt-1 inline-flex items-center gap-1 text-sm break-all"
            >
              {post.link.replace(/^https?:\/\//, "").slice(0, 60)}{" "}
              <ExternalIcon size={12} />
            </a>
          )}
          <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-ink-3">
            {canReply && !isReply && (
              <button
                type="button"
                onClick={() => setReplying((v) => !v)}
                className="hover:text-ink hover:underline"
              >
                Reply
              </button>
            )}
            {post.canPin && (
              <button
                type="button"
                onClick={() =>
                  act(() => communities.pin(communityId, post.id, !post.pinned))
                }
                className="hover:text-ink hover:underline"
              >
                {post.pinned ? "Unpin" : "Pin"}
              </button>
            )}
            {post.canRemove && (
              <button
                type="button"
                onClick={() =>
                  window.confirm("Remove this post?") &&
                  act(() => communities.removePost(communityId, post.id))
                }
                className="hover:text-ink hover:underline"
              >
                Remove
              </button>
            )}
            {!post.mine && (
              <ReportButton
                targetType="COMMUNITY_POST"
                targetId={post.id}
                targetOwnerId={post.authorId}
                targetTitle={`${communityName}: ${post.body.slice(0, 80)}`}
                targetLink={`/communities/${communityId}`}
              />
            )}
          </div>
          {replying && (
            <Composer
              small
              placeholder={`Reply to ${post.authorName}`}
              onSend={async (body) => {
                const ok = await act(() =>
                  communities.post(communityId, body, undefined, post.id),
                );
                if (ok) setReplying(false);
                return ok;
              }}
            />
          )}
          {post.replies.length > 0 && (
            <ul className="border-l border-line pl-4">
              {post.replies.map((reply) => (
                <Post
                  key={reply.id}
                  post={reply}
                  communityId={communityId}
                  communityName={communityName}
                  canReply={false}
                  act={act}
                  isReply
                />
              ))}
            </ul>
          )}
        </div>
      </div>
    </li>
  );
}

export default function CommunityPage({
  params,
}: {
  params: Promise<{ communityId: string }>;
}) {
  const { communityId } = use(params);
  const user = useStoredUser();
  const [view, setView] = useState<CommunityView | null>(null);
  const [missing, setMissing] = useState(false);
  const [message, setMessage] = useState("");

  const load = useCallback(() => {
    (user ? communities.view(communityId) : communities.publicView(communityId))
      .then(setView)
      .catch(() => setMissing(true));
  }, [communityId, user]);

  useEffect(() => {
    load();
  }, [load]);

  async function act(action: () => Promise<CommunityView>) {
    setMessage("");
    try {
      setView(await action());
      return true;
    } catch (error) {
      setMessage(
        error instanceof Error ? error.message : "Something went wrong",
      );
      return false;
    }
  }

  const c = view?.community;
  const crumb = (
    <DetailCrumb href="/communities" section="Communities" title={c?.name} />
  );

  if (missing) {
    return (
      <WorkspaceShell active="communities" title={crumb}>
        <section className="mx-auto max-w-md px-4 py-24 text-center">
          <h1 className="text-xl font-semibold">
            We couldn&apos;t find that community
          </h1>
          <Link href="/communities" className="btn btn-primary mt-6">
            All communities
          </Link>
        </section>
      </WorkspaceShell>
    );
  }
  if (!view || !c)
    return (
      <WorkspaceShell active="communities" title={crumb}>
        {null}
      </WorkspaceShell>
    );

  const active = view.myStatus === "ACTIVE";
  const where = [c.career && categoryLabel(c.career), c.city]
    .filter(Boolean)
    .join(" · ");

  return (
    <WorkspaceShell active="communities" title={crumb}>
      <article className="page-detail">
        <Link href="/communities" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All communities
        </Link>

        <div className="detail-grid mt-10">
          <header className="min-w-0">
            <p className="eyebrow">{where || "Open to every career"}</p>
            <h1 className="mt-2 font-serif text-4xl leading-tight tracking-tight md:text-5xl">
              {c.name}
            </h1>
            <p className="mt-4 max-w-2xl text-[17px] leading-8 whitespace-pre-line text-ink-2">
              {c.description}
            </p>
            {c.rules && (
              <div className="mt-6 max-w-2xl rounded-lg border border-line px-4 py-3">
                <p className="text-xs font-medium text-ink-3">
                  Community rules
                </p>
                <p className="mt-1 text-sm whitespace-pre-line text-ink">
                  {c.rules}
                </p>
              </div>
            )}
          </header>

          <aside className="detail-side">
            <div className="space-y-4 lg:sticky lg:top-20">
              <div className="rounded-lg border border-line p-4">
                <p className="text-sm text-ink-2 tabular-nums">
                  {c.memberCount} {c.memberCount === 1 ? "member" : "members"} ·{" "}
                  {c.open ? "Anyone can join" : "Members are approved"}
                </p>
                <div className="mt-3">
                  {!user ? (
                    <Link href="/login" className="btn btn-primary w-full">
                      Log in to join
                    </Link>
                  ) : user.admin ? null : view.owner ? (
                    <div className="flex items-center justify-between gap-2">
                      <p className="text-sm text-ink-2">
                        You started this community.
                      </p>
                      <MuteButton communityId={communityId} />
                    </div>
                  ) : active ? (
                    <div className="flex items-center gap-1">
                      <button
                        type="button"
                        onClick={() =>
                          act(() => communities.leave(communityId))
                        }
                        className="btn btn-ghost btn-sm"
                      >
                        Leave
                      </button>
                      <MuteButton communityId={communityId} />
                    </div>
                  ) : view.myStatus === "REMOVED" ? (
                    <p className="text-sm text-ink-2">
                      You were removed from this community.
                    </p>
                  ) : view.myStatus === "REQUESTED" ? (
                    <p className="text-sm text-ink-2">
                      You&apos;ve asked to join. {c.ownerName} will decide.
                    </p>
                  ) : (
                    <>
                      <button
                        type="button"
                        onClick={() => act(() => communities.join(communityId))}
                        className="btn btn-primary w-full"
                      >
                        {c.open ? "Join" : "Ask to join"}
                      </button>
                      {c.rules && (
                        <p className="mt-2 text-xs text-ink-3">
                          By joining you agree to the community rules.
                        </p>
                      )}
                    </>
                  )}
                </div>
              </div>

              {(view.owner || view.moderator) && (
                <ManagePanel view={view} act={act} />
              )}

              {(view.owner || view.moderator) && view.requests.length > 0 && (
                <div className="rounded-lg border border-line p-4">
                  <p className="text-sm font-semibold">Asking to join</p>
                  <ul className="mt-2 space-y-2">
                    {view.requests.map((r) => (
                      <li
                        key={r.userId}
                        className="flex items-center gap-2 text-sm"
                      >
                        <Link
                          href={`/profile/${r.userId}`}
                          className="min-w-0 flex-1 truncate hover:underline"
                        >
                          {r.name}
                        </Link>
                        <button
                          type="button"
                          onClick={() =>
                            act(() =>
                              communities.approve(communityId, r.userId),
                            )
                          }
                          className="btn btn-secondary btn-sm"
                        >
                          Approve
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            act(() =>
                              communities.decline(communityId, r.userId),
                            )
                          }
                          className="btn btn-ghost btn-sm"
                        >
                          Decline
                        </button>
                      </li>
                    ))}
                  </ul>
                </div>
              )}

              <div>
                <p className="text-sm font-semibold">Members</p>
                <ul className="mt-2 flex flex-wrap gap-1.5">
                  {view.members.map((m) => (
                    <li key={m.userId}>
                      <Link href={`/profile/${m.userId}`} title={m.name}>
                        <Avatar name={m.name} size={28} />
                      </Link>
                    </li>
                  ))}
                </ul>
                <p className="mt-3 text-xs text-ink-3">
                  Started by{" "}
                  <Link
                    href={`/profile/${c.ownerId}`}
                    className="hover:underline"
                  >
                    {c.ownerName}
                  </Link>
                </p>
                {!view.owner && (
                  <div className="mt-2">
                    <ReportButton
                      targetType="COMMUNITY"
                      targetId={c.id}
                      targetOwnerId={c.ownerId}
                      targetTitle={c.name}
                      label="Report this community"
                    />
                  </div>
                )}
              </div>
            </div>
          </aside>

          <section className="min-w-0">
            {message && (
              <p
                role="alert"
                className="mt-8 rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-sm text-danger"
              >
                {message}
              </p>
            )}
            {active && (
              <div className="mt-8">
                <Composer
                  placeholder="Share work in progress, ask a question, or pass on an opportunity"
                  onSend={(body, link) =>
                    act(() => communities.post(communityId, body, link))
                  }
                />
              </div>
            )}
            {!c.open && !active ? (
              <p className="mt-10 text-sm text-ink-3">
                Posts here are for members.
              </p>
            ) : view.posts.length === 0 ? (
              <p className="mt-10 text-sm text-ink-3">
                No posts yet.{active ? " Start the conversation." : ""}
              </p>
            ) : (
              <ul className="mt-10">
                {view.posts.map((post) => (
                  <Post
                    key={post.id}
                    post={post}
                    communityId={communityId}
                    communityName={c.name}
                    canReply={active}
                    act={act}
                  />
                ))}
              </ul>
            )}
          </section>
        </div>
      </article>
    </WorkspaceShell>
  );
}
