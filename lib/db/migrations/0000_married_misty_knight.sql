CREATE TABLE "axon_ai_messages" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"session_id" varchar(255) NOT NULL,
	"role" varchar(50) NOT NULL,
	"content" text NOT NULL,
	"timestamp" timestamp DEFAULT now() NOT NULL
);
--> statement-breakpoint
CREATE TABLE "axon_ai_sessions" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"username" varchar(255) NOT NULL,
	"title" varchar(255) NOT NULL,
	"created_at" timestamp DEFAULT now() NOT NULL,
	"updated_at" timestamp DEFAULT now() NOT NULL
);
--> statement-breakpoint
CREATE TABLE "axon_audit_events" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"actor" varchar(255),
	"action" varchar(100) NOT NULL,
	"object_type" varchar(100) NOT NULL,
	"object_id" varchar(255),
	"reason" varchar(255),
	"at" timestamp DEFAULT now() NOT NULL
);
--> statement-breakpoint
CREATE TABLE "axon_case_attachments" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"case_id" varchar(255) NOT NULL,
	"filename" varchar(255) NOT NULL,
	"content_type" varchar(100) NOT NULL,
	"size" integer NOT NULL,
	"storage_key" varchar(255) NOT NULL,
	"checksum" varchar(128) NOT NULL,
	"uploaded_by" varchar(255) NOT NULL,
	"uploaded_at" timestamp DEFAULT now() NOT NULL,
	CONSTRAINT "axon_case_attachments_storage_key_unique" UNIQUE("storage_key")
);
--> statement-breakpoint
CREATE TABLE "axon_case_consents" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"case_id" varchar(255) NOT NULL,
	"granted_by" varchar(255) NOT NULL,
	"scope" varchar(255) NOT NULL,
	"effective_at" timestamp DEFAULT now() NOT NULL,
	"revoked_at" timestamp
);
--> statement-breakpoint
CREATE TABLE "axon_case_members" (
	"case_id" varchar(255) NOT NULL,
	"username" varchar(255) NOT NULL,
	"role" varchar(50) DEFAULT 'MEMBER' NOT NULL,
	CONSTRAINT "axon_case_members_case_id_username_pk" PRIMARY KEY("case_id","username")
);
--> statement-breakpoint
CREATE TABLE "axon_case_notes" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"case_id" varchar(255) NOT NULL,
	"author" varchar(255) NOT NULL,
	"content" text NOT NULL,
	"created_at" timestamp DEFAULT now() NOT NULL
);
--> statement-breakpoint
CREATE TABLE "axon_case_tasks" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"case_id" varchar(255) NOT NULL,
	"title" varchar(255) NOT NULL,
	"assignee" varchar(255),
	"status" varchar(50) DEFAULT 'TODO' NOT NULL,
	"due_at" timestamp,
	"created_at" timestamp DEFAULT now() NOT NULL
);
--> statement-breakpoint
CREATE TABLE "axon_cases" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"title" varchar(255) NOT NULL,
	"status" varchar(50) DEFAULT 'OPEN' NOT NULL,
	"created_at" timestamp DEFAULT now() NOT NULL,
	"owner" varchar(255) NOT NULL
);
--> statement-breakpoint
CREATE TABLE "axon_forum_bookmarks" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"username" varchar(255) NOT NULL,
	"thread_id" varchar(255) NOT NULL,
	"created_at" timestamp DEFAULT now() NOT NULL
);
--> statement-breakpoint
CREATE TABLE "axon_forum_posts" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"thread_id" varchar(255) NOT NULL,
	"content" text NOT NULL,
	"author_username" varchar(255) NOT NULL,
	"anonymous" boolean DEFAULT false NOT NULL,
	"status" varchar(50) DEFAULT 'PENDING' NOT NULL,
	"created_at" timestamp DEFAULT now() NOT NULL
);
--> statement-breakpoint
CREATE TABLE "axon_forum_threads" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"title" varchar(255) NOT NULL,
	"content" text NOT NULL,
	"author_username" varchar(255) NOT NULL,
	"anonymous" boolean DEFAULT false NOT NULL,
	"topics_csv" varchar(512) DEFAULT '' NOT NULL,
	"status" varchar(50) DEFAULT 'PENDING' NOT NULL,
	"created_at" timestamp DEFAULT now() NOT NULL,
	"updated_at" timestamp DEFAULT now() NOT NULL
);
--> statement-breakpoint
CREATE TABLE "axon_notifications" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"username" varchar(255) NOT NULL,
	"case_id" varchar(255),
	"object_type" varchar(100),
	"object_id" varchar(255),
	"message" text NOT NULL,
	"created_at" timestamp DEFAULT now() NOT NULL,
	"read_at" timestamp
);
--> statement-breakpoint
CREATE TABLE "axon_organization_members" (
	"org_id" varchar(255) NOT NULL,
	"username" varchar(255) NOT NULL,
	"role" varchar(50) DEFAULT 'MEMBER' NOT NULL,
	CONSTRAINT "axon_organization_members_org_id_username_pk" PRIMARY KEY("org_id","username")
);
--> statement-breakpoint
CREATE TABLE "axon_organizations" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"name" varchar(255) NOT NULL,
	"created_by" varchar(255) NOT NULL,
	"created_at" timestamp DEFAULT now() NOT NULL,
	"join_policy" varchar(50) DEFAULT 'OPEN' NOT NULL
);
--> statement-breakpoint
CREATE TABLE "axon_providers" (
	"npi" varchar(50) PRIMARY KEY NOT NULL,
	"first_name" varchar(255),
	"last_name" varchar(255),
	"sex" varchar(10),
	"credential" varchar(100),
	"phone_number" varchar(50),
	"status" varchar(10),
	"address" varchar(255),
	"city" varchar(255),
	"state" varchar(100),
	"zipcode" varchar(20)
);
--> statement-breakpoint
CREATE TABLE "axon_users" (
	"id" varchar(255) PRIMARY KEY NOT NULL,
	"email" varchar(255) NOT NULL,
	"password_hash" varchar(255),
	"username" varchar(255) NOT NULL,
	"first_name" varchar(255),
	"last_name" varchar(255),
	"roles" varchar(255) DEFAULT 'USER' NOT NULL,
	"state_of_licensure" varchar(100),
	"license_number" varchar(100),
	"verified" boolean DEFAULT false NOT NULL,
	"bio" text,
	"created_at" timestamp DEFAULT now() NOT NULL,
	"failed_login_count" integer DEFAULT 0,
	"last_failed_login_at" timestamp,
	"locked_until" timestamp,
	"stripe_customer_id" varchar(255),
	"stripe_subscription_id" varchar(255),
	"stripe_subscription_status" varchar(50) DEFAULT 'inactive' NOT NULL,
	"stripe_tier" varchar(50),
	CONSTRAINT "axon_users_email_unique" UNIQUE("email"),
	CONSTRAINT "axon_users_username_unique" UNIQUE("username")
);
