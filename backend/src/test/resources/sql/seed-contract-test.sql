-- Contract test seed: resume analysis + learning plan
INSERT INTO t_career_user_profile (id, nickname) VALUES (1, 'Seed User');
ALTER TABLE t_career_user_profile ALTER COLUMN id RESTART WITH 1000;

INSERT INTO t_career_resume (id, user_id, file_name, file_url, file_type, parse_status, profile_json)
VALUES (1, 1, 'resume.pdf', '/uploads/resume.pdf', 'PDF', 'PARSED',
        '{"experienceYears":4,"targetRole":"Java Backend Engineer","skills":["Java","Spring Boot","Redis","Kafka","MySQL"]}');

INSERT INTO t_career_resume_project (id, resume_id, name, keywords, risk_points, deep_dive_questions)
VALUES (11, 1, 'Payment System',
        '["payment","refund","ledger","idempotency"]',
        '["Explain money consistency clearly"]',
        '["How do you prevent duplicate refunds?"]');

INSERT INTO t_career_learning_plan (id, user_id, title, plan_type, days, status, plan_json)
VALUES (400, 1, 'JVM Memory Model Learning Plan', 'SEVEN_DAYS', 7, 'ACTIVE',
        '{"days":[{"day":1,"topic":"JVM Memory Model","tasks":["Read knowledge notes","Complete one focused interview"],"status":"TODO"}]}');

INSERT INTO t_career_interview_session (id, user_id, title, interview_type, difficulty, status, current_state, current_question_no, max_question_count, total_score)
VALUES (100, 1, 'Redis Focus Interview', 'REDIS', 'MIDDLE', 'RUNNING', 'QUESTIONING', 1, 10, null);

INSERT INTO t_career_interview_message (id, session_id, role, message_type, content, question_no, metadata)
VALUES (2001, 100, 'assistant', 'QUESTION', 'What Redis data structures are common and where are they used?', 1,
        '{"expectedPoints":["String","Hash","List","Set","Sorted Set","Stream"]}');

INSERT INTO t_career_answer_evaluation (id, session_id, message_id, question_no, score, hit_points, missing_points, wrong_points, suggestion, follow_up_needed, follow_up_question)
VALUES (3001, 100, 2001, 1, 72,
        '["String","Hash","List"]',
        '["expiration strategy","thread safety"]',
        '[]',
        'The answer covers basic structures but needs more detail about expiration and concurrency.',
        true,
        'Why is HashMap not thread-safe?');

INSERT INTO t_career_interview_report (id, session_id, total_score, summary, module_scores, weakness_points, question_reviews)
VALUES (500, 100, 78, 'Overall mid-level performance with gaps in JVM and concurrency.',
        '{"Java Basics":80,"Redis":75,"JVM":62}',
        '["HashMap resizing","ThreadLocal leaks"]',
        '[{"question":"What is HashMap internal structure?","score":72,"suggestion":"Add resizing and concurrency details."}]');

INSERT INTO t_career_knowledge_document (id, user_id, title, category, source_type, file_url, file_type, status, chunk_count)
VALUES (10, 1, 'Redis Core Knowledge.md', 'Redis', 'UPLOAD', '/uploads/redis.md', 'MD', 'READY', 32);

INSERT INTO t_career_knowledge_chunk (id, document_id, chunk_index, title_path, chunk_text, category, topic, difficulty, tags)
VALUES (1, 10, 1, 'Redis > Cache Problems > Cache Penetration', 'Cache penetration means requests bypass cache and hit the database directly.', 'Redis', 'Cache Penetration', 'middle',
        '["cache","mutex","logical expiration"]');
