# Local test accounts

For the local database only. Every account uses the shared local test password from the team's setup notes.

| Email | Role | Notes |
|---|---|---|
| org1550@example.test | Organization | Kigali Studio QA |
| m11550@example.test | Member | Aline QA, Professional in Creative & Visual Design (set by hand for team matching) |
| m21550@example.test | Member | Brian QA, Professional in Creative & Visual Design (set by hand for team matching) |
| ex1550@example.test | Expert | Esther QA, set to Expert by hand for testing |
| walk1110@example.test | Member | Ines Walkthrough, Professional in Motion Design (set by hand for team matching) |
| walk1110b@example.test | Member | Kalisa Walkthrough, Animation; one proof removed by an admin in testing |
| partner1130@example.test | Partner | Kigali Angels QA (made 2026-11-30 for ventures) |
| admin1110@example.test | Member + admin | Gummi Admin. Admin because dev.sh sets GUMMI_ADMIN_EMAILS to it |

Test data: Esther offers "A usability review of one key flow" (Creative & Visual Design). Kigali Studio QA's request for it is complete and reviewed; Ines's request is in progress.
Kigali Studio QA and Ines have a test conversation in Messages (one message just says "x", from a security test).
Communities: Esther started "Kigali creative designers" (open; Ines and Kalisa are in it). Kigali Studio QA started "Kigali Studio team" (approval needed; Ines approved).
Team matching (2026-11-26): Aline, Brian and Ines were marked Professional by hand in the local ai database, since nobody had passed all three checks locally. Esther leads "Market day booking app" (Aline joined by invite; Brian declined an invite, then asked to join) and "Clinic explainer video" (Ines joined by invite).
Learning paths (2026-11-30): Esther made "From first frame to client work" (Motion Design, published; Ines follows it, 2 of 4 done: her Professional step and a linked proof) and "Design for real users in Rwanda" (Creative & Visual Design, published, no followers yet).
Ventures (2026-11-30): "Market day booking app" was marked completed (Esther rated Aline) and became the venture "Soko Book" (Esther founder, Aline co-founder, raising $5,000). Kigali Angels QA sent funding interest.

Mentoring (2026-11-30): Esther mentors in Motion Design (1 spot) and Ines offers Motion Design mentoring as a Professional (2 spots). Kalisa was mentored by Esther, then ended it and said it helped, with a public thank-you. Aline is being mentored by Esther now, with one check-in.

Possible copies (2026-12-07): Kalisa posted "Checkout for corner shops" and Brian posted "Shop checkout", both linking to the same Figma file as Aline's "Pinned-cart checkout, my version". Kalisa explained it was shared team work; the admin cleared her flag and her proof is now verified (Esther reviewed it). The admin removed Brian's as a copy.

Fair hiring (2026-12-08): Kigali Studio QA posted "Brand designer for a Kigali clinic network". Aline and Brian applied. The studio read both without names, declined Aline with a note, shortlisted Brian (name shown), then closed the opportunity with a note, which answered Brian too.

Talent search (2026-12-08): at /talent, Kigali Studio QA has a private shortlist "Brand designers" with Ines and Brian on it, with notes. The studio invited Ines and Aline to apply to "Junior product designer"; neither has applied yet.

Team room (2026-12-09): in "Clinic explainer video" (Esther leads, Ines on the team), the room at /projects/{id}/room has three tasks: Ines's storyboard (done), "Record the voice-over script" (nobody yet) and "Pick the music track" (Ines), plus one update from Ines. Completed projects' rooms are read-only.

Reach (2026-12-09): /reach shows each person who has looked at their work. Ines has views from Kigali Studio QA (profile and her "Festival title package" proof) and Esther (that proof), is on one shortlist and has one invitation. Esther has one profile view from Ines.

Teaching tools (2026-12-12): Esther's "Timing and spacing for motion designers" (free, Motion Design) was moved into the past in the local database for testing. Ines and Kalisa had seats and rated it 4 each (Ines shared her comment publicly). Esther sent a follow-up. Esther's teaching record now shows on her session pages.

## Community management

- Community "Kigali creative designers" (owner: Esther, ex1550) has rules set, Ines (walk1110) as moderator, and a pinned welcome post.
- Kalisa (walk1110b) was removed-and-kept-out, then let back in and rejoined. Use her to try "Remove" / "Remove and keep out" again.
- Rules: up to 3 moderators; up to 2 pinned posts; only the owner sets rules and appoints moderators; moderators can't remove the owner or another moderator.

## Hiring desk

- /hiring for ORGANIZATION, PARTNER and EXPERT accounts. Members get a 403.
- Esther (ex1550) has a real attention item: her offer to Brian on "Redesign a savings app onboarding" has had no reply since 29 Oct. Her private note on it is rated 4/5.
- Kigali Studio QA (org1550) has one hire and a private note (4/5) on that application.
- Flags: new applications after 5 days, offers after 7, shortlists after 14. Notes are visible only to the poster.

## Startup scouting (venture updates and watching)

- Venture "Soko Book" (founder Esther ex1550, cofounder Aline m11550) has one progress update, posted by Aline.
- Kigali Angels QA (partner1130) watches Soko Book; see /ventures/watching. Kigali Studio QA (org1550) watched and then stopped.
- Rules: founders post at most one update a day; Partners, Organizations and Experts can watch; the team sees a count, never names; watchers are notified of new updates and stage changes.

## Collaboration record (profile, "How they work with others")

- Brian (m21550): 2 projects finished, 2 teammates, strongest at contribution, room to grow in communication.
- Aline (m11550): 2 finished, 1 as lead. Ines (walk1110): 1 team task done, 1 project in progress.
- The on-time rate shows after 3 finished tasks with due dates; the rating trend after 3 rated projects; strengths and gaps only when a dimension is at least 0.3 from the person's own average.

## Notification settings

- /settings/notifications (also "Settings" in the notification bell). Six kinds can be switched off; Mute on a community page quietens just that community.
- Quiet notifications are still kept, already read. Payments and admin safety notices (sent with important=true) always arrive.
- Kalisa (walk1110b) has three replies from Ines on her bakery-logo post in "Kigali creative designers": one arrived while muted, one unmuted, one with Communities switched off. Her settings are back to defaults.

## Opportunity alerts

- /opportunities has an "Alerts" panel for Members and Experts: follow up to 4 fields. A new posting in a followed field notifies only followers whose verified proofs and collaboration score already meet its requirements (checked once, when it's posted; at most 200 followers per posting).
- Brian (m21550) follows Animation. Two test animation roles from org1550 were posted and closed: he was told about the one needing 0 proofs, not the one needing 5 (he has 1).

## Account security

- /settings/account (account menu → Account): sign-in details, change password (needs the current one), and "Sign out everywhere else".
- Changing the password, signing out everywhere, or an emailed reset ends every older login token: the gateway refuses tokens issued before that moment ("You were signed out"), checked within 30 seconds and at once through this gateway. The device that made the change gets a fresh token.
- Kalisa (walk1110b) and Brian (m21550) were used to test it; Kalisa's password was changed and changed back, so the usual test password still works. Old scripted tokens for both were signed out.
- Opportunity alerts now also require Members to be Professional in the role's field before telling them (Experts don't need it), matching who can apply.

## Sign-in protection

- 5 wrong passwords for one email within 15 minutes pause sign-in for that email for 15 minutes (the right password is refused too). Unknown emails are treated the same and take as long to answer, so nobody can tell which emails have accounts. The owner gets an in-app notice linking to /settings/account. A reset through the emailed link lifts the pause. Wrong current passwords on /settings/account count the same way per account.
- The gateway also allows at most 60 sign-in, sign-up and reset requests per network address in 10 minutes (generous because schools and cafés share one address).
- Both are kept in memory: restarting auth-service or the gateway clears them, which is the quick way to unblock yourself while testing.
- Before deploying behind a reverse proxy: the gateway reads the caller's address with getRemoteAddr(), which would be the proxy's. Set server.forward-headers-strategy=native only when the proxy overwrites X-Forwarded-For, otherwise callers could fake their address.
- Kalisa (walk1110b) has a "wrong password 5 times" notice from testing.

## Saved

- A Save button on opportunity, challenge, project, venture, learning session, proof and profile pages (signed-in only; not on your own profile). The private list is at /saved (account menu → Saved), grouped by kind with a filter and Remove.
- Links are built on the server from the kind and id, never taken from the browser. Up to 300 saved items each.
- Brian (m21550) has one saved opportunity, "Founding designer for a fintech startup".

## Deadline reminders

- Every hour user-service checks saved opportunities and challenges. One closing today, tomorrow or in 2 days (Kigali days; the deadline is the last open day) sends one reminder, unless the person already applied or submitted. Nothing is marked if a service can't answer, so it retries next hour.
- Run it now (local only, never routed by the gateway): `curl -X POST http://localhost:6083/internal/reminders/deadlines`
- Tested with a test role from org1550 ("Motion titles for a Kigali music video", closed afterwards): Brian was reminded, Ines (who applied) wasn't. Ines also has the usual "has closed" notice from that test role.

## Download my data

- /settings/account → "Your data" → Download my data saves gummi-data-YYYY-MM-DD.json: account, profile, proofs, Professional standing, skill evaluation, projects, collaboration record, ventures, learning, applications, alerts, hiring lists, service requests, communities, conversation list, notifications and settings, saved items, reach and payments.
- Built at the gateway (POST /api/account/export) from the same routes the app uses, always for the token's owner. Parts that don't apply to a role are left out; parts a service couldn't answer are listed under "unavailable". Never includes the password. At most 3 downloads per person per hour (in memory).
- Message texts aren't in the file, only the conversation list.

## Verified record

- /verify/{userId} (linked as "Verified record" on every profile): a public one-page record read live on each visit: Professional and Expert fields with the date earned, verified proofs, team rating, projects finished, on-time rate. "Copy link" and "Print or save as PDF"; printing always uses the light palette.
- New public route GET /api/ai/professionals/{userId}.
- Try Brian: /verify/eb10e778-8298-48de-bf66-0c9ee4730a2b. Ines's test data shows Professional since 6 Nov, before she joined on 10 Nov (set up by hand), so her record shows that oddity.
- Esther (ex1550) was made Expert by hand with no Professional evaluation, so her record lists no fields.

## Admin pulse

- Admin → Pulse (/admin?section=pulse, admin1110): weekly counts for the last 8 Kigali weeks (Monday to Sunday) of joins, proofs shared, reviews, proofs verified, new Professionals, opportunities posted, applications, offers accepted, projects started and finished. The last column is the week in progress; "change" compares the last two full weeks.
- Gateway POST /api/admin/pulse (admin token only) asks GET /internal/pulse?since= on auth, proof, ai, opportunity and project services, which return times only, never who. A service that can't answer is named above the table.
- "Offers accepted" uses the application's last update time, which for an accepted application is when it was accepted.

## Interview scheduling

- On a shortlisted applicant, the poster sees "Set up an interview": up to three times (entered in Kigali time, at least an hour ahead, within 60 days) and where (a place or a https call link). The applicant picks one on the opportunity page, or "None of these work" with an optional note; the poster can then "Offer new times". Both sides get "Add to calendar" (.ics) once a time is picked.
- Notifications on each step, in Kigali time; a reminder to both sides once, within the 24 hours before (job runs every 15 minutes).
- Routes: POST /api/opportunities/applications/{id}/interview (poster) and /interview/reply (applicant; no time = ask for others).
- Hiring desk: an "Interviews" list (booked by time, then waiting for a pick, then asking for other times). Needs-attention adds TIMES (asked for other times) and INTERVIEWED (5+ days after the interview with no decision); a booked or pending interview is no longer "stalled". Members' "Your applications" list shows "Pick an interview time" or the booked time.
- Test data: Kigali Studio QA's "Motion designer for a coffee brand launch" (0e0e36f9…) was used end to end (Ines shortlisted, interview booked, live reminder fired) and is now closed.
