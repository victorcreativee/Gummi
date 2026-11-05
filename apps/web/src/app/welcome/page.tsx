import type { Metadata } from "next";
import WelcomeFlow from "../../components/onboarding/WelcomeFlow";

export const metadata: Metadata = { title: "Welcome to Gummi" };

export default function WelcomePage() {
  return <WelcomeFlow />;
}
