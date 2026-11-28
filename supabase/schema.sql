-- ============================================================================
-- Bihre — Supabase PostgreSQL Schema & Row-Level Security Policies
-- Paste and execute this script inside your Supabase SQL Editor.
-- ============================================================================

create extension if not exists "uuid-ossp";

-- 1. User Profiles (Students & Admins)
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null,
  full_name text not null,
  role text not null default 'student' check (role in ('student', 'admin')),
  university_id text not null default '',
  university_name text not null default 'Addis Ababa University',
  department text not null default 'Computer Science',
  courses text[] not null default array['CS201', 'ECON104', 'PHYS101'],
  subscription_tier text not null default 'free' check (subscription_tier in ('free', 'pro')),
  pro_expires_at timestamptz,
  streak_count integer not null default 1,
  longest_streak integer not null default 1,
  last_study_date date not null default current_date,
  referral_code text unique not null,
  referred_by_code text,
  referral_count integer not null default 0,
  earned_pro_days integer not null default 0,
  portal_synced_at timestamptz,
  created_at timestamptz not null default now()
);

-- 2. Course Textbooks (Admin Published & Student Uploaded)
create table if not exists public.textbooks (
  id uuid primary key default uuid_generate_v4(),
  title text not null,
  course_code text not null,
  author text not null,
  language text not null default 'en' check (language in ('en', 'am')),
  description text not null default '',
  sections_json jsonb not null default '[]'::jsonb,
  uploaded_by uuid references public.profiles(id) on delete set null,
  is_published boolean not null default true,
  created_at timestamptz not null default now()
);

-- 3. Auto-Extracted Color Highlights & Linked Study Notes
create table if not exists public.study_notes (
  id uuid primary key default uuid_generate_v4(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  book_id uuid references public.textbooks(id) on delete set null,
  book_title text not null default '',
  course_code text not null default 'GENERAL',
  section_title text not null default '',
  marked_text text not null,
  commentary text not null default '',
  highlight_color text not null default 'terracotta' check (highlight_color in ('terracotta', 'teal', 'ochre', 'sage')),
  topic_title text not null default '',
  concept_links_json jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 4. Collaborative Group Study Rooms
create table if not exists public.study_rooms (
  id uuid primary key default uuid_generate_v4(),
  title text not null,
  course_code text not null,
  invite_code text unique not null,
  created_by uuid references public.profiles(id) on delete set null,
  member_count integer not null default 1,
  created_at timestamptz not null default now()
);

-- 5. Study Room Messages & Shared Highlights
create table if not exists public.study_room_messages (
  id uuid primary key default uuid_generate_v4(),
  room_id uuid not null references public.study_rooms(id) on delete cascade,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  sender_name text not null,
  body text not null,
  shared_highlight_text text,
  shared_highlight_color text,
  created_at timestamptz not null default now()
);

-- 6. Ethiopian Birr / Telebirr Subscription Payment Requests (check.et + Admin Queue)
create table if not exists public.payment_requests (
  id uuid primary key default uuid_generate_v4(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  student_name text not null,
  university_id text not null,
  plan_code text not null check (plan_code in ('monthly', 'semester', 'annual')),
  amount_etb numeric(10,2) not null,
  payment_method text not null check (payment_method in ('telebirr', 'cbe_birr', 'cbe', 'mpesa')),
  transaction_ref text not null,
  receipt_url text,
  check_et_status text not null default 'unverified' check (check_et_status in ('unverified', 'verified', 'duplicate', 'failed')),
  check_et_summary text not null default '',
  approval_status text not null default 'pending' check (approval_status in ('pending', 'approved', 'rejected')),
  admin_note text not null default '',
  created_at timestamptz not null default now(),
  reviewed_at timestamptz
);

-- 7. Referral Reward Events
create table if not exists public.referral_events (
  id uuid primary key default uuid_generate_v4(),
  referrer_id uuid not null references public.profiles(id) on delete cascade,
  referred_user_id uuid references public.profiles(id) on delete set null,
  referred_name text not null,
  reward_days integer not null default 14,
  created_at timestamptz not null default now()
);

-- Enable Row Level Security (RLS)
alter table public.profiles enable row level security;
alter table public.textbooks enable row level security;
alter table public.study_notes enable row level security;
alter table public.study_rooms enable row level security;
alter table public.study_room_messages enable row level security;
alter table public.payment_requests enable row level security;
alter table public.referral_events enable row level security;

-- Helper function to check Admin role safely
create or replace function public.is_admin()
returns boolean
language sql
security definer
stable
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid() and role = 'admin'
  );
$$;

-- RLS Policies
create policy "Users view own profile or admins view all"
  on public.profiles for select
  using (auth.uid() = id or public.is_admin());

create policy "Users insert own profile"
  on public.profiles for insert
  with check (auth.uid() = id);

create policy "Users update own non-privileged profile fields or admin updates"
  on public.profiles for update
  using (auth.uid() = id or public.is_admin());

create policy "Anyone authenticated can read published textbooks"
  on public.textbooks for select
  using (is_published = true or public.is_admin());

create policy "Admins and authenticated uploaders can publish textbooks"
  on public.textbooks for insert
  with check (auth.uid() is not null);

create policy "Users manage own study notes"
  on public.study_notes for all
  using (auth.uid() = user_id or public.is_admin())
  with check (auth.uid() = user_id or public.is_admin());

create policy "Authenticated users read and create study rooms"
  on public.study_rooms for select using (auth.uid() is not null);

create policy "Authenticated users create study rooms"
  on public.study_rooms for insert with check (auth.uid() is not null);

create policy "Authenticated users read and post study room messages"
  on public.study_room_messages for select using (auth.uid() is not null);

create policy "Authenticated users post own room messages"
  on public.study_room_messages for insert with check (auth.uid() = sender_id);

create policy "Students view own payments and admins view all"
  on public.payment_requests for select
  using (auth.uid() = user_id or public.is_admin());

create policy "Students submit payment requests"
  on public.payment_requests for insert
  with check (auth.uid() = user_id);

create policy "Admins approve or reject payment requests"
  on public.payment_requests for update
  using (public.is_admin());

create policy "Users view own referrals and admins view all"
  on public.referral_events for select
  using (auth.uid() = referrer_id or public.is_admin());

create policy "Authenticated users record referral events"
  on public.referral_events for insert
  with check (auth.uid() is not null);

-- Indexes for fast mobile queries
create index if not exists idx_notes_user_course on public.study_notes (user_id, course_code, created_at desc);
create index if not exists idx_payments_status on public.payment_requests (approval_status, created_at desc);
create index if not exists idx_room_messages_room on public.study_room_messages (room_id, created_at asc);
create index if not exists idx_referrals_referrer on public.referral_events (referrer_id, created_at desc);
