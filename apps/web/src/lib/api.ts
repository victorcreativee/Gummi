const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_BASE_URL || "http://localhost:6080";

/** Writes go through the gateway's token check; it decides who the caller is. */
function authJsonHeaders(): HeadersInit {
  const token =
    typeof window === "undefined" ? null : localStorage.getItem("gummi_token");

  return {
    "Content-Type": "application/json",
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };
}

export async function registerUser(data: {
  fullName: string;
  email: string;
  password: string;
  role: string;
}) {
  const response = await fetch(`${API_BASE_URL}/api/auth/register`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(data),
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Registration failed");
  }

  return result;
}
export async function loginUser(data: { email: string; password: string }) {
  const response = await fetch(`${API_BASE_URL}/api/auth/login`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(data),
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Login failed");
  }

  return result;
}
export async function addBuilderSkill(data: {
  userId: string;
  skillName: string;
}) {
  const response = await fetch(`${API_BASE_URL}/api/talent/skills`, {
    method: "POST",
    headers: authJsonHeaders(),
    body: JSON.stringify(data),
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to add skill");
  }

  return result;
}

export async function getBuilderSkills(userId: string) {
  const response = await fetch(`${API_BASE_URL}/api/talent/skills/${userId}`, {
    cache: "no-store",
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to load skills");
  }

  return result;
}
export async function saveUserProfile(data: {
  userId: string;
  headline: string;
  location: string;
  availability: string;
  buildingNow: string;
  story: string;
  careerCategory?: string;
  goal?: string;
  onboarded?: boolean;
}) {
  const response = await fetch(`${API_BASE_URL}/api/users/profiles`, {
    method: "POST",
    headers: authJsonHeaders(),
    body: JSON.stringify(data),
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to save profile");
  }

  return result;
}

export async function getUserProfile(userId: string) {
  const response = await fetch(`${API_BASE_URL}/api/users/profiles/${userId}`, {
    cache: "no-store",
  });

  if (response.status === 204) return null;

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to load profile");
  }

  return result;
}
export async function createProof(data: {
  userId: string;
  title: string;
  careerCategory: string;
  proofType: string;
  description: string;
  challenge?: string;
  process?: string;
  outcome?: string;
  proofLink?: string;
  mediaUrl?: string;
  toolsUsed?: string;
  challengeId?: string;
}) {
  const response = await fetch(`${API_BASE_URL}/api/proofs`, {
    method: "POST",
    headers: authJsonHeaders(),
    body: JSON.stringify(data),
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to submit proof");
  }

  return result;
}

export async function getUserProofs(userId: string) {
  const response = await fetch(`${API_BASE_URL}/api/proofs/user/${userId}`, {
    cache: "no-store",
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to load proofs");
  }

  return result;
}

export async function getProofById(proofId: string) {
  const response = await fetch(`${API_BASE_URL}/api/proofs/${proofId}`, {
    cache: "no-store",
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to load proof");
  }

  return result;
}

export type ProofReview = {
  id: string;
  proofId: string;
  reviewerId: string;
  reviewerName: string;
  reviewerRole: string;
  quality: number;
  execution: number;
  originality: number;
  strengths: string;
  suggestions?: string;
  createdAt: string;
};

export async function getProofReviews(proofId: string): Promise<ProofReview[]> {
  const response = await fetch(`${API_BASE_URL}/api/proofs/${proofId}/reviews`, {
    cache: "no-store",
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to load reviews");
  }

  return result;
}

export async function createProofReview(
  proofId: string,
  data: {
    quality: number;
    execution: number;
    originality: number;
    strengths: string;
    suggestions?: string;
  }
): Promise<ProofReview> {
  const response = await fetch(`${API_BASE_URL}/api/proofs/${proofId}/reviews`, {
    method: "POST",
    headers: authJsonHeaders(),
    body: JSON.stringify(data),
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to submit review");
  }

  return result;
}

export async function getReviewQueue(userId: string, limit = 5) {
  const response = await fetch(
    `${API_BASE_URL}/api/proofs/review-queue?userId=${encodeURIComponent(userId)}&limit=${limit}`,
    { cache: "no-store" }
  );

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to load proofs to review");
  }

  return result;
}

export type Challenge = {
  id: string;
  title: string;
  brief: string;
  deliverables: string;
  careerCategory: string;
  level: string;
  deadline?: string | null;
  creatorId: string;
  creatorName: string;
  creatorRole: string;
  submissionCount: number;
  open: boolean;
  createdAt: string;
};

export type ChallengeSubmission = {
  id: string;
  userId: string;
  ownerName?: string | null;
  title: string;
  verificationScore: number;
  reviewCount?: number;
  reviewStatus?: string;
  createdAt: string;
};

export async function getChallenges(category?: string): Promise<Challenge[]> {
  const query = category ? `?category=${encodeURIComponent(category)}` : "";
  const response = await fetch(`${API_BASE_URL}/api/challenges${query}`, {
    cache: "no-store",
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to load challenges");
  }

  return result;
}

export async function getChallenge(challengeId: string): Promise<Challenge> {
  const response = await fetch(`${API_BASE_URL}/api/challenges/${challengeId}`, {
    cache: "no-store",
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to load challenge");
  }

  return result;
}

export async function getChallengeSubmissions(challengeId: string): Promise<ChallengeSubmission[]> {
  const response = await fetch(`${API_BASE_URL}/api/challenges/${challengeId}/submissions`, {
    cache: "no-store",
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to load submissions");
  }

  return result;
}

export async function createChallenge(data: {
  title: string;
  careerCategory: string;
  level: string;
  brief: string;
  deliverables: string;
  deadline?: string;
}): Promise<Challenge> {
  const response = await fetch(`${API_BASE_URL}/api/challenges`, {
    method: "POST",
    headers: authJsonHeaders(),
    body: JSON.stringify(data),
  });

  const result = await response.json();

  if (!response.ok) {
    throw new Error(result.message || "Failed to create challenge");
  }

  return result;
}

async function getJson<T>(path: string, fallbackMessage: string): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, { cache: "no-store" });
  const result = await response.json();
  if (!response.ok) {
    throw new Error(result.message || fallbackMessage);
  }
  return result;
}

/** Some actions answer 204 with no body, which `response.json()` can't parse. */
async function readResult(response: Response, fallbackMessage: string) {
  const text = await response.text();
  const result = text ? JSON.parse(text) : null;
  if (!response.ok) {
    throw new Error(result?.message || fallbackMessage);
  }
  return result;
}

async function postJson<T>(path: string, body: unknown, fallbackMessage: string): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: "POST",
    headers: authJsonHeaders(),
    body: JSON.stringify(body),
  });
  return readResult(response, fallbackMessage);
}

export type Service = {
  id: string;
  ownerId: string;
  ownerName: string;
  career: string;
  title: string;
  summary: string;
  includes: string;
  price: number;
  currency: string;
  deliveryDays: number;
  active: boolean;
  createdAt: string;
  completedCount: number;
  rating?: number | null;
  ratingCount: number;
};

export type ServiceInput = {
  career: string;
  title: string;
  summary: string;
  includes: string;
  price: number;
  currency: string;
  deliveryDays: number;
};

export type ServiceRequestStatus = "REQUESTED" | "ACCEPTED" | "DELIVERED" | "COMPLETED" | "DECLINED" | "CANCELLED";

export type ServiceRequest = {
  id: string;
  serviceId: string;
  serviceTitle: string;
  price: number;
  currency: string;
  /** UNPAID, PAID (held by Gummi), RELEASED, or REFUNDED. */
  payment: string;
  ownerId: string;
  ownerName: string;
  clientId: string;
  clientName: string;
  brief: string;
  status: ServiceRequestStatus;
  deliveryLink?: string | null;
  rating?: number | null;
  review?: string | null;
  createdAt: string;
  updatedAt: string;
};

export type ServiceThread = {
  request: ServiceRequest;
  messages: { id: string; authorId: string; authorName: string; body: string; createdAt: string }[];
};

export type ServiceReview = { clientName: string; rating: number; review?: string | null; at: string };

export function getServices(filters: { career?: string; ownerId?: string } = {}) {
  const query = new URLSearchParams(
    Object.entries(filters).filter((entry): entry is [string, string] => Boolean(entry[1]))
  ).toString();
  return getJson<Service[]>(`/api/services${query ? `?${query}` : ""}`, "Failed to load services");
}

export function getService(serviceId: string) {
  return getJson<Service>(`/api/services/${serviceId}`, "Failed to load the service");
}

export function getServiceReviews(serviceId: string) {
  return getJson<ServiceReview[]>(`/api/services/${serviceId}/reviews`, "Failed to load reviews");
}

export function createService(data: ServiceInput) {
  return postJson<Service>("/api/services", data, "Failed to save your service");
}

export function updateService(serviceId: string, data: ServiceInput) {
  return sendJson<Service>("PUT", `/api/services/${serviceId}`, data, "Failed to save your service");
}

export function setServiceActive(serviceId: string, active: boolean) {
  return postJson<Service>(`/api/services/${serviceId}/active`, { active }, "Failed to update your service");
}

export function requestService(serviceId: string, brief: string) {
  return postJson<ServiceRequest>(`/api/services/${serviceId}/requests`, { text: brief }, "Failed to send your request");
}

export function getMyServiceRequests() {
  return postJson<{ asked: ServiceRequest[]; received: ServiceRequest[] }>(
    "/api/services/requests/mine",
    {},
    "Failed to load your requests"
  );
}

export function getServiceThread(requestId: string) {
  return postJson<ServiceThread>(`/api/services/requests/${requestId}/view`, {}, "Failed to load the request");
}

export function sendServiceMessage(requestId: string, text: string) {
  return postJson<ServiceThread>(`/api/services/requests/${requestId}/messages`, { text }, "Failed to send your message");
}

export function moveServiceRequest(requestId: string, status: ServiceRequestStatus, link?: string) {
  return postJson<ServiceThread>(`/api/services/requests/${requestId}/status`, { status, link }, "Failed to update the request");
}

export function reviewServiceRequest(requestId: string, rating: number, text?: string) {
  return postJson<ServiceThread>(`/api/services/requests/${requestId}/review`, { rating, text }, "Failed to save your review");
}

export type Conversation = {
  id: string;
  otherId: string;
  otherName: string;
  preview?: string | null;
  lastFromMe: boolean;
  lastMessageAt?: string | null;
  unread: boolean;
  blockedByMe: boolean;
  blockedMe: boolean;
  messages: { id: string; mine: boolean; body: string; at: string }[];
};

export const messages = {
  list: () => postJson<Conversation[]>("/api/messages/conversations", {}, "Failed to load your messages"),
  unread: () => postJson<{ unread: number }>("/api/messages/unread", {}, "Failed to check messages"),
  start: (toUserId: string, body: string) => postJson<Conversation>("/api/messages/start", { toUserId, body }, "Failed to send your message"),
  open: (id: string) => postJson<Conversation>(`/api/messages/conversations/${id}/view`, {}, "Failed to load the conversation"),
  send: (id: string, body: string) => postJson<Conversation>(`/api/messages/conversations/${id}/send`, { body }, "Failed to send your message"),
  block: (id: string, blocked: boolean) =>
    postJson<Conversation>(`/api/messages/conversations/${id}/block`, { blocked }, "Failed to update the conversation"),
};

export type Community = {
  id: string;
  name: string;
  description: string;
  career?: string | null;
  city?: string | null;
  open: boolean;
  ownerId: string;
  ownerName: string;
  createdAt: string;
  memberCount: number;
  postCount: number;
  rules?: string | null;
};

export type CommunityPost = {
  id: string;
  authorId: string;
  authorName: string;
  body: string;
  link?: string | null;
  at: string;
  mine: boolean;
  canRemove: boolean;
  pinned: boolean;
  canPin: boolean;
  replies: CommunityPost[];
};

export type CommunityPerson = { userId: string; name: string; since: string; moderator: boolean };
export type CommunityView = {
  community: Community;
  /** REMOVED: they were taken out and kept out. */
  myStatus?: "REQUESTED" | "ACTIVE" | "REMOVED" | null;
  owner: boolean;
  moderator: boolean;
  posts: CommunityPost[];
  requests: CommunityPerson[];
  members: CommunityPerson[];
  banned: CommunityPerson[];
  /** Last 30 days, for the owner and moderators. */
  insights?: { newMembers: number; posts: number; activePosters: number; waiting: number } | null;
};

export type CommunityInput = { name: string; description: string; career?: string; city?: string; open: boolean };

export const communities = {
  list: (career?: string) => getJson<Community[]>(`/api/communities${career ? `?career=${career}` : ""}`, "Failed to load communities"),
  publicView: (id: string) => getJson<CommunityView>(`/api/communities/${id}`, "Failed to load the community"),
  view: (id: string) => postJson<CommunityView>(`/api/communities/${id}/view`, {}, "Failed to load the community"),
  mine: () => postJson<Community[]>("/api/communities/mine", {}, "Failed to load your communities"),
  create: (data: CommunityInput) => postJson<Community>("/api/communities", data, "Failed to start the community"),
  join: (id: string) => postJson<CommunityView>(`/api/communities/${id}/join`, {}, "Failed to join"),
  leave: (id: string) => postJson<CommunityView>(`/api/communities/${id}/leave`, {}, "Failed to leave"),
  approve: (id: string, userId: string) =>
    postJson<CommunityView>(`/api/communities/${id}/requests/approve`, { userId }, "Failed to approve the request"),
  decline: (id: string, userId: string) =>
    postJson<CommunityView>(`/api/communities/${id}/requests/decline`, { userId }, "Failed to decline the request"),
  post: (id: string, body: string, link?: string, parentId?: string) =>
    postJson<CommunityView>(`/api/communities/${id}/posts`, { body, link, parentId }, "Failed to post"),
  removePost: (id: string, postId: string) =>
    postJson<CommunityView>(`/api/communities/${id}/posts/${postId}/remove`, {}, "Failed to remove the post"),
  pin: (id: string, postId: string, pinned: boolean) =>
    postJson<CommunityView>(`/api/communities/${id}/posts/${postId}/${pinned ? "pin" : "unpin"}`, {}, "Couldn't change the pin"),
  setRules: (id: string, rules: string) => postJson<CommunityView>(`/api/communities/${id}/rules`, { rules }, "Couldn't save the rules"),
  setModerator: (id: string, userId: string, moderator: boolean) =>
    postJson<CommunityView>(`/api/communities/${id}/moderators/${moderator ? "add" : "remove"}`, { userId }, "Couldn't change moderators"),
  removeMember: (id: string, userId: string, ban: boolean) =>
    postJson<CommunityView>(`/api/communities/${id}/members/remove`, { userId, ban }, "Couldn't remove them"),
  unban: (id: string, userId: string) => postJson<CommunityView>(`/api/communities/${id}/members/unban`, { userId }, "Couldn't let them back in"),
};

export type ReportTarget = "PROOF" | "SERVICE" | "PERSON" | "COMMUNITY" | "COMMUNITY_POST";
export type ReportReason = "FAKE_WORK" | "COPIED" | "ABUSE" | "SPAM" | "OTHER";

export function reportContent(data: {
  targetType: ReportTarget;
  targetId: string;
  targetOwnerId?: string;
  targetTitle: string;
  reason: ReportReason;
  note?: string;
  targetLink?: string;
}) {
  return postJson<{ success: boolean }>("/api/reports", data, "Failed to send your report");
}

export type AdminPerson = { id: string; fullName: string; role: string; joinedAt: string; suspended: boolean; admin: boolean };

export type AdminReport = {
  id: string;
  targetType: ReportTarget;
  targetId: string;
  targetOwnerId?: string | null;
  targetTitle: string;
  targetLink?: string | null;
  reason: ReportReason;
  note?: string | null;
  reporterId: string;
  reporterName: string;
  status: "OPEN" | "ACTED" | "DISMISSED";
  resolution?: string | null;
  createdAt: string;
  resolvedAt?: string | null;
};

export type EvaluatorOverview = {
  careers: {
    career: string;
    evaluated: number;
    writeUpsPassed: number;
    professionals: number;
    experts: number;
    questions: number;
    standard: string;
  }[];
  recent: {
    evaluationId: string;
    userId: string;
    career: string;
    score?: number | null;
    writeUpPassed: boolean;
    ownershipVerified: boolean;
    testPassed: boolean;
    professional: boolean;
    revoked: boolean;
    model?: string | null;
    at: string;
  }[];
};

/** A proof flagged as a possible copy, next to the earlier proof it looks like. */
export type FlaggedProof = { proof: FlaggedSide & { duplicateReason?: string | null; duplicateNote?: string | null }; original: FlaggedSide | null };

type FlaggedSide = {
  id: string;
  userId: string;
  ownerName?: string | null;
  title: string;
  description: string;
  process?: string | null;
  outcome?: string | null;
  proofLink?: string | null;
  reviewCount: number;
  removed?: boolean;
  createdAt: string;
};

export function explainProof(proofId: string, note: string) {
  return postJson<{ id: string }>(`/api/proofs/${proofId}/explain`, { note }, "Couldn't save your note");
}

export type PulseMetric = { key: string; label: string; counts: number[]; total: number; lastFullWeek: number; change: number };
export type AdminPulse = { weeks: string[]; metrics: PulseMetric[]; unavailable: string[]; generatedAt: string };

export const admin = {
  pulse: () => postJson<AdminPulse>("/api/admin/pulse", {}, "Failed to load the pulse"),
  people: () => postJson<AdminPerson[]>("/api/admin/people", {}, "Failed to load people"),
  suspend: (userId: string, suspended: boolean) =>
    postJson<AdminPerson>(`/api/admin/people/${userId}/suspended`, { suspended }, "Failed to update the account"),
  removeExpert: (userId: string) => postJson<AdminPerson>(`/api/admin/people/${userId}/remove-expert`, {}, "Failed to remove Expert status"),
  reports: () => postJson<AdminReport[]>("/api/admin/reports", {}, "Failed to load reports"),
  resolve: (reportId: string, status: "ACTED" | "DISMISSED", resolution?: string) =>
    postJson<AdminReport[]>(`/api/admin/reports/${reportId}/resolve`, { status, resolution }, "Failed to settle the report"),
  flaggedProofs: () => postJson<FlaggedProof[]>("/api/admin/proofs/flagged", {}, "Failed to load possible copies"),
  clearProofFlag: (proofId: string) =>
    postJson<{ success: boolean }>(`/api/admin/proofs/${proofId}/clear-flag`, {}, "Failed to clear the flag"),
  removeProof: (proofId: string, reason?: string) =>
    postJson<{ success: boolean }>(`/api/admin/proofs/${proofId}/remove`, { reason }, "Failed to remove the proof"),
  removeService: (serviceId: string) =>
    postJson<{ success: boolean }>(`/api/admin/services/${serviceId}/remove`, {}, "Failed to remove the service"),
  payouts: () =>
    postJson<{ payout: Payout; method: PayoutMethod | Record<string, never> }[]>("/api/admin/payouts", {}, "Failed to load payouts"),
  payoutSent: (payoutId: string, reference: string) =>
    postJson<Payout>(`/api/admin/payouts/${payoutId}/sent`, { reference }, "Failed to record the payout"),
  removeCommunityPost: (postId: string) =>
    postJson<{ success: boolean }>(`/api/admin/community-posts/${postId}/remove`, {}, "Failed to remove the post"),
  removeCommunity: (communityId: string) =>
    postJson<{ success: boolean }>(`/api/admin/communities/${communityId}/remove`, {}, "Failed to remove the community"),
  evaluator: () => postJson<EvaluatorOverview>("/api/admin/evaluator", {}, "Failed to load the evaluator"),
  revoke: (userId: string, career: string, reason?: string) =>
    postJson<{ success: boolean }>("/api/admin/professional/revoke", { userId, career, reason }, "Failed to revoke the status"),
  questions: (career: string) =>
    postJson<{ id: string; prompt: string; answers: string[]; starter: boolean }[]>("/api/admin/questions", { career }, "Failed to load questions"),
  retire: (questionId: string) => postJson<{ success: boolean }>(`/api/admin/questions/${questionId}/retire`, {}, "Failed to retire the question"),
};

export type Payment = {
  id: string;
  txRef: string;
  purpose: "SERVICE_REQUEST" | "SESSION_SEAT";
  purposeId: string;
  title: string;
  amount: number;
  currency: string;
  status: "PENDING" | "PAID" | "RELEASED" | "REFUNDED" | "FAILED";
  note?: string | null;
  createdAt: string;
  paidAt?: string | null;
};

export type Payout = {
  id: string;
  payeeId: string;
  title: string;
  amountMinor: number;
  currency: string;
  status: "OWED" | "SENT";
  reference?: string | null;
  createdAt: string;
  sentAt?: string | null;
};

export type PayoutMethod = { userId: string; network: "MTN" | "MPS"; phone: string; accountName: string };

export type MyMoney = { available: boolean; testMode: boolean; paid: Payment[]; earned: Payout[]; payoutMethod?: PayoutMethod | null };

export type PaymentResult = { status: Payment["status"]; title: string; amount: number; currency: string; back: string };

export const payments = {
  checkout: (purpose: Payment["purpose"], purposeId: string) =>
    postJson<{ link: string; txRef: string }>("/api/payments/checkout", { purpose, purposeId }, "Couldn't start the payment"),
  confirm: (txRef: string, transactionId?: string) =>
    postJson<PaymentResult>("/api/payments/confirm", { txRef, transactionId }, "Couldn't check the payment"),
  completeTest: (txRef: string) => postJson<PaymentResult>("/api/payments/test/complete", { txRef }, "Couldn't complete the test payment"),
  mine: () => postJson<MyMoney>("/api/payments/mine", {}, "Couldn't load your payments"),
  setPayoutMethod: (network: string, phone: string, accountName: string) =>
    postJson<MyMoney>("/api/payments/payout-method", { network, phone, accountName }, "Couldn't save your payout details"),
};

/** Starts a payment and sends the buyer to the checkout. */
export async function payFor(purpose: Payment["purpose"], purposeId: string) {
  const { link } = await payments.checkout(purpose, purposeId);
  window.location.assign(link);
}

export type ProjectStatus = "LOOKING_FOR_MEMBERS" | "IN_PROGRESS" | "COMPLETED";

export type Project = {
  id: string;
  title: string;
  description?: string | null;
  neededRoles?: string | null;
  /** Careers the team needs; drives who Gummi suggests. */
  careers?: string[];
  ownerId: string;
  ownerName?: string | null;
  ownerRole?: string | null;
  status: ProjectStatus;
  teamSize: number;
  memberCount: number;
  createdAt?: string | null;
  completedAt?: string | null;
};

export type ProjectMember = {
  id: string;
  projectId: string;
  userId: string;
  name?: string | null;
  userRole?: string | null;
  teamRole: string;
  note?: string | null;
  status: "REQUESTED" | "INVITED" | "ACCEPTED" | "DECLINED";
  requestedAt?: string | null;
  joinedAt?: string | null;
};

export type RatingPair = { raterId: string; rateeId: string };

export type Reputation = {
  ratingCount: number;
  projectCount: number;
  reliability: number | null;
  contribution: number | null;
  communication: number | null;
  delivery: number | null;
  overall: number | null;
};

export function getProjects(status?: ProjectStatus) {
  const query = status ? `?status=${status}` : "";
  return getJson<Project[]>(`/api/projects${query}`, "Failed to load projects");
}

export function getProject(projectId: string) {
  return getJson<Project>(`/api/projects/${projectId}`, "Failed to load project");
}

export function getProjectMembers(projectId: string) {
  return getJson<ProjectMember[]>(`/api/projects/${projectId}/members`, "Failed to load the team");
}

export function getProjectRatings(projectId: string) {
  return getJson<RatingPair[]>(`/api/projects/${projectId}/ratings`, "Failed to load ratings");
}

export function getUserProjects(userId: string) {
  return getJson<Project[]>(`/api/projects/user/${userId}`, "Failed to load projects");
}

/** How someone works with a team, from their projects and team-room tasks. Counts only. */
export type CollaborationRecord = {
  completedProjects: number;
  ledProjects: number;
  activeProjects: number;
  teammates: number;
  workedAgain: number;
  tasksDone: number;
  datedTasks: number;
  onTimeRate: number | null;
  recentRating: number | null;
  earlierRating: number | null;
  strongest: "reliability" | "contribution" | "communication" | "delivery" | null;
  weakest: "reliability" | "contribution" | "communication" | "delivery" | null;
};

export function getCollaborationRecord(userId: string) {
  return getJson<CollaborationRecord>(`/api/projects/collaboration/${userId}`, "Failed to load the collaboration record");
}

export function getReputation(userId: string) {
  return getJson<Reputation>(`/api/projects/reputation/${userId}`, "Failed to load reputation");
}

export function createProject(data: {
  title: string;
  description: string;
  neededRoles?: string;
  careers?: string[];
  teamSize: number;
  leadRole?: string;
}) {
  return postJson<Project>("/api/projects", data, "Failed to start the project");
}

export function requestToJoinProject(projectId: string, data: { teamRole: string; note?: string }) {
  return postJson<ProjectMember>(`/api/projects/${projectId}/requests`, data, "Failed to send your request");
}

export function decideJoinRequest(projectId: string, memberId: string, accept: boolean) {
  return postJson<ProjectMember>(
    `/api/projects/${projectId}/requests/${memberId}/decision`,
    { accept },
    "Failed to answer the request"
  );
}

export function setProjectStatus(projectId: string, status: ProjectStatus) {
  return postJson<Project>(`/api/projects/${projectId}/status`, { status }, "Failed to update the project");
}

export type ProjectInput = {
  title: string;
  description: string;
  neededRoles?: string;
  careers?: string[];
  teamSize: number;
};

/** Someone Gummi suggests for a team, with the plain reasons why. Only the lead sees these. */
export type TeamSuggestion = {
  userId: string;
  name: string;
  career: string;
  expert: boolean;
  score: number;
  reasons: string[];
  work: { id: string; title: string; verified: boolean }[];
};

export type TeamSuggestions = {
  careers: string[];
  /** True when the project didn't name its fields, so the lead's own were used. */
  careersGuessed: boolean;
  people: TeamSuggestion[];
  invited: ProjectMember[];
  seatsLeft: number;
};

export type TeamMatches = {
  professional: boolean;
  invites: { project: Project; invite: ProjectMember }[];
  teams: { project: Project; score: number; reasons: string[] }[];
};

export function teamSuggestions(projectId: string) {
  return postJson<TeamSuggestions>(`/api/projects/${projectId}/suggestions`, {}, "Couldn't load suggestions");
}

export function inviteToProject(projectId: string, data: { userId: string; teamRole: string; note?: string }) {
  return postJson<ProjectMember>(`/api/projects/${projectId}/invites`, data, "Couldn't send the invite");
}

export function answerProjectInvite(projectId: string, accept: boolean) {
  return postJson<ProjectMember>(`/api/projects/${projectId}/invite/answer`, { accept }, "Couldn't answer the invite");
}

/** Taking back an invite uses the same route as taking someone off the team. */
export function cancelProjectInvite(projectId: string, memberId: string) {
  return removeTeammate(projectId, memberId);
}

export function teamMatches() {
  return postJson<TeamMatches>("/api/projects/matches", {}, "Couldn't load teams for you");
}

/** Lead only, until the project is completed. */
export function updateProject(projectId: string, data: ProjectInput) {
  return sendJson<Project>("PUT", `/api/projects/${projectId}`, data, "Failed to save the project");
}

/** The signed-in person's own place on a project, or null. Includes a declined request. */
export function getMyMembership(projectId: string) {
  return postJson<ProjectMember | null>(
    `/api/projects/${projectId}/membership`,
    {},
    "Failed to load your place on this team"
  );
}

/** Withdraw a request or leave the team. */
export function leaveProject(projectId: string) {
  return postJson<null>(`/api/projects/${projectId}/leave`, {}, "Failed to leave the team");
}

export function removeTeammate(projectId: string, memberId: string) {
  return postJson<null>(
    `/api/projects/${projectId}/members/${memberId}/remove`,
    {},
    "Failed to remove this teammate"
  );
}

export function rateTeammate(
  projectId: string,
  data: {
    rateeId: string;
    reliability: number;
    contribution: number;
    communication: number;
    delivery: number;
  }
) {
  return postJson<RatingPair>(`/api/projects/${projectId}/ratings`, data, "Failed to save your rating");
}

export type LearningSession = {
  id: string;
  title: string;
  summary: string;
  format: string;
  careerCategory: string;
  startsAt: string;
  durationMinutes: number;
  capacity: number;
  price: number;
  currency: string;
  platformFeeCents: number;
  hostEarningsCents: number;
  challengeId?: string | null;
  hostId: string;
  hostName: string;
  cancelled: boolean;
  open: boolean;
  past: boolean;
  seatsTaken: number;
  createdAt: string;
};

export type Seat = {
  id: string;
  sessionId: string;
  userId: string;
  name: string;
  price: number;
  paid: boolean;
  reservedAt: string;
};

export function getLearningSessions(filters: { category?: string; hostId?: string } = {}) {
  const query = new URLSearchParams(
    Object.entries(filters).filter((entry): entry is [string, string] => Boolean(entry[1]))
  ).toString();
  return getJson<LearningSession[]>(
    `/api/learn/sessions${query ? `?${query}` : ""}`,
    "Failed to load sessions"
  );
}

export function getLearningSession(sessionId: string) {
  return getJson<LearningSession>(`/api/learn/sessions/${sessionId}`, "Failed to load the session");
}

export function getSessionSeats(sessionId: string) {
  return getJson<Seat[]>(`/api/learn/sessions/${sessionId}/seats`, "Failed to load seats");
}

export function getUserLearning(userId: string) {
  return getJson<LearningSession[]>(`/api/learn/user/${userId}`, "Failed to load your sessions");
}

export type SessionInput = {
  title: string;
  summary: string;
  format: string;
  careerCategory: string;
  startsAt: string;
  durationMinutes: number;
  capacity: number;
  price: number;
  currency: string;
  meetingLink: string;
  challengeId?: string;
};

export function createLearningSession(data: SessionInput) {
  return postJson<LearningSession>("/api/learn/sessions", data, "Failed to publish the session");
}

/** Host only, until the session starts. */
export function updateLearningSession(sessionId: string, data: SessionInput) {
  return sendJson<LearningSession>("PUT", `/api/learn/sessions/${sessionId}`, data, "Failed to save the session");
}

export function reserveSeat(sessionId: string) {
  return postJson<Seat>(`/api/learn/sessions/${sessionId}/seats`, {}, "Failed to reserve a seat");
}

export function releaseSeat(sessionId: string) {
  return postJson<{ success: boolean }>(
    `/api/learn/sessions/${sessionId}/seats/release`,
    {},
    "Failed to give up your seat"
  );
}

export function getSessionAccess(sessionId: string) {
  return postJson<{ meetingLink: string }>(
    `/api/learn/sessions/${sessionId}/access`,
    {},
    "Failed to get the meeting link"
  );
}

export function cancelLearningSession(sessionId: string) {
  return postJson<LearningSession>(`/api/learn/sessions/${sessionId}/cancel`, {}, "Failed to cancel the session");
}

export type Opportunity = {
  id: string;
  type: string;
  title: string;
  description: string;
  careerCategory: string;
  location?: string | null;
  compensation?: string | null;
  minVerifiedProofs: number;
  minCollaborationScore?: number | null;
  closesOn?: string | null;
  closed: boolean;
  open: boolean;
  posterId: string;
  posterName: string;
  posterRole: string;
  applicationCount: number;
  createdAt: string;
};

export type ApplicationStatus =
  | "APPLIED"
  | "SHORTLISTED"
  | "OFFERED"
  | "ACCEPTED"
  | "DECLINED"
  | "WITHDRAWN";

export type OpportunityApplication = {
  id: string;
  opportunityId: string;
  applicantId: string;
  applicantName: string;
  note: string;
  proofIds: string[];
  verifiedProofs: number;
  collaborationScore?: number | null;
  collaborationRatings: number;
  status: ApplicationStatus;
  offerMessage?: string | null;
  declineNote?: string | null;
  /** Times the poster offered for an interview, until one is picked. */
  interviewOptions?: string[];
  interviewWhere?: string | null;
  interviewAt?: string | null;
  /** Set (possibly empty) when the applicant asked for other times. */
  interviewAskedOther?: string | null;
  createdAt: string;
  updatedAt: string;
};

/** An application as its poster sees it: no name or profile until they shortlist the person. */
export type ReviewedApplication = Omit<OpportunityApplication, "applicantId" | "applicantName" | "proofIds"> & {
  label: string;
  revealed: boolean;
  applicantId?: string | null;
  applicantName?: string | null;
  proofs: { id?: string | null; title: string; career?: string | null; tools?: string | null; verified: boolean }[];
};

export type MyApplication = {
  application: OpportunityApplication;
  opportunityTitle: string;
  posterName: string;
  type: string;
};

export type Trust = {
  verifiedProofs: number;
  collaborationScore?: number | null;
  collaborationRatings: number;
};

export type Eligibility = { eligible: boolean; missing: string[]; trust: Trust };

export function getOpportunities(filters: { type?: string; posterId?: string } = {}) {
  const query = new URLSearchParams(
    Object.entries(filters).filter((entry): entry is [string, string] => Boolean(entry[1]))
  ).toString();
  return getJson<Opportunity[]>(`/api/opportunities${query ? `?${query}` : ""}`, "Failed to load opportunities");
}

export function getOpportunity(opportunityId: string) {
  return getJson<Opportunity>(`/api/opportunities/${opportunityId}`, "Failed to load the opportunity");
}

export function getTrust(userId: string) {
  return getJson<Trust>(`/api/opportunities/trust/${userId}`, "Failed to load trust");
}

export function getEligibility(opportunityId: string, userId: string) {
  return getJson<Eligibility>(
    `/api/opportunities/${opportunityId}/eligibility/${userId}`,
    "Failed to check eligibility"
  );
}

export type OpportunityInput = {
  type: string;
  title: string;
  description: string;
  careerCategory: string;
  location?: string;
  compensation?: string;
  minVerifiedProofs: number;
  minCollaborationScore?: number;
  closesOn?: string;
};

export function createOpportunity(data: OpportunityInput) {
  return postJson<Opportunity>("/api/opportunities", data, "Failed to post the opportunity");
}

/** Poster only, while open. The type and requirements are fixed once someone applies. */
export function updateOpportunity(opportunityId: string, data: OpportunityInput) {
  return sendJson<Opportunity>("PUT", `/api/opportunities/${opportunityId}`, data, "Failed to save the opportunity");
}

export function applyToOpportunity(opportunityId: string, data: { note: string; proofIds: string[] }) {
  return postJson<OpportunityApplication>(
    `/api/opportunities/${opportunityId}/applications`,
    data,
    "Failed to send your application"
  );
}

export function getOpportunityApplications(opportunityId: string) {
  return postJson<ReviewedApplication[]>(
    `/api/opportunities/${opportunityId}/applications/list`,
    {},
    "Failed to load applications"
  );
}

export function getMyApplications() {
  return postJson<MyApplication[]>("/api/opportunities/applications/mine", {}, "Failed to load your applications");
}

/** An offer can carry a message: how to reach the poster and what happens next. */
export function decideApplication(applicationId: string, status: ApplicationStatus, message?: string) {
  return postJson<ReviewedApplication>(
    `/api/opportunities/applications/${applicationId}/decision`,
    { status, message },
    "Failed to update the application"
  );
}

export function proposeInterview(applicationId: string, times: string[], where: string) {
  return postJson<ReviewedApplication>(
    `/api/opportunities/applications/${applicationId}/interview`,
    { times, where },
    "Could not send the interview times",
  );
}

/** Pick one of the offered times, or pass no time to ask for others. */
export function replyToInterview(applicationId: string, time: string | null, note?: string) {
  return postJson<OpportunityApplication>(
    `/api/opportunities/applications/${applicationId}/interview/reply`,
    { time, note },
    "Could not answer the interview",
  );
}

export function respondToApplication(applicationId: string, status: "ACCEPTED" | "WITHDRAWN") {
  return postJson<OpportunityApplication>(
    `/api/opportunities/applications/${applicationId}/response`,
    { status },
    "Failed to update your application"
  );
}

export function closeOpportunity(opportunityId: string, message?: string) {
  return postJson<Opportunity>(`/api/opportunities/${opportunityId}/close`, { message: message || undefined }, "Failed to close the opportunity");
}

export type PersonCard = { id: string; fullName: string; role: string; joinedAt: string };

export function getPeople() {
  return getJson<PersonCard[]>("/api/auth/people", "Failed to load people");
}

export function getPerson(userId: string) {
  return getJson<PersonCard>(`/api/auth/people/${userId}`, "Failed to load this person");
}

export function getAllSkills() {
  return getJson<{ userId: string; skillName: string }[]>("/api/talent/skills", "Failed to load skills");
}

export function getAllProfiles() {
  return getJson<{ userId: string; headline?: string | null; location?: string | null; careerCategory?: string | null }[]>(
    "/api/users/profiles",
    "Failed to load profiles"
  );
}

export function getProofStats() {
  return getJson<{ userId: string; proofCount: number; verifiedCount: number }[]>(
    "/api/proofs/stats",
    "Failed to load proof stats"
  );
}

export function getReputations() {
  return getJson<Record<string, Reputation>>("/api/projects/reputations", "Failed to load reputations");
}

export type FirstRead = {
  proofId: string;
  status: "PENDING" | "READY" | "UNAVAILABLE" | "FAILED";
  evidence?: "STRONG" | "ADEQUATE" | "THIN" | null;
  summary?: string | null;
  strengths: string[];
  gaps: string[];
  reviewerChecks: string[];
};

/** The AI first read of a proof, or null when none was requested. */
export async function getFirstRead(proofId: string): Promise<FirstRead | null> {
  const response = await fetch(`${API_BASE_URL}/api/ai/assessments/${proofId}`, { cache: "no-store" });
  if (response.status === 204) return null;
  const result = await response.json();
  if (!response.ok) {
    throw new Error(result.message || "Failed to load the first read");
  }
  return result;
}

async function sendJson<T>(method: "PUT" | "DELETE", path: string, body: unknown, fallbackMessage: string): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers: authJsonHeaders(),
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  return readResult(response, fallbackMessage);
}

export type ProofInput = {
  title: string;
  careerCategory: string;
  proofType: string;
  description: string;
  challenge?: string;
  process?: string;
  outcome?: string;
  proofLink?: string;
  toolsUsed?: string;
};

/** Owner only, until the proof's first review. */
export function updateProof(proofId: string, data: ProofInput) {
  return sendJson<{ id: string }>("PUT", `/api/proofs/${proofId}`, data, "Failed to save your changes");
}

export function deleteProof(proofId: string) {
  return sendJson<{ success: boolean }>("DELETE", `/api/proofs/${proofId}`, undefined, "Failed to delete the proof");
}

export function removeSkill(skillId: string) {
  return sendJson<{ success: boolean }>("DELETE", `/api/talent/skills/${skillId}`, undefined, "Failed to remove the skill");
}

export type AppNotification = {
  id: string;
  message: string;
  link: string;
  createdAt: string;
  readAt?: string | null;
};

export type NotificationFeed = { notifications: AppNotification[]; unread: number };

export function getNotifications() {
  return postJson<NotificationFeed>("/api/notifications/feed", {}, "Failed to load notifications");
}

/** One notification, or all of them when no ID is given. */
export type NotificationKindSetting = { kind: string; label: string; detail: string; on: boolean };
export type NotificationSettings = {
  kinds: NotificationKindSetting[];
  mutedCommunities: { communityId: string; name: string }[];
};

export const notificationSettings = {
  get: () => postJson<NotificationSettings>("/api/notifications/settings", {}, "Couldn't load your settings"),
  setKind: (kind: string, on: boolean) =>
    postJson<NotificationSettings>("/api/notifications/settings/update", { kind, on }, "Couldn't save that"),
  muteCommunity: (communityId: string, muted: boolean) =>
    postJson<NotificationSettings>("/api/notifications/settings/update", { communityId, muted }, "Couldn't save that"),
  communityMuted: (communityId: string) =>
    postJson<{ muted: boolean }>(`/api/notifications/settings/community/${communityId}`, {}, "Couldn't load"),
};

export function markNotificationsRead(notificationId?: string) {
  return postJson<NotificationFeed>("/api/notifications/read", { notificationId }, "Failed to update notifications");
}

/** Always succeeds for a well-formed email, so nobody can test who has an account. */
export function requestPasswordReset(email: string) {
  return postJson<{ success: boolean }>("/api/auth/forgot-password", { email }, "Failed to send the reset link");
}

export function resetPassword(token: string, password: string) {
  return postJson<{ success: boolean }>("/api/auth/reset-password", { token, password }, "Failed to reset your password");
}

export type SkillLevel = "CLAIMED" | "SHOWN" | "REVIEWED" | "VERIFIED" | "PROVEN";

export type SkillCheck = {
  skill: string;
  level: SkillLevel;
  verifiedProofs: number;
  reviews: number;
  bestScore?: number | null;
  proofs: { id: string; title: string; verified: boolean }[];
  nextStep?: string | null;
};

export function getSkillReport(userId: string) {
  return getJson<{ skills: SkillCheck[] }>(`/api/ai/skills/${userId}`, "Failed to load the skill check");
}

export type MySkillEvaluation = {
  available: boolean;
  status?: "PENDING" | "READY" | "FAILED" | "UNAVAILABLE" | null;
  reading?: {
    overall: string;
    skills: { skill: string; evidence: "STRONG" | "ADEQUATE" | "THIN"; finding: string; nextStep: string }[];
  } | null;
  current: boolean;
  completedAt?: string | null;
};

export type ProfessionalReading = {
  decision: "PROFESSIONAL" | "NOT_YET";
  summary: string;
  strengths: string[];
  gaps: string[];
  nextStep: string;
};

export type ProfessionalCareer = {
  career: string;
  proofs: number;
  professional: boolean;
  status?: "PENDING" | "READY" | "FAILED" | "UNAVAILABLE" | null;
  reading?: ProfessionalReading | null;
  tryAgainFrom?: string | null;
  writeUpPassed: boolean;
  work: { id: string; title: string; link: string }[];
  ownershipCode?: string | null;
  ownershipLink?: string | null;
  ownershipVerified: boolean;
  testPassed: boolean;
  testTryAgainFrom?: string | null;
};

export type SkillTest = {
  deadline: string;
  passMark: number;
  questions: { id: string; prompt: string; options: string[] }[];
};

export type ProfessionalStanding = { proofsNeeded: number; careers: ProfessionalCareer[] };

/** Public: the careers someone has passed the evaluator in. */
export function getProfessionalCareers(userId: string) {
  return getJson<string[]>(`/api/ai/professional/${userId}`, "Failed to load Professional status");
}

export function startOwnershipCheck(career: string, proofId: string) {
  return postJson<ProfessionalStanding>("/api/ai/professional/ownership/start", { career, proofId }, "Failed to get your code");
}

export function checkOwnership(career: string) {
  return postJson<ProfessionalStanding>("/api/ai/professional/ownership/check", { career }, "Failed to check your work");
}

export function startSkillTest(career: string) {
  return postJson<SkillTest>("/api/ai/professional/test/start", { career }, "Failed to start the test");
}

export function submitSkillTest(career: string, answers: Record<string, number>) {
  return postJson<ProfessionalStanding>("/api/ai/professional/test/submit", { career, answers }, "Failed to send your answers");
}

export type ExpertPath = {
  careers: {
    career: string;
    ready: boolean;
    requirements: { label: string; have: string; met: boolean }[];
  }[];
};

export function getExpertPath() {
  return postJson<ExpertPath>("/api/ai/expert/path", {}, "Failed to load the path to Expert");
}

export function claimExpert(career: string) {
  return postJson<{ token: string; role: string }>("/api/ai/expert/claim", { career }, "Could not make you an Expert");
}

export function getProfessionalStanding() {
  return postJson<ProfessionalStanding>("/api/ai/professional/mine", {}, "Failed to load your evaluations");
}

export function requestProfessionalEvaluation(career: string) {
  return postJson<ProfessionalStanding>("/api/ai/professional/evaluation", { career }, "Failed to start your evaluation");
}

export type TrainingWork = {
  title: string;
  description?: string;
  challenge?: string;
  process?: string;
  outcome?: string;
  toolsUsed?: string;
  proofLink?: string;
};

export type TrainingView = {
  career: string;
  labels: number;
  professionalLabels: number;
  notYetLabels: number;
  labelsNeeded: number;
  eachKindNeeded: number;
  readyToTrain: boolean;
  model?: { version: number; examples: number; accuracy: number; trainedAt: string } | null;
  message?: string | null;
  items: { evaluationId: string; work: TrainingWork[] }[];
  questions: { id: string; prompt: string; answers: string[]; starter: boolean }[];
};

export function getTrainingView() {
  return postJson<TrainingView>("/api/ai/training/view", {}, "Failed to load training");
}

export function labelEvaluation(data: { evaluationId: string; decision: "PROFESSIONAL" | "NOT_YET"; note?: string }) {
  return postJson<TrainingView>("/api/ai/training/label", data, "Failed to save your decision");
}

export function addSkillQuestion(prompt: string, answers: string[]) {
  return postJson<TrainingView>("/api/ai/training/questions", { prompt, answers }, "Failed to add the question");
}

export function retireSkillQuestion(questionId: string) {
  return postJson<TrainingView>("/api/ai/training/questions/retire", { questionId }, "Failed to retire the question");
}

export function trainEvaluator() {
  return postJson<TrainingView>("/api/ai/training/train", {}, "Failed to train the evaluator");
}

export function getMySkillEvaluation() {
  return postJson<MySkillEvaluation>("/api/ai/skills/evaluation/mine", {}, "Failed to load your evaluation");
}

export function requestSkillEvaluation() {
  return postJson<MySkillEvaluation>("/api/ai/skills/evaluation", {}, "Failed to start your evaluation");
}

export type ExploreProof = {
  id: string;
  userId: string;
  ownerName?: string | null;
  title: string;
  careerCategory: string;
  description: string;
  toolsUsed?: string | null;
  reviewStatus?: string | null;
  reviewCount?: number | null;
  verificationScore?: number | null;
};

/** Public work for Explore: verified first, then most reviewed, then newest. */
export function getExploreProofs(limit = 24) {
  return getJson<ExploreProof[]>(`/api/proofs/explore?limit=${limit}`, "Failed to load work");
}

// ---- Learning paths ----

export type StepKind = "CHALLENGE" | "SESSION" | "PROOF" | "PROFESSIONAL";

export type LearningPath = {
  id: string;
  title: string;
  summary: string;
  career: string;
  creatorId: string;
  creatorName?: string | null;
  published: boolean;
  createdAt: string;
  updatedAt?: string | null;
  stepCount: number;
  followerCount: number;
};

export type PathStep = {
  id: string;
  pathId: string;
  position: number;
  kind: StepKind;
  title: string;
  detail?: string | null;
  challengeId?: string | null;
  format?: string | null;
};

export type PathView = { path: LearningPath; steps: PathStep[] };

export type StepProgress = { step: PathStep; done: boolean; evidence?: string | null; link?: string | null };

export type PathProgress = {
  path: LearningPath;
  following: boolean;
  steps: StepProgress[];
  done: number;
  nextStepId?: string | null;
};

export type MyPaths = {
  following: { path: LearningPath; done: number; total: number; next?: PathStep | null }[];
  suggested: LearningPath[];
  created: LearningPath[];
};

export type PathInput = {
  title: string;
  summary: string;
  career: string;
  steps: {
    id?: string;
    kind: StepKind;
    title: string;
    detail?: string;
    challengeId?: string;
    format?: string;
  }[];
};

export function getPaths(career?: string) {
  return getJson<LearningPath[]>(`/api/learn/paths${career ? `?career=${encodeURIComponent(career)}` : ""}`, "Failed to load paths");
}

export function getPath(pathId: string) {
  return getJson<PathView>(`/api/learn/paths/${pathId}`, "Failed to load the path");
}

export const paths = {
  mine: (career?: string | null) => postJson<MyPaths>("/api/learn/paths/mine", { career: career ?? undefined }, "Couldn't load your paths"),
  progress: (pathId: string) => postJson<PathProgress>(`/api/learn/paths/${pathId}/progress`, {}, "Couldn't load your progress"),
  follow: (pathId: string) => postJson<PathProgress>(`/api/learn/paths/${pathId}/follow`, {}, "Couldn't follow the path"),
  unfollow: (pathId: string) => postJson<null>(`/api/learn/paths/${pathId}/unfollow`, {}, "Couldn't stop following"),
  linkProof: (pathId: string, stepId: string, proofId: string) =>
    postJson<PathProgress>(`/api/learn/paths/${pathId}/steps/${stepId}/proof`, { proofId }, "Couldn't link the proof"),
  create: (data: PathInput) => postJson<PathView>("/api/learn/paths", data, "Couldn't save the path"),
  update: (pathId: string, data: PathInput) => sendJson<PathView>("PUT", `/api/learn/paths/${pathId}`, data, "Couldn't save the path"),
  publish: (pathId: string, publish: boolean) =>
    postJson<LearningPath>(`/api/learn/paths/${pathId}/publish`, { publish }, "Couldn't change the path"),
};

// ---- Mentoring ----

export type MentorOffer = {
  id: string;
  mentorId: string;
  mentorName?: string | null;
  mentorRole?: string | null;
  career: string;
  about: string;
  spots: number;
  open: boolean;
  createdAt: string;
  updatedAt?: string | null;
};

export type MentorCard = { offer: MentorOffer; spotsLeft: number; mentored: number; helped: number };

export type MentorView = {
  card: MentorCard;
  wentOnToProfessional: number;
  thanks: { menteeName: string; thanks: string; endedAt: string }[];
};

export type MentorshipStatus = "ASKED" | "ACTIVE" | "DECLINED" | "ENDED";

export type Mentorship = {
  id: string;
  offerId: string;
  mentorId: string;
  mentorName?: string | null;
  menteeId: string;
  menteeName?: string | null;
  career: string;
  goal: string;
  proofId?: string | null;
  status: MentorshipStatus;
  askedAt: string;
  startedAt?: string | null;
  endedAt?: string | null;
  endedBy?: string | null;
  helpful?: boolean | null;
  thanks?: string | null;
  thanksPublic: boolean;
};

export type MentorshipLine = { mentorship: Mentorship; checkIns: number; lastCheckIn?: string | null };

export type MyMentoring = {
  asMentee: MentorshipLine[];
  asMentor: MentorshipLine[];
  offers: MentorCard[];
  canMentorIn: string[];
};

export type MentorCheckIn = { id: string; mentorshipId: string; authorId: string; authorName?: string | null; note: string; createdAt: string };

export type MentorshipDetail = {
  mentorship: Mentorship;
  mentor: boolean;
  checkIns: MentorCheckIn[];
  menteeWork: { id: string; title: string; verified: boolean; createdAt?: string | null; sinceStart: boolean }[];
  offer?: MentorOffer | null;
};

export type MentorOfferInput = { career: string; about: string; spots: number; open: boolean };

export function getMentors(career?: string) {
  return getJson<MentorCard[]>(`/api/learn/mentors${career ? `?career=${encodeURIComponent(career)}` : ""}`, "Failed to load mentors");
}

export function getMentor(offerId: string) {
  return getJson<MentorView>(`/api/learn/mentors/${offerId}`, "Failed to load the mentor");
}

export const mentoring = {
  mine: () => postJson<MyMentoring>("/api/learn/mentoring/mine", {}, "Couldn't load your mentoring"),
  detail: (id: string) => postJson<MentorshipDetail>(`/api/learn/mentoring/${id}`, {}, "Couldn't load the mentorship"),
  saveOffer: (data: MentorOfferInput) => postJson<MentorCard>("/api/learn/mentors", data, "Couldn't save your offer"),
  ask: (offerId: string, goal: string, proofId?: string) =>
    postJson<Mentorship>(`/api/learn/mentors/${offerId}/ask`, { goal, proofId: proofId || undefined }, "Couldn't send your ask"),
  answer: (id: string, accept: boolean) => postJson<Mentorship>(`/api/learn/mentoring/${id}/answer`, { accept }, "Couldn't answer"),
  withdraw: (id: string) => postJson<null>(`/api/learn/mentoring/${id}/withdraw`, {}, "Couldn't take it back"),
  checkIn: (id: string, note: string) => postJson<MentorCheckIn>(`/api/learn/mentoring/${id}/checkins`, { note }, "Couldn't save the check-in"),
  end: (id: string, feedback?: { helpful: boolean; thanks?: string; thanksPublic: boolean }) =>
    postJson<Mentorship>(`/api/learn/mentoring/${id}/end`, feedback ?? {}, "Couldn't end the mentorship"),
};

// ---- Ventures ----

export type VentureStage = "PROTOTYPE" | "LAUNCHED" | "GROWING";
export type InterestKind = "FUNDING" | "MENTORING" | "PARTNERSHIP" | "HIRING_THEM";

export type Venture = {
  id: string;
  projectId: string;
  founderId: string;
  founderName?: string | null;
  name: string;
  tagline: string;
  story: string;
  careers: string[];
  stage: VentureStage;
  website?: string | null;
  lookingFor?: string | null;
  seekingFunding: boolean;
  fundingAmount?: number | null;
  fundingCurrency?: string | null;
  fundingUse?: string | null;
  createdAt: string;
  updatedAt?: string | null;
};

export type VentureFounder = {
  id: string;
  ventureId: string;
  userId: string;
  name?: string | null;
  role: string;
  status: "INVITED" | "ACCEPTED";
  joinedAt?: string | null;
};

export type VentureInterest = {
  id: string;
  ventureId: string;
  fromId: string;
  fromName?: string | null;
  fromRole?: string | null;
  kind: InterestKind;
  note: string;
  sentAt: string;
};

export type VentureCard = {
  venture: Venture;
  founders: VentureFounder[];
  projectTitle?: string | null;
  teamRating?: number | null;
  ratingCount: number;
  completedProjects: number;
  signals: string[];
};

export type VenturePrivate = {
  founder: boolean;
  mine?: VentureFounder | null;
  myInterest?: VentureInterest | null;
  invited: VentureFounder[];
  interest: VentureInterest[];
  invitable: ProjectMember[];
};

export type VentureInput = {
  projectId?: string;
  name: string;
  tagline: string;
  story: string;
  careers: string[];
  stage: VentureStage;
  website?: string;
  lookingFor?: string;
  seekingFunding: boolean;
  fundingAmount?: number;
  fundingCurrency?: string;
  fundingUse?: string;
};

export function getVentures(filters: { career?: string; funding?: boolean; sort?: string } = {}) {
  const query = new URLSearchParams();
  if (filters.career) query.set("career", filters.career);
  if (filters.funding) query.set("funding", "true");
  if (filters.sort) query.set("sort", filters.sort);
  const text = query.toString();
  return getJson<VentureCard[]>(`/api/ventures${text ? `?${text}` : ""}`, "Failed to load ventures");
}

export function getVenture(ventureId: string) {
  return getJson<VentureCard>(`/api/ventures/${ventureId}`, "Failed to load the venture");
}

export const ventures = {
  launch: (data: VentureInput) => postJson<VentureCard>("/api/ventures", data, "Couldn't launch the venture"),
  update: (ventureId: string, data: VentureInput) => sendJson<VentureCard>("PUT", `/api/ventures/${ventureId}`, data, "Couldn't save the venture"),
  launchable: () => postJson<Project[]>("/api/ventures/launchable", {}, "Couldn't load your projects"),
  mine: () => postJson<VentureCard[]>("/api/ventures/mine", {}, "Couldn't load your ventures"),
  private: (ventureId: string) => postJson<VenturePrivate>(`/api/ventures/${ventureId}/private`, {}, "Couldn't load the venture"),
  invite: (ventureId: string, userId: string, role: string) =>
    postJson<VentureFounder>(`/api/ventures/${ventureId}/founders/invite`, { userId, role }, "Couldn't send the invite"),
  answer: (ventureId: string, accept: boolean) =>
    postJson<VentureFounder>(`/api/ventures/${ventureId}/founders/answer`, { accept }, "Couldn't answer the invite"),
  remove: (ventureId: string, userId: string) =>
    postJson<null>(`/api/ventures/${ventureId}/founders/${userId}/remove`, {}, "Couldn't change the team"),
  interest: (ventureId: string, kind: InterestKind, note: string) =>
    postJson<VentureInterest>(`/api/ventures/${ventureId}/interest`, { kind, note }, "Couldn't send your note"),
};

// ---- Startup scouting: venture progress updates and watching ----

export type VentureUpdate = {
  id: string;
  ventureId: string;
  authorId: string;
  authorName: string;
  headline: string;
  body: string;
  stage: VentureStage;
  postedAt: string;
};
/** watchers: how many people watch, shown to the venture's team only (null for everyone else). */
export type WatchStatus = { watching: boolean; canWatch: boolean; watchers?: number | null };
export type WatchedVenture = {
  ventureId: string;
  name: string;
  tagline: string;
  stage: VentureStage;
  seekingFunding: boolean;
  since: string;
  latestHeadline?: string | null;
  latestAt?: string | null;
  newUpdates: number;
};

export const scout = {
  updates: (ventureId: string) => getJson<VentureUpdate[]>(`/api/ventures/${ventureId}/updates`, "Couldn't load updates"),
  post: (ventureId: string, headline: string, body: string) =>
    postJson<VentureUpdate>(`/api/ventures/${ventureId}/updates`, { headline, body }, "Couldn't post the update"),
  remove: (ventureId: string, updateId: string) =>
    postJson<null>(`/api/ventures/${ventureId}/updates/${updateId}/remove`, {}, "Couldn't remove the update"),
  status: (ventureId: string) => postJson<WatchStatus>(`/api/ventures/${ventureId}/watch/status`, {}, "Couldn't load"),
  watch: (ventureId: string, watching: boolean) =>
    postJson<WatchStatus>(`/api/ventures/${ventureId}/watch`, { watching }, "Couldn't change watching"),
  watching: () => postJson<WatchedVenture[]>("/api/ventures/watching", {}, "Couldn't load the ventures you watch"),
};

// ---- Talent search: shortlists and invitations (Organizations, Partners and Experts) ----

/** One Professional field someone holds. Public, as every profile already shows it. */
export type ProfessionalField = { userId: string; career: string; expert: boolean; professionalAt?: string | null };

export function getProfessionals() {
  return getJson<ProfessionalField[]>("/api/ai/professionals", "Couldn't load Professional fields");
}

export type TalentPick = { userId: string; name: string; note?: string | null; addedAt: string };
export type TalentList = { id: string; name: string; createdAt: string; picks: TalentPick[] };
export type TalentInvite = { opportunityId: string; opportunityTitle: string; userId: string; sentAt: string; applied: boolean };
export type MyTalent = { lists: TalentList[]; invites: TalentInvite[]; invitesLeftToday: number };

export const hiring = {
  mine: () => postJson<MyTalent>("/api/hiring/mine", {}, "Couldn't load your shortlists"),
  createList: (name: string) => postJson<TalentList>("/api/hiring/lists", { name }, "Couldn't make the list"),
  removeList: (listId: string) => postJson<null>(`/api/hiring/lists/${listId}/remove`, {}, "Couldn't remove the list"),
  savePick: (listId: string, userId: string, name: string, note?: string) =>
    postJson<TalentPick>(`/api/hiring/lists/${listId}/picks`, { userId, name, note: note || undefined }, "Couldn't save them"),
  removePick: (listId: string, userId: string) =>
    postJson<null>(`/api/hiring/lists/${listId}/picks/remove`, { userId }, "Couldn't take them off"),
  invite: (opportunityId: string, userId: string) =>
    postJson<unknown>("/api/hiring/invites", { opportunityId, userId }, "Couldn't send the invitation"),
};

// ---- Hiring desk: every role on one page, plus private notes on applicants ----

export type ApplicantNote = { applicationId: string; rating?: number | null; note?: string | null; updatedAt: string };
export type HiringDesk = {
  totals: { openRoles: number; activeCandidates: number; waitingOnYou: number; hires: number };
  roles: {
    id: string;
    title: string;
    type: string;
    closed: boolean;
    createdAt: string;
    stages: Record<ApplicationStatus, number>;
    invitesSent: number;
    invitesApplied: number;
  }[];
  /**
   * NEW: no first decision yet. OFFER: no reply to your offer. STALLED: shortlisted and not moved.
   * TIMES: asked you for other interview times. INTERVIEWED: interviewed, no decision since.
   */
  attention: {
    applicationId: string;
    opportunityId: string;
    opportunityTitle: string;
    label: string;
    status: ApplicationStatus;
    reason: "NEW" | "OFFER" | "STALLED" | "TIMES" | "INTERVIEWED";
    days: number;
    rating?: number | null;
  }[];
  /** Interviews being set up: BOOKED (at is set), WAITING (times sent, no pick), ASKED (wants other times). */
  interviews: {
    applicationId: string;
    opportunityId: string;
    opportunityTitle: string;
    name: string;
    state: "BOOKED" | "WAITING" | "ASKED";
    at?: string | null;
    where?: string | null;
    note?: string | null;
  }[];
};

export const hiringDesk = {
  get: () => postJson<HiringDesk>("/api/hiring/desk", {}, "Couldn't load your hiring desk"),
  notes: (opportunityId: string) =>
    postJson<Record<string, ApplicantNote>>(`/api/hiring/opportunities/${opportunityId}/notes`, {}, "Couldn't load your notes"),
  saveNote: (applicationId: string, rating: number | null, note: string) =>
    postJson<ApplicantNote>(`/api/hiring/applications/${applicationId}/note`, { rating, note }, "Couldn't save the note"),
};

// ---- Team room: a project's private tasks and updates ----

export type TaskStatus = "TODO" | "DOING" | "DONE";
export type ProjectTask = {
  id: string;
  projectId: string;
  title: string;
  detail?: string | null;
  status: TaskStatus;
  assigneeId?: string | null;
  assigneeName?: string | null;
  dueOn?: string | null;
  createdById: string;
  createdByName: string;
  createdAt: string;
  doneById?: string | null;
  doneAt?: string | null;
};
export type ProjectUpdate = { id: string; authorId: string; authorName: string; body: string; createdAt: string };
export type RoomTeammate = { userId: string; name: string; teamRole: string; lead: boolean; open: number; done: number };
export type TeamRoom = {
  projectId: string;
  title: string;
  status: string;
  open: boolean;
  lead: boolean;
  team: RoomTeammate[];
  tasks: ProjectTask[];
  updates: ProjectUpdate[];
};
export type TaskInput = { title: string; detail?: string; assigneeId?: string | null; dueOn?: string | null };

export const teamRoom = {
  view: (projectId: string) => postJson<TeamRoom>(`/api/projects/${projectId}/room`, {}, "Couldn't open the team room"),
  addTask: (projectId: string, task: TaskInput) =>
    postJson<ProjectTask>(`/api/projects/${projectId}/room/tasks`, task, "Couldn't add the task"),
  editTask: (projectId: string, taskId: string, task: TaskInput) =>
    postJson<ProjectTask>(`/api/projects/${projectId}/room/tasks/${taskId}`, task, "Couldn't save the task"),
  moveTask: (projectId: string, taskId: string, status: TaskStatus) =>
    postJson<ProjectTask>(`/api/projects/${projectId}/room/tasks/${taskId}/move`, { status }, "Couldn't move the task"),
  removeTask: (projectId: string, taskId: string) =>
    postJson<null>(`/api/projects/${projectId}/room/tasks/${taskId}/remove`, {}, "Couldn't remove the task"),
  post: (projectId: string, body: string) =>
    postJson<ProjectUpdate>(`/api/projects/${projectId}/room/updates`, { body }, "Couldn't post the update"),
  removeUpdate: (projectId: string, updateId: string) =>
    postJson<null>(`/api/projects/${projectId}/room/updates/${updateId}/remove`, {}, "Couldn't remove the update"),
};

// ---- Reach: who looks at someone's work. Counts of signed-in people, never names ----

export type Reach = {
  profileViewers: number;
  profileViewersBefore: number;
  proofViews: number;
  proofViewsBefore: number;
  viewersByRole: Record<string, number>;
  weeks: { start: string; viewers: number }[];
  topProofs: { proofId: string; views: number }[];
  hiring: { shortlistedBy: number; invites: number; appliedAfterInvite: number } | null;
};

/** Fire and forget: a view that fails to record changes nothing for the viewer. */
export function recordView(kind: "PROFILE" | "PROOF", objectId: string) {
  return postJson<null>("/api/reach/views", { kind, objectId }, "").catch(() => null);
}

export function getMyReach() {
  return postJson<Reach>("/api/reach/mine", {}, "Couldn't load your reach");
}

// ---- After a session: ratings, the host's follow-up, and the public teaching record ----

export type AfterSession = {
  host: boolean;
  ended: boolean;
  canRate: boolean;
  canFollowUp: boolean;
  note: { body: string; sentAt: string; editedAt?: string | null } | null;
  mine: { rating: number; comment?: string | null; shared: boolean } | null;
  average: number | null;
  feedback: { rating: number; comment?: string | null; createdAt: string }[];
};

export type TeachingRecord = {
  hostId: string;
  sessionsTaught: number;
  peopleTaught: number;
  average: number | null;
  ratingCount: number;
  comments: { firstName: string; rating: number; comment: string; sessionTitle: string; createdAt: string }[];
};

export const afterSession = {
  view: (sessionId: string) => postJson<AfterSession>(`/api/learn/sessions/${sessionId}/after`, {}, "Couldn't load this"),
  rate: (sessionId: string, rating: number, comment: string, shared: boolean) =>
    postJson<AfterSession>(`/api/learn/sessions/${sessionId}/feedback`, { rating, comment: comment || undefined, shared }, "Couldn't save your rating"),
  followUp: (sessionId: string, body: string) =>
    postJson<AfterSession>(`/api/learn/sessions/${sessionId}/follow-up`, { body }, "Couldn't send the follow-up"),
};

export function getTeachingRecord(hostId: string) {
  return getJson<TeachingRecord>(`/api/learn/hosts/${hostId}/record`, "Couldn't load the teaching record");
}

// ---- Opportunity alerts: hear about new roles you already qualify for ----

export type OpportunityAlerts = { canFollow: boolean; careers: string[]; maxCareers: number };

export const opportunityAlerts = {
  get: () => postJson<OpportunityAlerts>("/api/opportunities/alerts", {}, "Couldn't load your alerts"),
  set: (careers: string[]) =>
    postJson<OpportunityAlerts>("/api/opportunities/alerts/update", { careers }, "Couldn't save your alerts"),
};

// ---- Account: your own sign-in and sessions ----

export type AccountView = {
  fullName: string;
  email: string;
  role: string;
  joinedAt: string;
  passwordChangedAt?: string | null;
  signedOutEverywhereAt?: string | null;
};
export type FreshSession = { userId: string; fullName: string; email: string; role: string; token: string; admin: boolean };

export const account = {
  get: () => postJson<AccountView>("/api/account", {}, "Couldn't load your account"),
  changePassword: (currentPassword: string, newPassword: string) =>
    postJson<FreshSession>("/api/account/password", { currentPassword, newPassword }, "Couldn't change your password"),
  signOutEverywhere: () =>
    postJson<FreshSession>("/api/account/sign-out-everywhere", {}, "Couldn't sign out your other sessions"),
};

/** Keep this device signed in with the token the server just issued. */
export function keepSession(session: FreshSession) {
  localStorage.setItem("gummi_token", session.token);
  localStorage.setItem("gummi_user", JSON.stringify(session));
}

// ---- Saved: a private list of things to come back to ----

export type SavedKind = "OPPORTUNITY" | "CHALLENGE" | "PROJECT" | "VENTURE" | "SESSION" | "PROOF" | "PERSON";
export type SavedItem = { id: string; kind: SavedKind; targetId: string; title: string; link: string; savedAt: string };

export const saved = {
  mine: () => postJson<SavedItem[]>("/api/saved", {}, "Couldn't load your saved list"),
  status: (kind: SavedKind, targetId: string) =>
    postJson<{ saved: boolean }>("/api/saved/status", { kind, targetId }, "Couldn't check this"),
  save: (kind: SavedKind, targetId: string, title: string) =>
    postJson<{ saved: boolean }>("/api/saved/save", { kind, targetId, title }, "Couldn't save this"),
  remove: (kind: SavedKind, targetId: string) =>
    postJson<{ saved: boolean }>("/api/saved/remove", { kind, targetId }, "Couldn't remove this"),
};

/** Everything GUMMI keeps about the signed-in person, as one JSON object. */
export const exportMyData = () => postJson<Record<string, unknown>>("/api/account/export", {}, "Couldn't prepare your data");

/** One person's Professional fields with when each was earned, and whether they're an Expert in it. */
export type ProfessionalStandingLine = { userId: string; career: string; expert: boolean; professionalAt?: string | null };

export function getProfessionalRecord(userId: string) {
  return getJson<ProfessionalStandingLine[]>(`/api/ai/professionals/${userId}`, "Failed to load Professional status");
}
