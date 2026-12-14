-- Demo data for the LOCAL development database only. Never run this against production.
-- Runs automatically the first time the Docker container starts (after 01-schema.sql).
-- To load it again:  wsl docker compose down -v   then   wsl docker compose up -d
--
-- Every account's password is: 1234
--   admin       ADMIN
--   author      AUTHOR      (owns all 4 papers)
--   conference  CONFERENCE
--   reviewer, reviewer2 ... reviewer6   REVIEWER
--
-- Paper states, so every role has something to test right away:
--   1 Test                          6 reviews done      -> conference can publish it
--   2 zlib-compression-levels-note  3 bids waiting      -> conference can accept/reject bids
--   3 Last ferry to pulai Kecil     2 reviews done, 2 bids accepted (reviewer, reviewer5)
--                                                       -> reviewer can write a review
--   4 Sample PDF                    no bids             -> reviewer can bid on it
--
-- The PDFs are files in the project owner's Google Drive (file.file_data_id = Drive file ID).
-- Read/Download only work with that owner's GOOGLE_* credentials in .env.
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ---------- Roles ----------
INSERT INTO public.roles (roles, description) VALUES
    ('ADMIN', 'Admin desc'),
    ('REVIEWER', 'Reviewer desc'),
    ('AUTHOR', 'Author desc'),
    ('CONFERENCE', 'Conference desc');

-- ---------- Users ----------
INSERT INTO public.user_details (id, email, first_name, last_name, height, weight) VALUES
    (1, 'admin@local.test',      'Lim',   'Yang',     177, 72),
    (2, 'author@local.test',     'Reine', 'Pavolia',  175, 50),
    (3, 'reviewer@local.test',   'Ollie', 'Kureiji',  165, 48),
    (4, 'conference@local.test', 'Anya',  'Melfissa', 148, 45),
    (5, 'reviewer2@local.test',  'Rev',   'Two',      170, 60),
    (6, 'reviewer3@local.test',  'Rev',   'Three',    170, 60),
    (7, 'reviewer4@local.test',  'Rev',   'Four',     170, 60),
    (8, 'reviewer5@local.test',  'Rev',   'Five',     170, 60),
    (9, 'reviewer6@local.test',  'Rev',   'Six',      170, 60);

INSERT INTO public."user" (id, username, password, roles, active, user_id) VALUES
    (1, 'admin',      crypt('1234', gen_salt('bf', 10)), 'ADMIN',      1, 1),
    (2, 'author',     crypt('1234', gen_salt('bf', 10)), 'AUTHOR',     1, 2),
    (3, 'reviewer',   crypt('1234', gen_salt('bf', 10)), 'REVIEWER',   1, 3),
    (4, 'conference', crypt('1234', gen_salt('bf', 10)), 'CONFERENCE', 1, 4),
    (5, 'reviewer2',  crypt('1234', gen_salt('bf', 10)), 'REVIEWER',   1, 5),
    (6, 'reviewer3',  crypt('1234', gen_salt('bf', 10)), 'REVIEWER',   1, 6),
    (7, 'reviewer4',  crypt('1234', gen_salt('bf', 10)), 'REVIEWER',   1, 7),
    (8, 'reviewer5',  crypt('1234', gen_salt('bf', 10)), 'REVIEWER',   1, 8),
    (9, 'reviewer6',  crypt('1234', gen_salt('bf', 10)), 'REVIEWER',   1, 9);

-- Every REVIEWER account needs a reviewer row (reviewerID = user_details id)
INSERT INTO public.reviewer (reviewerid, is_active, user_id) VALUES
    (3, 1, 3), (5, 1, 5), (6, 1, 6), (7, 1, 7), (8, 1, 8), (9, 1, 9);

-- ---------- Papers (files live in Google Drive) ----------
INSERT INTO public.file (fileid, file_data_id, file_type) VALUES
    (1, '1fOBLO6Ml4wbokgAMQGNWDnHNlYCtR6At', 'application/pdf'),
    (2, '1WO15FS0VMw80hFygAtsX7fPFgI9LhwYc', 'application/pdf'),
    (3, '19QSsoNycf-LgWsF7I3Ql7n5bwtYLaH5B', 'application/pdf'),
    (4, '12-Wt7K73g48l64AzJXEqoQ2mB2eP6VOW', 'application/pdf');

INSERT INTO public.paper_info (paperid, title, filename, upload, authorid, description) VALUES
    (1, 'Test',                         'Edy_kelvianto_Resume.pdf',          now() - interval '10 days', 2, 'Old resume'),
    (2, 'zlib-compression-levels-note', 'zlib-compression-levels-note.pdf',  now() - interval '7 days',  2, 'explaining how ....'),
    (3, 'Last ferry to pulai Kecil',    'the-last-ferry-to-pulau-kecil.pdf', now() - interval '6 days',  2, 'My travel to small island experience'),
    (4, 'Sample PDF',                   'sample-local-pdf.pdf',              now() - interval '5 days',  2, 'because why not');

INSERT INTO public.paper (paperid, status, reviewed_time, paper_info_id, file_info_id) VALUES
    (1, 'Pending', 6, 1, 1),
    (2, 'Pending', 0, 2, 2),
    (3, 'Pending', 2, 3, 3),
    (4, 'Pending', 0, 4, 4);

-- ---------- Bids ----------
-- Bid status: Pending (waiting for conference) -> Accept -> Complete (after the review)
INSERT INTO public.bid (bidid, paperid, reviewerid, status, bid_date) VALUES
    -- Paper 1: all 6 reviewers finished
    (1,  1, 3, 'Complete', now() - interval '9 days'),
    (2,  1, 5, 'Complete', now() - interval '9 days'),
    (3,  1, 6, 'Complete', now() - interval '9 days'),
    (4,  1, 7, 'Complete', now() - interval '9 days'),
    (5,  1, 8, 'Complete', now() - interval '9 days'),
    (6,  1, 9, 'Complete', now() - interval '9 days'),
    -- Paper 2: waiting for the conference to allocate
    (7,  2, 5, 'Pending',  now() - interval '2 days'),
    (8,  2, 6, 'Pending',  now() - interval '2 days'),
    (9,  2, 7, 'Pending',  now() - interval '1 day'),
    -- Paper 3: 2 reviews done, 2 accepted and waiting for a review
    (10, 3, 5, 'Complete', now() - interval '5 days'),
    (11, 3, 9, 'Complete', now() - interval '5 days'),
    (12, 3, 3, 'Accept',   now() - interval '3 days'),
    (13, 3, 8, 'Accept',   now() - interval '3 days');
    -- Paper 4: no bids on purpose

-- ---------- Reviews (one per Complete bid) ----------
INSERT INTO public.review (reviewid, bidid, rate, comment, review_date) VALUES
    (1, 1,  4, 'Well organised, easy to follow.',      now() - interval '8 days'),
    (2, 2,  4, 'Clear method, minor typos.',           now() - interval '8 days'),
    (3, 3,  5, 'Strong contribution, well written.',   now() - interval '8 days'),
    (4, 4,  3, 'Results need more detail.',            now() - interval '8 days'),
    (5, 5,  4, 'Good structure and references.',       now() - interval '8 days'),
    (6, 6,  5, 'Excellent work, ready to publish.',    now() - interval '8 days'),
    (7, 10, 4, 'Vivid writing, the ending feels rushed.', now() - interval '4 days'),
    (8, 11, 3, 'Nice story, needs more structure.',    now() - interval '4 days');

-- ---------- Continue IDs after the demo rows ----------
SELECT setval('user_id_seq',         (SELECT max(id) FROM public."user"));
SELECT setval('user_details_id_seq', (SELECT max(id) FROM public.user_details));
SELECT setval('file_id_seq',         (SELECT max(fileid) FROM public.file));
SELECT setval('paper_info_id_seq',   (SELECT max(paperid) FROM public.paper_info));
SELECT setval('paper_id_seq',        (SELECT max(paperid) FROM public.paper));
SELECT setval('bid_id_seq',          (SELECT max(bidid) FROM public.bid));
SELECT setval('review_id_seq',       (SELECT max(reviewid) FROM public.review));
