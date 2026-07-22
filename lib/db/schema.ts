import {
  boolean,
  integer,
  pgTable,
  primaryKey,
  text,
  timestamp,
  varchar,
} from "drizzle-orm/pg-core";

export const users = pgTable("axon_users", {
  id: varchar("id", { length: 255 }).primaryKey(),
  email: varchar("email", { length: 255 }).unique().notNull(),
  passwordHash: varchar("password_hash", { length: 255 }),
  username: varchar("username", { length: 255 }).unique().notNull(),
  firstName: varchar("first_name", { length: 255 }),
  lastName: varchar("last_name", { length: 255 }),
  roles: varchar("roles", { length: 255 }).default("USER").notNull(),
  stateOfLicensure: varchar("state_of_licensure", { length: 100 }),
  licenseNumber: varchar("license_number", { length: 100 }),
  verified: boolean("verified").default(false).notNull(),
  bio: text("bio"),
  createdAt: timestamp("created_at").defaultNow().notNull(),
  failedLoginCount: integer("failed_login_count").default(0),
  lastFailedLoginAt: timestamp("last_failed_login_at"),
  lockedUntil: timestamp("locked_until"),
  stripeCustomerId: varchar("stripe_customer_id", { length: 255 }),
  stripeSubscriptionId: varchar("stripe_subscription_id", { length: 255 }),
  stripeSubscriptionStatus: varchar("stripe_subscription_status", { length: 50 })
    .default("inactive")
    .notNull(),
  stripeTier: varchar("stripe_tier", { length: 50 }),
});

export const providers = pgTable("axon_providers", {
  npi: varchar("npi", { length: 50 }).primaryKey(),
  firstName: varchar("first_name", { length: 255 }),
  lastName: varchar("last_name", { length: 255 }),
  sex: varchar("sex", { length: 10 }),
  credential: varchar("credential", { length: 100 }),
  phoneNumber: varchar("phone_number", { length: 50 }),
  status: varchar("status", { length: 10 }),
  address: varchar("address", { length: 255 }),
  city: varchar("city", { length: 255 }),
  state: varchar("state", { length: 100 }),
  zipcode: varchar("zipcode", { length: 20 }),
});

export const cases = pgTable("axon_cases", {
  id: varchar("id", { length: 255 }).primaryKey(),
  title: varchar("title", { length: 255 }).notNull(),
  status: varchar("status", { length: 50 }).default("OPEN").notNull(),
  createdAt: timestamp("created_at").defaultNow().notNull(),
  owner: varchar("owner", { length: 255 }).notNull(), // username
});

export const caseMembers = pgTable(
  "axon_case_members",
  {
    caseId: varchar("case_id", { length: 255 }).notNull(),
    username: varchar("username", { length: 255 }).notNull(),
    role: varchar("role", { length: 50 }).default("MEMBER").notNull(),
  },
  (table) => [primaryKey({ columns: [table.caseId, table.username] })],
);

export const caseConsents = pgTable("axon_case_consents", {
  id: varchar("id", { length: 255 }).primaryKey(),
  caseId: varchar("case_id", { length: 255 }).notNull(),
  grantedBy: varchar("granted_by", { length: 255 }).notNull(), // username
  scope: varchar("scope", { length: 255 }).notNull(),
  effectiveAt: timestamp("effective_at").defaultNow().notNull(),
  revokedAt: timestamp("revoked_at"),
});

export const caseNotes = pgTable("axon_case_notes", {
  id: varchar("id", { length: 255 }).primaryKey(),
  caseId: varchar("case_id", { length: 255 }).notNull(),
  author: varchar("author", { length: 255 }).notNull(), // username
  content: text("content").notNull(),
  createdAt: timestamp("created_at").defaultNow().notNull(),
});

export const caseAttachments = pgTable("axon_case_attachments", {
  id: varchar("id", { length: 255 }).primaryKey(),
  caseId: varchar("case_id", { length: 255 }).notNull(),
  filename: varchar("filename", { length: 255 }).notNull(),
  contentType: varchar("content_type", { length: 100 }).notNull(),
  size: integer("size").notNull(),
  storageKey: varchar("storage_key", { length: 255 }).unique().notNull(),
  checksum: varchar("checksum", { length: 128 }).notNull(),
  uploadedBy: varchar("uploaded_by", { length: 255 }).notNull(), // username
  uploadedAt: timestamp("uploaded_at").defaultNow().notNull(),
});

export const caseTasks = pgTable("axon_case_tasks", {
  id: varchar("id", { length: 255 }).primaryKey(),
  caseId: varchar("case_id", { length: 255 }).notNull(),
  title: varchar("title", { length: 255 }).notNull(),
  assignee: varchar("assignee", { length: 255 }), // optional username
  status: varchar("status", { length: 50 }).default("TODO").notNull(),
  dueAt: timestamp("due_at"),
  createdAt: timestamp("created_at").defaultNow().notNull(),
});

export const auditEvents = pgTable("axon_audit_events", {
  id: varchar("id", { length: 255 }).primaryKey(),
  actor: varchar("actor", { length: 255 }), // username
  action: varchar("action", { length: 100 }).notNull(),
  objectType: varchar("object_type", { length: 100 }).notNull(),
  objectId: varchar("object_id", { length: 255 }),
  reason: varchar("reason", { length: 255 }),
  at: timestamp("at").defaultNow().notNull(),
});

export const forumThreads = pgTable("axon_forum_threads", {
  id: varchar("id", { length: 255 }).primaryKey(),
  title: varchar("title", { length: 255 }).notNull(),
  content: text("content").notNull(),
  authorUsername: varchar("author_username", { length: 255 }).notNull(),
  anonymous: boolean("anonymous").default(false).notNull(),
  topicsCsv: varchar("topics_csv", { length: 512 }).default("").notNull(),
  status: varchar("status", { length: 50 }).default("PENDING").notNull(),
  createdAt: timestamp("created_at").defaultNow().notNull(),
  updatedAt: timestamp("updated_at").defaultNow().notNull(),
});

export const forumPosts = pgTable("axon_forum_posts", {
  id: varchar("id", { length: 255 }).primaryKey(),
  threadId: varchar("thread_id", { length: 255 }).notNull(),
  content: text("content").notNull(),
  authorUsername: varchar("author_username", { length: 255 }).notNull(),
  anonymous: boolean("anonymous").default(false).notNull(),
  status: varchar("status", { length: 50 }).default("PENDING").notNull(),
  createdAt: timestamp("created_at").defaultNow().notNull(),
});

export const forumBookmarks = pgTable("axon_forum_bookmarks", {
  id: varchar("id", { length: 255 }).primaryKey(),
  username: varchar("username", { length: 255 }).notNull(),
  threadId: varchar("thread_id", { length: 255 }).notNull(),
  createdAt: timestamp("created_at").defaultNow().notNull(),
});

export const notifications = pgTable("axon_notifications", {
  id: varchar("id", { length: 255 }).primaryKey(),
  username: varchar("username", { length: 255 }).notNull(),
  caseId: varchar("case_id", { length: 255 }),
  objectType: varchar("object_type", { length: 100 }),
  objectId: varchar("object_id", { length: 255 }),
  message: text("message").notNull(),
  createdAt: timestamp("created_at").defaultNow().notNull(),
  readAt: timestamp("read_at"),
});

export const aiSessions = pgTable("axon_ai_sessions", {
  id: varchar("id", { length: 255 }).primaryKey(),
  username: varchar("username", { length: 255 }).notNull(),
  title: varchar("title", { length: 255 }).notNull(),
  createdAt: timestamp("created_at").defaultNow().notNull(),
  updatedAt: timestamp("updated_at").defaultNow().notNull(),
});

export const aiMessages = pgTable("axon_ai_messages", {
  id: varchar("id", { length: 255 }).primaryKey(),
  sessionId: varchar("session_id", { length: 255 }).notNull(),
  role: varchar("role", { length: 50 }).notNull(), // user or model
  content: text("content").notNull(),
  timestamp: timestamp("timestamp").defaultNow().notNull(),
});

export const organizations = pgTable("axon_organizations", {
  id: varchar("id", { length: 255 }).primaryKey(),
  name: varchar("name", { length: 255 }).notNull(),
  createdBy: varchar("created_by", { length: 255 }).notNull(),
  createdAt: timestamp("created_at").defaultNow().notNull(),
  joinPolicy: varchar("join_policy", { length: 50 }).default("OPEN").notNull(),
});

export const organizationMembers = pgTable(
  "axon_organization_members",
  {
    orgId: varchar("org_id", { length: 255 }).notNull(),
    username: varchar("username", { length: 255 }).notNull(),
    role: varchar("role", { length: 50 }).default("MEMBER").notNull(),
  },
  (table) => [primaryKey({ columns: [table.orgId, table.username] })],
);
