create extension if not exists vector;

create table t_career_user_profile (
  id bigserial primary key,
  nickname varchar(64) not null,
  target_role varchar(128),
  experience_years int,
  avatar_url varchar(512),
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);

create table t_career_auth_account (
  id bigserial primary key,
  user_id bigint not null references t_career_user_profile(id),
  username varchar(64) unique,
  email varchar(255) not null unique,
  password_hash varchar(255),
  password_algo varchar(32),
  status varchar(32) not null,
  failed_login_count int not null default 0,
  locked_until timestamp,
  last_login_at timestamp,
  password_updated_at timestamp,
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);

create table t_career_auth_email_code (
  id bigserial primary key,
  email varchar(255) not null,
  code_hash varchar(128) not null,
  request_ip varchar(64),
  attempt_count int not null default 0,
  expires_at timestamp not null,
  consumed_at timestamp,
  locked_until timestamp,
  created_at timestamp not null default now()
);

create index idx_t_career_auth_email_code_email on t_career_auth_email_code(email);
create index idx_t_career_auth_email_code_ip on t_career_auth_email_code(request_ip);

create table t_career_auth_session (
  id bigserial primary key,
  user_id bigint not null references t_career_user_profile(id),
  token_hash varchar(128) not null unique,
  user_agent varchar(512),
  ip_address varchar(64),
  expires_at timestamp not null,
  revoked_at timestamp,
  created_at timestamp not null default now()
);

create index idx_t_career_auth_session_user on t_career_auth_session(user_id);
create index idx_t_career_auth_session_token on t_career_auth_session(token_hash);

create table t_career_resume (
  id bigserial primary key,
  user_id bigint not null references t_career_user_profile(id),
  file_name varchar(255) not null,
  file_url varchar(512) not null,
  file_type varchar(32) not null,
  parse_status varchar(32) not null,
  raw_text text,
  profile_json jsonb,
  risk_json jsonb,
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);

create table t_career_resume_project (
  id bigserial primary key,
  resume_id bigint not null references t_career_resume(id),
  name varchar(255) not null,
  role_desc text,
  business_desc text,
  tech_stack jsonb,
  keywords jsonb,
  risk_points jsonb,
  deep_dive_questions jsonb,
  created_at timestamp not null default now()
);

create table t_career_knowledge_document (
  id bigserial primary key,
  user_id bigint references t_career_user_profile(id),
  title varchar(255) not null,
  category varchar(64) not null,
  source_type varchar(32) not null,
  file_url varchar(512),
  file_type varchar(32),
  status varchar(32) not null,
  chunk_count int not null default 0,
  error_message text,
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);

create table t_career_knowledge_chunk (
  id bigserial primary key,
  document_id bigint not null references t_career_knowledge_document(id),
  chunk_index int not null,
  title_path varchar(512),
  chunk_text text not null,
  embedding vector(1024),
  category varchar(64),
  topic varchar(128),
  difficulty varchar(32),
  tags jsonb,
  metadata jsonb,
  token_count int,
  created_at timestamp not null default now()
);

create index idx_t_career_knowledge_chunk_document on t_career_knowledge_chunk(document_id);
create index idx_t_career_knowledge_chunk_category on t_career_knowledge_chunk(category);
create index idx_t_career_knowledge_chunk_embedding on t_career_knowledge_chunk
using ivfflat (embedding vector_cosine_ops) with (lists = 100);

create table t_career_interview_session (
  id bigserial primary key,
  user_id bigint not null references t_career_user_profile(id),
  resume_id bigint references t_career_resume(id),
  title varchar(255) not null,
  interview_type varchar(64) not null,
  difficulty varchar(32) not null,
  status varchar(32) not null,
  current_state varchar(32) not null,
  current_question_no int not null default 0,
  max_question_count int not null default 10,
  total_score int,
  config_json jsonb,
  started_at timestamp,
  finished_at timestamp,
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);

create table t_career_interview_message (
  id bigserial primary key,
  session_id bigint not null references t_career_interview_session(id),
  role varchar(32) not null,
  message_type varchar(32) not null,
  content text not null,
  question_no int,
  parent_message_id bigint,
  metadata jsonb,
  created_at timestamp not null default now()
);

create index idx_t_career_interview_message_session on t_career_interview_message(session_id, created_at);

create table t_career_answer_evaluation (
  id bigserial primary key,
  session_id bigint not null references t_career_interview_session(id),
  message_id bigint not null references t_career_interview_message(id),
  question_no int not null,
  score int not null,
  level varchar(32),
  hit_points jsonb,
  missing_points jsonb,
  wrong_points jsonb,
  suggestion text,
  follow_up_needed boolean not null default false,
  follow_up_question text,
  evidence_chunks jsonb,
  created_at timestamp not null default now()
);

create index idx_t_career_answer_evaluation_session on t_career_answer_evaluation(session_id, question_no);

create table t_career_interview_report (
  id bigserial primary key,
  session_id bigint not null references t_career_interview_session(id),
  total_score int not null,
  summary text,
  module_scores jsonb,
  weakness_points jsonb,
  question_reviews jsonb,
  recommended_topics jsonb,
  report_json jsonb,
  created_at timestamp not null default now()
);

create table t_career_learning_plan (
  id bigserial primary key,
  user_id bigint not null references t_career_user_profile(id),
  source_report_id bigint references t_career_interview_report(id),
  title varchar(255) not null,
  plan_type varchar(32) not null,
  days int not null,
  status varchar(32) not null,
  plan_json jsonb not null,
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);

create table t_career_agent_tool_call_log (
  id bigserial primary key,
  session_id bigint references t_career_interview_session(id),
  agent_name varchar(64) not null,
  tool_name varchar(64) not null,
  input_json jsonb,
  output_json jsonb,
  status varchar(32) not null,
  error_message text,
  latency_ms bigint,
  model_name varchar(128),
  token_usage jsonb,
  created_at timestamp not null default now()
);
