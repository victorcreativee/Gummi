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
  priceUsd: number;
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
  priceUsd: number;
  deliveryDays: number;
};

export type ServiceRequestStatus = "REQUESTED" | "ACCEPTED" | "DELIVERED" | "COMPLETED" | "DECLINED" | "CANCELLED";

export type ServiceRequest = {
  id: string;
  serviceId: string;
  serviceTitle: string;
  priceUsd: number;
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

export type ProjectStatus = "LOOKING_FOR_MEMBERS" | "IN_PROGRESS" | "COMPLETED";

export type Project = {
  id: string;
  title: string;
  description?: string | null;
  neededRoles?: string | null;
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
  status: "REQUESTED" | "ACCEPTED" | "DECLINED";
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

export function getReputation(userId: string) {
  return getJson<Reputation>(`/api/projects/reputation/${userId}`, "Failed to load reputation");
}

export function createProject(data: {
  title: string;
  description: string;
  neededRoles?: string;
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
  teamSize: number;
};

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
  priceUsd: number;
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
  priceUsd: number;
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
  priceUsd: number;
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
  createdAt: string;
  updatedAt: string;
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
  return postJson<OpportunityApplication[]>(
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
  return postJson<OpportunityApplication>(
    `/api/opportunities/applications/${applicationId}/decision`,
    { status, message },
    "Failed to update the application"
  );
}

export function respondToApplication(applicationId: string, status: "ACCEPTED" | "WITHDRAWN") {
  return postJson<OpportunityApplication>(
    `/api/opportunities/applications/${applicationId}/response`,
    { status },
    "Failed to update your application"
  );
}

export function closeOpportunity(opportunityId: string) {
  return postJson<Opportunity>(`/api/opportunities/${opportunityId}/close`, {}, "Failed to close the opportunity");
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
