/* eslint-disable @next/next/no-img-element -- the light and dark logos are swapped by this page's own theme switch */
import type { Metadata } from "next";
import "./landing.css";
import ThemeToggle from "../components/landing/ThemeToggle";

export const metadata: Metadata = {
  title: "Gummi",
  description:
    "Gummi is where African talent proves what it can do. Real challenges, reviewed proof of work, teammate ratings and affordable learning, so opportunity follows skill, not connections.",
};

// Deterministic sample pattern for the preview graph.
function SampleGraph() {
  return (
    <div className="graph" aria-hidden="true">
      {Array.from({ length: 22 }, (_, w) => (
        <div key={w} className="graph-col">
          {Array.from({ length: 7 }, (_, d) => {
            const i = w * 7 + d;
            const v = (i * 37 + (i % 7) * 11) % 17;
            const level = v > 13 ? 3 : v > 10 ? 2 : v > 6 ? 1 : 0;
            return <span key={d} style={{ backgroundColor: `var(--graph-${level})` }} />;
          })}
        </div>
      ))}
    </div>
  );
}

/** The public home page. Same design and words as gummiapp.com, with sign-up and log-in links. */
export default function HomePage() {
  return (
    <div id="lp" className="lp" suppressHydrationWarning>
      {/* Apply the saved theme before paint, so there's no flash. */}
      <script
        dangerouslySetInnerHTML={{
          __html:
            'try{var t=localStorage.getItem("gummi-theme");if(t==="light"||t==="dark")document.getElementById("lp").dataset.theme=t}catch(e){}',
        }}
      />
        {/* Craft patterns, drawn once and reused: Imigongo (Rwandan geometric art) and agaseke weaving. */}
        <svg width="0" height="0" className="defs" aria-hidden="true">
          <defs>
            <pattern id="imigongo" width="40" height="20" patternUnits="userSpaceOnUse">
              <path d="M0 20 L10 0 L20 20 L30 0 L40 20" fill="none" stroke="currentColor" strokeWidth="1.5" />
            </pattern>
            <pattern id="imigongo-diamond" width="36" height="36" patternUnits="userSpaceOnUse">
              <path d="M18 2 L34 18 L18 34 L2 18 Z" fill="none" stroke="currentColor" strokeWidth="1.2" />
              <path d="M18 10 L26 18 L18 26 L10 18 Z" fill="none" stroke="currentColor" strokeWidth="1.2" />
            </pattern>
            <pattern id="weave" width="16" height="16" patternUnits="userSpaceOnUse">
              <path d="M0 4h8M8 12h8" stroke="currentColor" strokeWidth="2" />
              <path d="M12 0v8M4 8v8" stroke="currentColor" strokeWidth="2" />
            </pattern>
          </defs>
        </svg>

        <header className="topbar">
          <div className="wrap topbar-inner">
            <a href="#top" className="logo" aria-label="Gummi home">
              <img src="/brand/gummi-mark.png" alt="" className="logo-mark only-light" width="28" height="28" />
              <img src="/brand/gummi-mark-dark.png" alt="" className="logo-mark only-dark" width="28" height="28" />
              <img src="/brand/gummi-wordmark.png" alt="GUMMI" className="logo-word only-light" height="16" />
              <img src="/brand/gummi-wordmark-dark.png" alt="GUMMI" className="logo-word only-dark" height="16" />
            </a>
            <nav className="topnav" aria-label="Sections">
              <a href="#how" className="navlink">How it works</a>
              <a href="#who" className="navlink">Who it&apos;s for</a>
              <a href="#model" className="navlink">For investors</a>
              <a href="#faq" className="navlink">FAQ</a>
            </nav>
            <div className="topbar-actions">
              <ThemeToggle />
              <a href="/login" className="btn btn-ghost btn-sm hide-xs">Log in</a>
              <a href="/register" className="btn btn-primary btn-sm">Get started</a>
            </div>
          </div>
        </header>

        <main id="top">
          {/* Hero */}
          <section className="hero">
            <div className="hero-pattern" aria-hidden="true"><svg><rect width="100%" height="100%" fill="url(#imigongo-diamond)" /></svg></div>
            <div className="wrap hero-grid">
              <div className="hero-copy">
                <span className="pill"><span className="dot"></span>Early access · Built in Kigali, for Africa and beyond</span>
                <h1>Talent should not depend on <span className="hand">connections.<svg viewBox="0 0 300 20" preserveAspectRatio="none" aria-hidden="true"><path d="M3 14 C 60 4, 130 4, 180 10 S 270 16, 297 6" /></svg></span></h1>
                <p className="lead">
                  Gummi is where skilled people prove what they can do. Take on real challenges, get your work
                  reviewed by peers and experts, build with real teams, and let opportunity find you through your work.
                </p>
                <div className="hero-actions">
                  <a href="/register" className="btn btn-primary btn-lg">Create your profile <span aria-hidden="true">→</span></a>
                  <a href="#how" className="btn btn-secondary btn-lg">See how it works</a>
                </div>
                <ul className="hero-points">
                  <li><span aria-hidden="true">✓</span> Free to join</li>
                  <li><span aria-hidden="true">✓</span> Learning from $1</li>
                  <li><span aria-hidden="true">✓</span> No CV needed</li>
                </ul>
              </div>

              <div className="hero-visual" aria-hidden="true">
                <div className="preview">
                  <div className="preview-bar"><span></span><span></span><span></span><em>gummiapp.com/amani</em></div>
                  <div className="preview-main">
                    <div className="person">
                      <span className="avatar">AU</span>
                      <div>
                        <p className="person-name">Amani Uwase</p>
                        <p className="muted small">Product designer · Kigali · Open to collaborate</p>
                      </div>
                    </div>
                    <div className="trust-row">
                      <div><strong>4</strong><span>verified proofs</span></div>
                      <div><strong>4.6</strong><span>teammate rating</span></div>
                      <div><strong>3</strong><span>projects shipped</span></div>
                    </div>
                    <SampleGraph />
                    <div className="rows">
                      <div className="row">
                        <div><p className="row-title">Booking flow for a Kigali salon</p><p className="small muted">Case study · reviewed by 3 peers</p></div>
                        <span className="badge badge-ok">✓ Verified</span>
                      </div>
                      <div className="row">
                        <div><p className="row-title">Savings-group dashboard</p><p className="small muted">Challenge answer · Expert review</p></div>
                        <span className="badge badge-warn">In review</span>
                      </div>
                    </div>
                  </div>
                </div>
                <p className="note note-1">real work,<br />not adjectives</p>
                <p className="note note-2">reviewed by people<br />who do the job</p>
              </div>
            </div>
          </section>

          <div className="band" aria-hidden="true"><svg><rect width="100%" height="100%" fill="url(#imigongo)" /></svg></div>

          {/* The problem */}
          <section className="section wrap problem">
            <div className="section-head">
              <p className="eyebrow">Why Gummi</p>
              <h2>Talent is everywhere. <em>Opportunity isn&apos;t.</em></h2>
              <p className="section-lead">
                Across the continent, brilliant designers, developers, creators and marketers are doing real work
                that nobody sees. Hiring still runs on who you know, which school you went to, and a CV that says
                little about what you can actually do.
              </p>
            </div>
            <div className="stats">
              <div className="stat"><strong>~60%</strong><span>of Africa&apos;s population is under 25, the youngest in the world.</span></div>
              <div className="stat"><strong>1 in 4</strong><span>people on Earth will be African by 2050.</span></div>
              <div className="stat"><strong>10–12M</strong><span>young Africans enter the workforce every year.</span></div>
            </div>
            <p className="source">Sources: UN DESA World Population Prospects; African Development Bank.</p>
            <div className="contrast">
              <div className="contrast-col">
                <p className="contrast-label">Today</p>
                <ul>
                  <li>Referrals and networks decide who gets in</li>
                  <li>CVs and certificates stand in for skill</li>
                  <li>Courses cost more than a month&apos;s income</li>
                  <li>Good work stays invisible</li>
                </ul>
              </div>
              <div className="contrast-col contrast-col-gummi">
                <p className="contrast-label">With Gummi</p>
                <ul>
                  <li>Proof of real work decides who gets in</li>
                  <li>Peers and experts verify what you can do</li>
                  <li>Live sessions from $1 to $10</li>
                  <li>Your work builds a reputation that travels</li>
                </ul>
              </div>
            </div>
          </section>

          {/* How it works */}
          <section id="how" className="section how">
            <div className="wrap">
              <div className="section-head">
                <p className="eyebrow">How it works</p>
                <h2>One loop: <em>challenge, proof, trust, opportunity.</em></h2>
                <p className="section-lead">Every step leaves something others can check. Over time, that becomes a reputation no one can fake.</p>
              </div>
              <ol className="loop">
                <li className="loop-step">
                  <span className="loop-num">01</span>
                  <svg className="loop-icon" viewBox="0 0 48 48" aria-hidden="true"><circle cx="24" cy="24" r="18" /><circle cx="24" cy="24" r="10" /><circle cx="24" cy="24" r="3" className="fill" /></svg>
                  <h3>Take on a challenge</h3>
                  <p>Real problems set by experts and organizations. Or share work you&apos;ve already done.</p>
                </li>
                <li className="loop-step">
                  <span className="loop-num">02</span>
                  <svg className="loop-icon" viewBox="0 0 48 48" aria-hidden="true"><rect x="10" y="6" width="28" height="36" rx="3" /><path d="M16 16h16M16 23h16M16 30h9" /></svg>
                  <h3>Turn it into proof</h3>
                  <p>Show the problem, your process and the outcome, with links to the real thing.</p>
                </li>
                <li className="loop-step">
                  <span className="loop-num">03</span>
                  <svg className="loop-icon" viewBox="0 0 48 48" aria-hidden="true"><path d="M24 5l16 6v12c0 10-7 17-16 20C15 40 8 33 8 23V11z" /><path d="M17 24l5 5 9-10" /></svg>
                  <h3>Earn trust</h3>
                  <p>Peer and expert reviews verify your proof. Teammates rate how you work together.</p>
                </li>
                <li className="loop-step">
                  <span className="loop-num">04</span>
                  <svg className="loop-icon" viewBox="0 0 48 48" aria-hidden="true"><path d="M8 18h32v22H8z" /><path d="M18 18v-5a6 6 0 0 1 12 0v5" /><circle cx="24" cy="29" r="3" className="fill" /></svg>
                  <h3>Unlock opportunities</h3>
                  <p>Jobs, gigs, internships and funding open up because of what you&apos;ve proven.</p>
                </li>
              </ol>
            </div>
          </section>

          {/* What's inside */}
          <section className="section wrap features">
            <div className="section-head">
              <p className="eyebrow">What&apos;s inside</p>
              <h2>Everything a career needs, <em>in one place.</em></h2>
            </div>
            <div className="feature-grid">
              <article className="feature feature-wide">
                <div className="feature-pattern" aria-hidden="true"><svg><rect width="100%" height="100%" fill="url(#weave)" /></svg></div>
                <p className="feature-kicker">Proof of work</p>
                <h3>A profile built from evidence</h3>
                <p>Each proof tells the story of real work: the problem, the process, the outcome and the tools used. Reviews add up to a verification score anyone can check.</p>
                <div className="mini-proof">
                  <span className="mini-score">87<small>/100</small></span>
                  <div>
                    <p className="row-title">Checkout with a pinned cart</p>
                    <p className="small muted">Verified · 1 expert review</p>
                  </div>
                </div>
              </article>
              <article className="feature">
                <p className="feature-kicker">Challenges</p>
                <h3>Real problems, set by real people</h3>
                <p>Experts and organizations post briefs. Submissions become proof, ranked by review.</p>
              </article>
              <article className="feature">
                <p className="feature-kicker">Projects</p>
                <h3>Build with a team</h3>
                <p>Join projects that need your role. When they ship, teammates rate reliability, contribution, communication and delivery.</p>
              </article>
              <article className="feature">
                <p className="feature-kicker">Learn</p>
                <h3>Learn from people who do the work</h3>
                <p>Live workshops, critiques and mentorship from $1 to $10. Never a $300 course.</p>
              </article>
              <article className="feature">
                <p className="feature-kicker">Opportunities</p>
                <h3>Doors that open with trust</h3>
                <p>Each opportunity says what unlocks it: verified proofs, a collaboration score. No gatekeepers.</p>
              </article>
            </div>
          </section>

          {/* Who it's for */}
          <section id="who" className="section who">
            <div className="wrap">
              <div className="section-head">
                <p className="eyebrow">Who it&apos;s for</p>
                <h2>Four ways to be <em>part of it.</em></h2>
              </div>
              <div className="roles">
                <article className="role">
                  <span className="role-mark" aria-hidden="true"><svg><rect width="100%" height="100%" fill="url(#imigongo)" /></svg></span>
                  <h3>Members</h3>
                  <p>Designers, developers, creators and marketers who want their work to speak for them.</p>
                  <ul><li>Build a verified portfolio</li><li>Join teams, earn ratings</li><li>Get discovered</li></ul>
                </article>
                <article className="role">
                  <span className="role-mark" aria-hidden="true"><svg><rect width="100%" height="100%" fill="url(#imigongo-diamond)" /></svg></span>
                  <h3>Experts</h3>
                  <p>Professionals who want to give back and earn: review work, set challenges, teach.</p>
                  <ul><li>Host paid live sessions</li><li>Set practical challenges</li><li>Find the next great hire</li></ul>
                </article>
                <article className="role">
                  <span className="role-mark" aria-hidden="true"><svg><rect width="100%" height="100%" fill="url(#weave)" /></svg></span>
                  <h3>Organizations</h3>
                  <p>Companies, startups and NGOs looking for people who can do the work.</p>
                  <ul><li>Post real problems as challenges</li><li>Hire from verified work</li><li>See how candidates collaborate</li></ul>
                </article>
                <article className="role">
                  <span className="role-mark" aria-hidden="true"><svg><rect width="100%" height="100%" fill="url(#imigongo)" /></svg></span>
                  <h3>Partners</h3>
                  <p>Schools, hubs, foundations and programs that back young talent.</p>
                  <ul><li>Run programs on Gummi</li><li>Fund opportunities</li><li>Follow real outcomes</li></ul>
                </article>
              </div>
            </div>
          </section>

          {/* A story */}
          <section className="section wrap story">
            <div className="story-card">
              <div className="story-pattern" aria-hidden="true"><svg><rect width="100%" height="100%" fill="url(#imigongo-diamond)" /></svg></div>
              <p className="eyebrow">How it could go for Amani <span className="muted">· an illustrative story</span></p>
              <ol className="timeline">
                <li><span className="when">Week 1</span><p>Amani, a self-taught designer in Kigali, answers a challenge from a local fintech: redesign a savings-group dashboard.</p></li>
                <li><span className="when">Week 2</span><p>Two peers and an expert review her proof. It&apos;s verified with a score of 87. She joins a $2 live critique to sharpen it.</p></li>
                <li><span className="when">Month 2</span><p>She joins a four-person team building SMS bookings for salons. When it ships, her teammates rate her 4.6 out of 5.</p></li>
                <li><span className="when">Month 3</span><p>A junior product designer role unlocks for people with verified proof and a 4.0+ collaboration score. She applies with her work, not a CV.</p></li>
              </ol>
              <p className="story-quote">“A real project says more than a perfect bio.”</p>
            </div>
          </section>

          {/* Principles */}
          <section className="section principles">
            <div className="wrap">
              <div className="section-head">
                <p className="eyebrow">What we believe</p>
                <h2>Built with care, <em>for people.</em></h2>
              </div>
              <div className="principle-grid">
                <div className="principle"><h3>Proof over noise</h3><p>What you&apos;ve built matters more than titles, followers or where you studied.</p></div>
                <div className="principle"><h3>People are the product</h3><p>Technology works quietly in the background. Reviews, teams and mentors do the real work.</p></div>
                <div className="principle"><h3>Affordable by design</h3><p>Priced for African realities. Joining is free and learning starts at a dollar.</p></div>
                <div className="principle"><h3>Fair and transparent</h3><p>Every requirement is visible. Reviews can&apos;t be changed after the fact. Nobody buys their way in.</p></div>
              </div>
            </div>
          </section>

          {/* For investors */}
          <section id="model" className="section wrap model">
            <div className="section-head">
              <p className="eyebrow">For investors and partners</p>
              <h2>A trust layer for <em>Africa&apos;s talent economy.</em></h2>
              <p className="section-lead">
                Gummi turns skill into a signal employers can rely on. Every challenge, review, project and session
                adds to a reputation network that grows more valuable with every person who joins.
              </p>
            </div>
            <div className="model-grid">
              <div className="model-card">
                <h3>How Gummi earns</h3>
                <ul className="model-list">
                  <li><strong>Learning</strong><span>A 12% share of every paid seat in live sessions ($1–$10). Experts keep the rest.</span></li>
                  <li><strong>Organizations</strong><span>Posting challenges and hiring from verified talent.</span></li>
                  <li><strong>Partners</strong><span>Programs, sponsored challenges and funded opportunities run on Gummi.</span></li>
                </ul>
              </div>
              <div className="model-card">
                <h3>Where we are</h3>
                <ul className="progress-list">
                  <li className="done">Proof of work with peer and expert verification</li>
                  <li className="done">Challenges with ranked submissions</li>
                  <li className="done">Team projects with teammate ratings</li>
                  <li className="done">Live learning sessions with a fair fee split</li>
                  <li className="done">Opportunities unlocked by trust</li>
                  <li className="next">Pilot with first members and partners in Kigali</li>
                  <li className="next">Mobile money payments</li>
                </ul>
              </div>
            </div>
            <div className="model-cta">
              <p>Interested in backing Gummi or running a program with us?</p>
              <a href="/register" className="btn btn-secondary">Create a partner account</a>
            </div>
          </section>

          {/* FAQ */}
          <section id="faq" className="section faq">
            <div className="wrap faq-grid">
              <div className="section-head">
                <p className="eyebrow">Questions</p>
                <h2>Good to <em>know.</em></h2>
              </div>
              <div className="faq-list">
                <details>
                  <summary>Is Gummi free?</summary>
                  <p>Yes. Joining, sharing proof, getting reviews, joining projects and applying to opportunities are free. Live sessions cost between $1 and $10, set by the expert, and many are free.</p>
                </details>
                <details>
                  <summary>How is work verified?</summary>
                  <p>Peers and experts review each proof against its problem, process and outcome. A proof is verified after one expert review, or three peer reviews, averaging 3.5 out of 5 or more.</p>
                </details>
                <details>
                  <summary>Do I need a degree or a CV?</summary>
                  <p>No. Your proof of work, the reviews it earns and your teammates&apos; ratings are what count.</p>
                </details>
                <details>
                  <summary>Which fields are supported?</summary>
                  <p>We start with tech builders, creative designers, visual media creators, and content and digital marketers. More will follow.</p>
                </details>
                <details>
                  <summary>Where is Gummi available?</summary>
                  <p>We&apos;re starting in Kigali, Rwanda, and opening to talent across Africa. Anyone can create an account from anywhere.</p>
                </details>
                <details>
                  <summary>Can I start today?</summary>
                  <p>Yes. Create your profile, share your first proof and take on a challenge. We&apos;re in early access, so Gummi keeps improving as you use it.</p>
                </details>
              </div>
            </div>
          </section>

          {/* Waitlist */}
          <section id="start" className="join">
            <div className="join-pattern" aria-hidden="true"><svg><rect width="100%" height="100%" fill="url(#weave)" /></svg></div>
            <div className="wrap join-inner">
              <div className="join-copy">
                <p className="eyebrow">Start now</p>
                <h2>Your work deserves <em>to be seen.</em></h2>
                <p className="muted">
                  Create your profile, share your first proof and start building a reputation people can trust.
                  Experts, organizations, partners and investors are welcome too.
                </p>
              </div>

              <div className="card start-card">
                <h3 className="form-title">Create your profile</h3>
                <p className="muted">It&apos;s free, and takes a minute.</p>
                <ul className="start-list">
                  <li>Share proof of real work</li>
                  <li>Get reviewed by peers and experts</li>
                  <li>Unlock opportunities with trust</li>
                </ul>
                <div className="start-actions">
                  <a href="/register" className="btn btn-primary btn-block btn-lg">Get started</a>
                  <a href="/login" className="btn btn-secondary btn-block">I already have an account</a>
                </div>
              </div>
            </div>
          </section>
        </main>

        <footer className="footer">
          <div className="wrap footer-inner">
            <div>
              <a href="#top" className="logo" aria-label="Gummi home">
                <img src="/brand/gummi-mark.png" alt="" className="logo-mark only-light" width="28" height="28" />
                <img src="/brand/gummi-mark-dark.png" alt="" className="logo-mark only-dark" width="28" height="28" />
                <img src="/brand/gummi-wordmark.png" alt="GUMMI" className="logo-word only-light" height="16" />
                <img src="/brand/gummi-wordmark-dark.png" alt="GUMMI" className="logo-word only-dark" height="16" />
              </a>
              <p className="footer-tag">Proof over noise. Made with care in Kigali.</p>
            </div>
            <nav className="footer-nav" aria-label="Footer">
              <a href="#how">How it works</a>
              <a href="#who">Who it&apos;s for</a>
              <a href="#model">For investors</a>
              <a href="#faq">FAQ</a>
              <a href="/login">Log in</a>
              <a href="/register">Get started</a>
            </nav>
          </div>
          <p className="wrap footer-copy">© {new Date().getFullYear()} Gummi. Patterns inspired by Imigongo and agaseke, crafts of Rwanda.</p>
        </footer>
    </div>
  );
}
