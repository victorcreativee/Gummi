import type { Metadata } from "next";
import ResetPasswordForm from "../../components/auth/ResetPasswordForm";

// The link's token is a secret, so it must never travel to another site as a referrer.
export const metadata: Metadata = { referrer: "no-referrer" };

export default async function ResetPasswordPage({
  searchParams,
}: {
  searchParams: Promise<{ token?: string }>;
}) {
  const { token } = await searchParams;
  return <ResetPasswordForm token={token || ""} />;
}
