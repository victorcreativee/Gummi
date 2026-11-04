// The landing page's moving parts: theme switch, the sample activity graph, and the waitlist form.

// Theme: follows the system until the visitor picks one, then remembers it.
const root = document.documentElement;
const darkQuery = window.matchMedia("(prefers-color-scheme: dark)");
const isDark = () => root.dataset.theme === "dark" || (!root.dataset.theme && darkQuery.matches);
const toggle = document.getElementById("theme-toggle");

function labelToggle() {
  toggle.setAttribute("aria-label", isDark() ? "Switch to light mode" : "Switch to dark mode");
}
toggle.addEventListener("click", () => {
  const next = isDark() ? "light" : "dark";
  root.dataset.theme = next;
  try {
    localStorage.setItem("gummi-theme", next);
  } catch {
    // Private windows can block storage; the switch still works for this visit.
  }
  labelToggle();
});
darkQuery.addEventListener("change", labelToggle);
labelToggle();

document.getElementById("year").textContent = new Date().getFullYear();

// Deterministic sample pattern for the preview graph (same as the web app's home page).
const graph = document.getElementById("graph");
for (let w = 0; w < 22; w++) {
  const column = document.createElement("div");
  column.className = "graph-col";
  for (let d = 0; d < 7; d++) {
    const i = w * 7 + d;
    const v = (i * 37 + (i % 7) * 11) % 17;
    const level = v > 13 ? 3 : v > 10 ? 2 : v > 6 ? 1 : 0;
    const cell = document.createElement("span");
    cell.style.backgroundColor = `var(--graph-${level})`;
    column.appendChild(cell);
  }
  graph.appendChild(column);
}

const form = document.getElementById("waitlist");
const message = document.getElementById("message");
const submit = document.getElementById("submit");
const roleSelect = document.getElementById("role");
const skillLabel = document.getElementById("skill-label");
const skillInput = document.getElementById("skill");
const EMAIL = /^[^@\s]+@[^@\s]+\.[^@\s]+$/;

// The last field asks what fits the role.
const SKILL_PROMPTS = {
  MEMBER: ["What you do", "UI design, backend development, video editing…"],
  EXPERT: ["Your expertise", "Product design, 8 years at a fintech…"],
  ORGANIZATION: ["Organization name", "Your company, startup or NGO"],
  PARTNER: ["Organization name", "Your school, hub or program"],
  INVESTOR: ["Fund or organization", "Your fund, angel network or firm"],
};
function updateSkillPrompt() {
  const [label, placeholder] = SKILL_PROMPTS[roleSelect.value] || SKILL_PROMPTS.MEMBER;
  skillLabel.innerHTML = `${label} <span class="muted">(optional)</span>`;
  skillInput.placeholder = placeholder;
}
roleSelect.addEventListener("change", updateSkillPrompt);

// "Get in touch" in the investor section opens the form with Investor chosen.
document.querySelectorAll("[data-role]").forEach((link) => {
  link.addEventListener("click", () => {
    roleSelect.value = link.dataset.role;
    updateSkillPrompt();
    setTimeout(() => document.getElementById("name").focus({ preventScroll: true }), 400);
  });
});

function showError(text) {
  message.textContent = text;
  message.hidden = false;
}

// Firebase is loaded only when someone signs up, so the page itself stays light.
let firestore;
async function db() {
  if (firestore) return firestore;
  const [{ initializeApp }, store, config] = await Promise.all([
    import("https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js"),
    import("https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js"),
    // Firebase Hosting serves the project's web config here, so no keys live in this file.
    fetch("/__/firebase/init.json").then((r) => {
      if (!r.ok) throw new Error("config");
      return r.json();
    }),
  ]);
  firestore = { store, db: store.getFirestore(initializeApp(config)) };
  return firestore;
}

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  message.hidden = true;

  const data = Object.fromEntries(new FormData(form));
  const name = data.name.trim();
  const email = data.email.trim().toLowerCase();
  const country = data.country.trim();
  const skill = data.skill.trim();

  if (!name) return showError("Please add your name.");
  if (!EMAIL.test(email)) return showError("Please check your email address.");

  submit.disabled = true;
  submit.textContent = "Joining…";
  try {
    const { store, db: firestoreDb } = await db();
    const entry = { name, email, role: data.role, createdAt: store.serverTimestamp() };
    if (country) entry.country = country;
    if (skill) entry.skill = skill;
    // One entry per email: the rules only allow creating, so a repeat is refused.
    await store.setDoc(store.doc(firestoreDb, "waitlist", email), entry);

    form.hidden = true;
    document.getElementById("thanks-email").textContent = email;
    document.getElementById("thanks").hidden = false;
  } catch (error) {
    showError(
      error?.code === "permission-denied"
        ? "This email is already on the waitlist. We'll be in touch."
        : "We couldn't save that just now. Please check your connection and try again."
    );
    submit.disabled = false;
    submit.textContent = "Join the waitlist";
  }
});
