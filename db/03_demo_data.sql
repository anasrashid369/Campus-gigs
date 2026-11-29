-- Campus Gigs - demo data for presentations and manual testing. Optional: never needed by the tests.
-- Run on a fresh database, after 01_schema.sql and 02_seed.sql:
--     sudo mysql < db/03_demo_data.sql
-- Run it once only. A second run stops at the first user with a "Duplicate entry" error and
-- changes nothing; reset the database (README, setup step 6) to load it again.
--
-- Every demo account uses the password Demo1234. These accounts are made up and exist only on
-- your own machine; the administrator from 02_seed.sql keeps its own password.
--
-- Balances follow the same rules as the application (platform fee 5 percent):
-- every wallet balance equals its ledger rows, and every escrow balance equals the budgets of
-- the client's gigs that are hired but not yet paid. The check at the end must return no rows.

USE campus_gigs;

START TRANSACTION;

-- ---------- Users ----------
-- Hash of "Demo1234" from util.PasswordHasher.
SET @demo_hash = 'pbkdf2$120000$TV3vJTRXriiedfnNc7s5VA==$ltOLiDHHYZXq6mEBOG3C9dz3cSQcp3X8n47MZ25zuEQ=';

INSERT INTO Users (role, full_name, email, password_hash, account_status, created_at) VALUES
    ('CLIENT',     'Ayesha Khan',  'ayesha@demo.campusgigs.local', @demo_hash, 'ACTIVE',    NOW() - INTERVAL 30 DAY),
    ('CLIENT',     'Hamza Ali',    'hamza@demo.campusgigs.local',  @demo_hash, 'ACTIVE',    NOW() - INTERVAL 27 DAY),
    ('FREELANCER', 'Bilal Ahmed',  'bilal@demo.campusgigs.local',  @demo_hash, 'ACTIVE',    NOW() - INTERVAL 29 DAY),
    ('FREELANCER', 'Sara Malik',   'sara@demo.campusgigs.local',   @demo_hash, 'ACTIVE',    NOW() - INTERVAL 28 DAY),
    ('FREELANCER', 'Usman Tariq',  'usman@demo.campusgigs.local',  @demo_hash, 'ACTIVE',    NOW() - INTERVAL 26 DAY),
    ('FREELANCER', 'Zain Qureshi', 'zain@demo.campusgigs.local',   @demo_hash, 'SUSPENDED', NOW() - INTERVAL 4 DAY);

SET @admin  = (SELECT user_id FROM Users WHERE email = 'admin@campusgigs.local');
SET @ayesha = (SELECT user_id FROM Users WHERE email = 'ayesha@demo.campusgigs.local');
SET @hamza  = (SELECT user_id FROM Users WHERE email = 'hamza@demo.campusgigs.local');
SET @bilal  = (SELECT user_id FROM Users WHERE email = 'bilal@demo.campusgigs.local');
SET @sara   = (SELECT user_id FROM Users WHERE email = 'sara@demo.campusgigs.local');
SET @usman  = (SELECT user_id FROM Users WHERE email = 'usman@demo.campusgigs.local');
SET @zain   = (SELECT user_id FROM Users WHERE email = 'zain@demo.campusgigs.local');

-- ---------- Freelancer profiles and skills ----------
INSERT INTO FreelancerProfiles (user_id, biography, portfolio_links) VALUES
    (@bilal, 'Third-year software engineering student. I design logos and posters and build small websites.',
             'https://behance.net/bilal-demo'),
    (@sara,  'English literature student. Proofreading, copywriting and English-Urdu translation.',
             'https://medium.com/@sara-demo'),
    (@usman, 'Computer science student and teaching assistant for Programming Fundamentals. I also edit videos.',
             'https://github.com/usman-demo'),
    (@zain,  '', '');

INSERT INTO UserSkills (user_id, skill_id)
SELECT @bilal, skill_id FROM Skills WHERE name IN ('Photoshop', 'Illustrator', 'HTML/CSS', 'Java', 'UI Design')
UNION ALL
SELECT @sara,  skill_id FROM Skills WHERE name IN ('Proofreading', 'Copywriting', 'Translation', 'Research')
UNION ALL
SELECT @usman, skill_id FROM Skills WHERE name IN ('Python', 'Java', 'Video Editing', 'Math Tutoring');

-- ---------- Gigs ----------
-- One gig in every status. Deadlines are relative to today, so "Java assignment help" is always overdue.
SET @design   = (SELECT category_id FROM GigCategories WHERE name = 'Graphic Design');
SET @writing  = (SELECT category_id FROM GigCategories WHERE name = 'Writing and Translation');
SET @web      = (SELECT category_id FROM GigCategories WHERE name = 'Web Development');
SET @tutoring = (SELECT category_id FROM GigCategories WHERE name = 'Tutoring');
SET @video    = (SELECT category_id FROM GigCategories WHERE name = 'Video and Audio');
SET @data     = (SELECT category_id FROM GigCategories WHERE name = 'Data Entry');
SET @coding   = (SELECT category_id FROM GigCategories WHERE name = 'Programming Help');

INSERT INTO Gigs (client_id, category_id, assigned_freelancer_id, title, description, budget, deadline, status, created_at) VALUES
    (@ayesha, @web,      @bilal, 'Landing page for the bake sale',
     'A one-page website for the charity bake sale: date, menu, prices and a map to the venue.',
     2000, CURDATE() - INTERVAL 12 DAY, 'APPROVED', NOW() - INTERVAL 24 DAY);
SET @g_landing = LAST_INSERT_ID();

INSERT INTO Gigs (client_id, category_id, assigned_freelancer_id, title, description, budget, deadline, status, created_at) VALUES
    (@hamza, @video, @usman, 'Edit a 2-minute society video',
     'Cut our recruitment footage into a 2-minute video with captions and background music.',
     1000, CURDATE() - INTERVAL 14 DAY, 'APPROVED', NOW() - INTERVAL 25 DAY);
SET @g_video = LAST_INSERT_ID();

INSERT INTO Gigs (client_id, category_id, assigned_freelancer_id, title, description, budget, deadline, status, created_at) VALUES
    (@hamza, @writing, @sara, 'Translate a brochure to Urdu',
     'Translate a 4-page admissions brochure from English to Urdu. Keep the layout of the original.',
     900, CURDATE() - INTERVAL 8 DAY, 'RESOLVED', NOW() - INTERVAL 20 DAY);
SET @g_brochure = LAST_INSERT_ID();

INSERT INTO Gigs (client_id, category_id, assigned_freelancer_id, title, description, budget, deadline, status, created_at) VALUES
    (@hamza, @coding, @bilal, 'Java assignment help',
     'Explain and help me fix my Programming Fundamentals assignment on arrays and file handling.',
     700, CURDATE() - INTERVAL 2 DAY, 'ASSIGNED', NOW() - INTERVAL 17 DAY);
SET @g_java = LAST_INSERT_ID();

INSERT INTO Gigs (client_id, category_id, assigned_freelancer_id, title, description, budget, deadline, status, created_at) VALUES
    (@hamza, @tutoring, @usman, 'Python tutoring, three sessions',
     'Three one-hour sessions before the midterm: loops, functions and lists.',
     1500, CURDATE() + INTERVAL 3 DAY, 'DISPUTED', NOW() - INTERVAL 14 DAY);
SET @g_python = LAST_INSERT_ID();

INSERT INTO Gigs (client_id, category_id, assigned_freelancer_id, title, description, budget, deadline, status, created_at) VALUES
    (@ayesha, @design, @bilal, 'Poster for the career fair',
     'An A2 poster for the department career fair with the list of companies and the schedule.',
     1200, CURDATE() + INTERVAL 4 DAY, 'SUBMITTED', NOW() - INTERVAL 12 DAY);
SET @g_poster = LAST_INSERT_ID();

INSERT INTO Gigs (client_id, category_id, assigned_freelancer_id, title, description, budget, deadline, status, created_at) VALUES
    (@hamza, @web, NULL, 'Set up a society website',
     'A small website for the debating society. Cancelled: the society will use the university portal instead.',
     2500, CURDATE() + INTERVAL 20 DAY, 'CANCELLED', NOW() - INTERVAL 11 DAY);
SET @g_society = LAST_INSERT_ID();

INSERT INTO Gigs (client_id, category_id, assigned_freelancer_id, title, description, budget, deadline, status, created_at) VALUES
    (@ayesha, @writing, @sara, 'Proofread a 12-page lab report',
     'Check grammar, spelling and the reference list of a chemistry lab report (12 pages).',
     800, CURDATE() + INTERVAL 5 DAY, 'ASSIGNED', NOW() - INTERVAL 9 DAY);
SET @g_proofread = LAST_INSERT_ID();

INSERT INTO Gigs (client_id, category_id, assigned_freelancer_id, title, description, budget, deadline, status, created_at) VALUES
    (@ayesha, @design, NULL, 'Logo for the robotics society',
     'A simple, modern logo for the robotics society. Deliver PNG and SVG files in two colour versions.',
     1500, CURDATE() + INTERVAL 20 DAY, 'OPEN', NOW() - INTERVAL 3 DAY);
SET @g_logo = LAST_INSERT_ID();

INSERT INTO Gigs (client_id, category_id, assigned_freelancer_id, title, description, budget, deadline, status, created_at) VALUES
    (@ayesha, @data, NULL, 'Clean up an Excel attendance sheet',
     'Merge three attendance sheets, remove duplicates and add a total per student.',
     600, CURDATE() + INTERVAL 14 DAY, 'OPEN', NOW() - INTERVAL 2 DAY);
SET @g_excel = LAST_INSERT_ID();

INSERT INTO GigSkills (gig_id, skill_id)
SELECT @g_landing,   skill_id FROM Skills WHERE name IN ('HTML/CSS', 'UI Design')
UNION ALL SELECT @g_video,     skill_id FROM Skills WHERE name = 'Video Editing'
UNION ALL SELECT @g_brochure,  skill_id FROM Skills WHERE name = 'Translation'
UNION ALL SELECT @g_java,      skill_id FROM Skills WHERE name = 'Java'
UNION ALL SELECT @g_python,    skill_id FROM Skills WHERE name IN ('Python', 'Math Tutoring')
UNION ALL SELECT @g_poster,    skill_id FROM Skills WHERE name IN ('Photoshop', 'Illustrator')
UNION ALL SELECT @g_society,   skill_id FROM Skills WHERE name IN ('HTML/CSS', 'JavaScript')
UNION ALL SELECT @g_proofread, skill_id FROM Skills WHERE name = 'Proofreading'
UNION ALL SELECT @g_logo,      skill_id FROM Skills WHERE name IN ('Illustrator', 'Canva')
UNION ALL SELECT @g_excel,     skill_id FROM Skills WHERE name IN ('Excel', 'Typing');

-- ---------- Applications ----------
-- Hired gigs have one ACCEPTED application; the other applicants were REJECTED when the client hired.
INSERT INTO GigApplications (gig_id, freelancer_id, proposal_message, status, submitted_at) VALUES
    (@g_landing,   @bilal, 'I built the society fair website last year and can deliver in a week.',        'ACCEPTED', NOW() - INTERVAL 23 DAY),
    (@g_landing,   @sara,  'I can write the page text and build it with a simple template.',               'REJECTED', NOW() - INTERVAL 23 DAY),
    (@g_video,     @usman, 'I edit videos for the media club. Captions and music are included.',           'ACCEPTED', NOW() - INTERVAL 24 DAY),
    (@g_brochure,  @sara,  'Native Urdu speaker; I have translated two brochures for the library.',        'ACCEPTED', NOW() - INTERVAL 19 DAY),
    (@g_java,      @bilal, 'I got an A in Programming Fundamentals and tutor juniors in Java.',            'ACCEPTED', NOW() - INTERVAL 16 DAY),
    (@g_python,    @usman, 'I am a teaching assistant for the Python lab and can meet on campus.',         'ACCEPTED', NOW() - INTERVAL 13 DAY),
    (@g_poster,    @bilal, 'Here is a poster I made for the sports gala; I can match your colours.',      'ACCEPTED', NOW() - INTERVAL 11 DAY),
    (@g_proofread, @sara,  'I proofread lab reports for my classmates every semester.',                    'ACCEPTED', NOW() - INTERVAL 8 DAY),
    (@g_proofread, @usman, 'I can check the reference list against APA style.',                           'REJECTED', NOW() - INTERVAL 8 DAY),
    (@g_logo,      @bilal, 'I have designed logos for three societies. Two drafts in three days.',        'PENDING',  NOW() - INTERVAL 2 DAY),
    (@g_logo,      @sara,  'I would work with a designer friend; I handle the brief and the revisions.',  'PENDING',  NOW() - INTERVAL 1 DAY),
    (@g_excel,     @usman, 'I can do this with formulas so you can reuse the sheet next term.',           'PENDING',  NOW() - INTERVAL 1 DAY);

-- ---------- Wallets ----------
-- Clients: available = top-ups - holds + refunds; escrow = holds - releases - refunds.
-- Freelancers: available = top-ups + releases - fees - withdrawals.
INSERT INTO Wallets (user_id, available_balance, escrow_balance) VALUES
    (@ayesha, 2000, 2000),   -- 1000 + 5000 - 2000 - 1200 - 800;  escrow: poster 1200 + proofreading 800
    (@hamza,   800, 2200),   -- 1000 + 3000 - 1000 - 900 + 900 - 700 - 1500;  escrow: Java 700 + Python 1500
    (@bilal,  2400,    0),   -- 1000 + 2000 - 100 fee - 500 withdrawn
    (@sara,   1000,    0),   -- brochure was refunded to the client
    (@usman,  1950,    0),   -- 1000 + 1000 - 50 fee
    (@zain,   1000,    0);

SET @w_ayesha = (SELECT wallet_id FROM Wallets WHERE user_id = @ayesha);
SET @w_hamza  = (SELECT wallet_id FROM Wallets WHERE user_id = @hamza);
SET @w_bilal  = (SELECT wallet_id FROM Wallets WHERE user_id = @bilal);
SET @w_sara   = (SELECT wallet_id FROM Wallets WHERE user_id = @sara);
SET @w_usman  = (SELECT wallet_id FROM Wallets WHERE user_id = @usman);
SET @w_zain   = (SELECT wallet_id FROM Wallets WHERE user_id = @zain);

-- ---------- Ledger ----------
-- Same rows and references the services write (WalletService, EscrowService).
INSERT INTO Transactions (wallet_id, gig_id, type, amount, reference, created_at) VALUES
    (@w_ayesha, NULL, 'TOPUP', 1000, 'Initial balance', NOW() - INTERVAL 30 DAY),
    (@w_bilal,  NULL, 'TOPUP', 1000, 'Initial balance', NOW() - INTERVAL 29 DAY),
    (@w_sara,   NULL, 'TOPUP', 1000, 'Initial balance', NOW() - INTERVAL 28 DAY),
    (@w_ayesha, NULL, 'TOPUP', 5000, 'SIM-demo-0001',   NOW() - INTERVAL 28 DAY),
    (@w_hamza,  NULL, 'TOPUP', 1000, 'Initial balance', NOW() - INTERVAL 27 DAY),
    (@w_usman,  NULL, 'TOPUP', 1000, 'Initial balance', NOW() - INTERVAL 26 DAY),
    (@w_hamza,  NULL, 'TOPUP', 3000, 'SIM-demo-0002',   NOW() - INTERVAL 26 DAY),
    (@w_zain,   NULL, 'TOPUP', 1000, 'Initial balance', NOW() - INTERVAL 4 DAY);

INSERT INTO Transactions (wallet_id, gig_id, type, amount, reference, created_at) VALUES
    -- Society video: hired, approved, paid with a 5 percent fee.
    (@w_hamza,  @g_video, 'ESCROW_HOLD',    1000, CONCAT('Budget held for gig #', @g_video),   NOW() - INTERVAL 22 DAY),
    (@w_hamza,  @g_video, 'ESCROW_RELEASE', 1000, CONCAT('Paid out for gig #', @g_video),      NOW() - INTERVAL 12 DAY),
    (@w_usman,  @g_video, 'ESCROW_RELEASE', 1000, CONCAT('Payment for gig #', @g_video),       NOW() - INTERVAL 12 DAY),
    (@w_usman,  @g_video, 'PLATFORM_FEE',     50, CONCAT('Platform fee for gig #', @g_video),  NOW() - INTERVAL 12 DAY),
    -- Bake sale landing page: hired, approved, paid with a 5 percent fee.
    (@w_ayesha, @g_landing, 'ESCROW_HOLD',    2000, CONCAT('Budget held for gig #', @g_landing),  NOW() - INTERVAL 20 DAY),
    (@w_ayesha, @g_landing, 'ESCROW_RELEASE', 2000, CONCAT('Paid out for gig #', @g_landing),     NOW() - INTERVAL 10 DAY),
    (@w_bilal,  @g_landing, 'ESCROW_RELEASE', 2000, CONCAT('Payment for gig #', @g_landing),      NOW() - INTERVAL 10 DAY),
    (@w_bilal,  @g_landing, 'PLATFORM_FEE',    100, CONCAT('Platform fee for gig #', @g_landing), NOW() - INTERVAL 10 DAY),
    -- Brochure: hired, disputed, refunded to the client by the admin.
    (@w_hamza,  @g_brochure, 'ESCROW_HOLD',   900, CONCAT('Budget held for gig #', @g_brochure), NOW() - INTERVAL 18 DAY),
    (@w_hamza,  @g_brochure, 'ESCROW_REFUND', 900, CONCAT('Refund for gig #', @g_brochure),      NOW() - INTERVAL 7 DAY),
    -- Hired and still unpaid: Java help (overdue), Python tutoring (disputed), poster (submitted), proofreading.
    (@w_hamza,  @g_java,      'ESCROW_HOLD',  700, CONCAT('Budget held for gig #', @g_java),      NOW() - INTERVAL 15 DAY),
    (@w_hamza,  @g_python,    'ESCROW_HOLD', 1500, CONCAT('Budget held for gig #', @g_python),    NOW() - INTERVAL 9 DAY),
    (@w_ayesha, @g_poster,    'ESCROW_HOLD', 1200, CONCAT('Budget held for gig #', @g_poster),    NOW() - INTERVAL 8 DAY),
    (@w_ayesha, @g_proofread, 'ESCROW_HOLD',  800, CONCAT('Budget held for gig #', @g_proofread), NOW() - INTERVAL 6 DAY),
    -- Bilal withdrew part of his earnings.
    (@w_bilal,  NULL, 'WITHDRAWAL', 500, 'Simulated withdrawal', NOW() - INTERVAL 5 DAY);

-- ---------- Reviews ----------
INSERT INTO Reviews (gig_id, client_id, freelancer_id, rating, comment) VALUES
    (@g_landing, @ayesha, @bilal, 5, 'Clean design, and it was ready two days early.'),
    (@g_video,   @hamza,  @usman, 4, 'Good edit. The captions needed one small fix.');

-- ---------- Disputes ----------
INSERT INTO Disputes (gig_id, raised_by, resolved_by, reason, status, decision, resolved_at) VALUES
    (@g_brochure, @hamza, @admin, 'Only two of the four pages were translated, and the layout was lost.',
     'RESOLVED', 'REFUND', NOW() - INTERVAL 7 DAY);
INSERT INTO Disputes (gig_id, raised_by, reason, status) VALUES
    (@g_python, @hamza, 'Only one of the three sessions took place. The other two were cancelled on the day.', 'OPEN');
SET @d_python = LAST_INSERT_ID();

-- ---------- Notifications ----------
-- Same wording as NotificationService. Some are unread so the header badge shows a count.
INSERT INTO Notifications (user_id, message, is_read, created_at) VALUES
    (@ayesha, '5,000 tokens were added to your wallet.', TRUE, NOW() - INTERVAL 28 DAY),
    (@ayesha, 'Bilal Ahmed submitted the work for your gig "Poster for the career fair". Please approve it or ask for a revision.', FALSE, NOW() - INTERVAL 1 DAY),
    (@ayesha, 'Bilal Ahmed applied to your gig "Logo for the robotics society".', FALSE, NOW() - INTERVAL 2 DAY),
    (@ayesha, 'Sara Malik applied to your gig "Logo for the robotics society".', FALSE, NOW() - INTERVAL 1 DAY),
    (@hamza,  'The dispute on "Translate a brochure to Urdu" was resolved: the tokens were refunded to the client.', TRUE, NOW() - INTERVAL 7 DAY),
    (@hamza,  'Your dispute on "Python tutoring, three sessions" was sent to an administrator.', FALSE, NOW() - INTERVAL 2 DAY),
    (@bilal,  'Your work on "Landing page for the bake sale" was approved. 1,900 tokens were added to your wallet.', TRUE, NOW() - INTERVAL 10 DAY),
    (@bilal,  'Ayesha Khan rated your work on "Landing page for the bake sale" 5 out of 5 stars.', FALSE, NOW() - INTERVAL 9 DAY),
    (@bilal,  'You were hired for "Poster for the career fair". 1,200 tokens are held in escrow until the client approves your work.', TRUE, NOW() - INTERVAL 8 DAY),
    (@sara,   'The dispute on "Translate a brochure to Urdu" was resolved: the tokens were refunded to the client.', TRUE, NOW() - INTERVAL 7 DAY),
    (@sara,   'You were hired for "Proofread a 12-page lab report". 800 tokens are held in escrow until the client approves your work.', FALSE, NOW() - INTERVAL 6 DAY),
    (@usman,  'Another freelancer was chosen for "Proofread a 12-page lab report". Thank you for applying.', TRUE, NOW() - INTERVAL 6 DAY),
    (@usman,  'The client raised a dispute on "Python tutoring, three sessions". An administrator will review it and decide.', FALSE, NOW() - INTERVAL 2 DAY),
    (@admin,  CONCAT('Dispute #', @d_python, ' was raised on "Python tutoring, three sessions" by Hamza Ali. It needs a decision.'), FALSE, NOW() - INTERVAL 2 DAY);

COMMIT;

-- ---------- Check ----------
-- Must return no rows: each demo wallet compared with its ledger and with the client's unpaid gigs.
SELECT u.email, w.available_balance, w.escrow_balance, t.expected_available, t.expected_escrow
FROM Users u
JOIN Wallets w ON w.user_id = u.user_id
JOIN (
    SELECT w2.wallet_id,
           SUM(CASE
                   WHEN tx.type = 'TOPUP' THEN tx.amount
                   WHEN tx.type IN ('ESCROW_HOLD', 'PLATFORM_FEE', 'WITHDRAWAL') THEN -tx.amount
                   WHEN tx.type = 'ESCROW_REFUND' THEN tx.amount
                   WHEN tx.type = 'ESCROW_RELEASE' AND u2.role = 'FREELANCER' THEN tx.amount
                   ELSE 0
               END) AS expected_available,
           SUM(CASE
                   WHEN tx.type = 'ESCROW_HOLD' THEN tx.amount
                   WHEN tx.type IN ('ESCROW_REFUND', 'ESCROW_RELEASE') AND u2.role = 'CLIENT' THEN -tx.amount
                   ELSE 0
               END) AS expected_escrow
    FROM Wallets w2
    JOIN Users u2 ON u2.user_id = w2.user_id
    JOIN Transactions tx ON tx.wallet_id = w2.wallet_id
    GROUP BY w2.wallet_id
) t ON t.wallet_id = w.wallet_id
WHERE u.email LIKE '%@demo.campusgigs.local'
  AND (w.available_balance <> t.expected_available
       OR w.escrow_balance <> t.expected_escrow
       OR w.escrow_balance <> (SELECT COALESCE(SUM(g.budget), 0) FROM Gigs g
                               WHERE g.client_id = u.user_id
                                 AND g.status IN ('ASSIGNED', 'SUBMITTED', 'DISPUTED')));
