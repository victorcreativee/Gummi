import Logo from "../components/ui/Logo";
import Avatar from "../components/ui/Avatar";
import { ArrowRightIcon, CheckIcon } from "../components/ui/Icons";

async function getApiHealth() {
  try {
    const res = await fetch(
      `${process.env.NEXT_PUBLIC_API_BASE_URL}/api/health`,
      { cache: "no-store" }
    );

    if (!res.ok) return null;
    return res.json();
  } catch {
    return null;
  }
}

const STEPS = [
  {
    n: "01",
    title: "Show the work",
    body: "Add projects, case studies and links. Explain the problem, your process and what changed.",
  },
  {
    n: "02",
    title: "Get it reviewed",
    body: "Peers and professionals review your proof, so your profile carries signals people can trust.",
  },
  {
    n: "03",
    title: "Get discovered",
    body: "Mentors, collaborators and organisations find you by what you've built — not who you know.",
  },
];

// Deterministic sample pattern for the preview graph.
const PREVIEW = Array.from({ length: 7 * 18 }, (_, i) => {
  const v = (i * 37 + (i % 7) * 11) % 17;
  return v > 13 ? 3 : v > 10 ? 2 : v > 6 ? 1 : 0;
});

export default async function HomePage() {
  const apiHealth = await getApiHealth();
  const connected = Boolean(apiHealth?.success);

  return (
    <main className="min-h-screen bg-canvas text-ink">
      <header className="sticky top-0 z-30 border-b border-line/70 bg-canvas/85 backdrop-blur">
        <div className="mx-auto flex h-14 max-w-6xl items-center justify-between px-4 md:px-6">
          <div className="flex items-center gap-8">
            <Logo />
            <nav className="hidden items-center gap-1 md:flex">
              <a href="#how" className="btn btn-ghost btn-sm">
                How it works
              </a>
              <a href="#why" className="btn btn-ghost btn-sm">
                Why GUMMI
              </a>
            </nav>
          </div>

          <div className="flex items-center gap-2">
            <a href="/login" className="btn btn-ghost btn-sm">
              Log in
            </a>
            <a href="/register" className="btn btn-primary btn-sm">
              Get started
            </a>
          </div>
        </div>
      </header>

      {/* Hero */}
      <section className="mx-auto max-w-6xl px-4 pt-20 pb-16 text-center md:px-6 md:pt-28">
        <span className="inline-flex items-center gap-2 rounded-full border border-line bg-paper px-3 py-1 text-xs font-medium text-ink-2">
          <span className="h-1.5 w-1.5 rounded-full bg-brand" />
          Built for hidden talent
        </span>

        <h1 className="mx-auto mt-6 max-w-3xl text-[44px] leading-[1.05] font-semibold tracking-[-0.035em] md:text-[68px]">
          Talent should not depend on{" "}
          <span className="font-serif font-normal tracking-normal text-brand-ink italic">
            connections.
          </span>
        </h1>

        <p className="mx-auto mt-6 max-w-xl text-lg leading-8 text-ink-2">
          GUMMI helps skilled people prove what they can do, learn from real
          professionals, build together, and get discovered through their work.
        </p>

        <div className="mt-9 flex flex-col items-center justify-center gap-3 sm:flex-row">
          <a href="/register" className="btn btn-primary btn-lg">
            Start your proof profile <ArrowRightIcon size={16} />
          </a>
          <a href="/login" className="btn btn-secondary btn-lg">
            I already have an account
          </a>
        </div>

        <p className="mt-5 inline-flex items-center gap-1.5 text-xs text-ink-3">
          <span
            className={`h-1.5 w-1.5 rounded-full ${connected ? "bg-ok" : "bg-danger"}`}
          />
          API {connected ? "connected" : "not connected"}
        </p>
      </section>

      {/* Product preview */}
      <section className="mx-auto max-w-5xl px-4 md:px-6">
        <div className="overflow-hidden rounded-xl border border-line bg-canvas shadow-[0_24px_60px_-28px_rgba(31,35,40,0.25)]">
          <div className="flex h-9 items-center gap-1.5 border-b border-line bg-paper px-4">
            <span className="h-2.5 w-2.5 rounded-full bg-line-2" />
            <span className="h-2.5 w-2.5 rounded-full bg-line-2" />
            <span className="h-2.5 w-2.5 rounded-full bg-line-2" />
            <span className="ml-3 text-xs text-ink-3">gummi.app/amani</span>
          </div>

          <div className="grid md:grid-cols-[200px_1fr]">
            <div className="hidden border-r border-line bg-paper p-3 md:block">
              {["Profile", "Proof ledger", "Micro-Academy", "Projects"].map(
                (item, i) => (
                  <div
                    key={item}
                    className={`rounded-md px-2 py-1.5 text-left text-[13px] ${
                      i === 0 ? "bg-paper-2 font-medium" : "text-ink-3"
                    }`}
                  >
                    {item}
                  </div>
                )
              )}
            </div>

            <div className="p-6 text-left md:p-8">
              <div className="flex items-center gap-4">
                <Avatar name="Amani Uwase" size={52} />
                <div>
                  <p className="text-lg font-semibold">Amani Uwase</p>
                  <p className="text-sm text-ink-2">
                    Product designer · Kigali · Open to collaborate
                  </p>
                </div>
              </div>

              <div className="mt-6 flex gap-[3px] overflow-hidden">
                {Array.from({ length: 18 }).map((_, w) => (
                  <div key={w} className="flex flex-col gap-[3px]">
                    {PREVIEW.slice(w * 7, w * 7 + 7).map((lvl, d) => (
                      <span
                        key={d}
                        className="h-3 w-3 rounded-[3px]"
                        style={{ backgroundColor: `var(--graph-${lvl})` }}
                      />
                    ))}
                  </div>
                ))}
              </div>

              <div className="mt-6 divide-y divide-line rounded-lg border border-line">
                {[
                  ["Booking flow for a Kigali salon", "Case study", "Verified"],
                  ["Brand identity for a youth NGO", "Project", "In review"],
                ].map(([title, type, status]) => (
                  <div
                    key={title}
                    className="flex items-center justify-between gap-3 px-4 py-3"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium">{title}</p>
                      <p className="text-xs text-ink-3">Creative designer · {type}</p>
                    </div>
                    <span
                      className={`inline-flex h-6 items-center gap-1 rounded-full border px-2 text-xs font-medium ${
                        status === "Verified"
                          ? "border-ok/20 bg-ok-soft text-ok"
                          : "border-warn/20 bg-warn-soft text-warn"
                      }`}
                    >
                      {status === "Verified" && <CheckIcon size={12} />}
                      {status}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* How it works */}
      <section id="how" className="mx-auto max-w-6xl px-4 py-24 md:px-6">
        <p className="eyebrow">How it works</p>
        <h2 className="mt-2 max-w-xl text-3xl font-semibold tracking-tight">
          A profile built from evidence, not adjectives.
        </h2>

        <div className="mt-10 grid gap-px overflow-hidden rounded-xl border border-line bg-line md:grid-cols-3">
          {STEPS.map((step) => (
            <div key={step.n} className="bg-canvas p-6">
              <p className="font-mono text-xs text-ink-3">{step.n}</p>
              <h3 className="mt-6 text-base font-semibold">{step.title}</h3>
              <p className="mt-2 text-sm leading-6 text-ink-2">{step.body}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Human note */}
      <section id="why" className="border-y border-line bg-paper">
        <div className="mx-auto max-w-3xl px-4 py-20 text-center md:px-6">
          <p className="font-serif text-3xl leading-snug md:text-[40px]">
            “A real project says more than a perfect bio.”
          </p>
          <p className="mt-6 text-sm text-ink-2">
            Clear thinking. Real execution. Work people can verify.
          </p>
          <a href="/register" className="btn btn-primary mt-8">
            Create your profile
          </a>
        </div>
      </section>

      <footer className="mx-auto flex max-w-6xl flex-col items-center justify-between gap-4 px-4 py-10 text-sm text-ink-3 sm:flex-row md:px-6">
        <Logo />
        <p>Proof over noise. Made with care in Africa.</p>
      </footer>
    </main>
  );
}
