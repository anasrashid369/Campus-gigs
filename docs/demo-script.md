# Campus Gigs - demo script

A walkthrough of about 12 minutes that shows every role, the full gig lifecycle, escrow, a
dispute, notifications and reports. It uses the demo data in `db/03_demo_data.sql`.

## Before the demo

1. Reset the database and load the demo data (README, setup steps 4 to 6):

   ```bash
   sudo mysql -e "DROP DATABASE IF EXISTS campus_gigs;"
   sudo mysql < db/01_schema.sql
   sudo mysql < db/02_seed.sql
   sudo mysql < db/03_demo_data.sql
   ```

   The last script ends with a check query. It must print nothing; any printed row is a
   wallet whose balance does not match its ledger.

2. Start the application: `mvn -q compile exec:java`.

3. Keep the platform fee at 5 percent (admin, Settings). The numbers below assume it.

### Accounts

| Who | Email | Password | Role and state |
|-----|-------|----------|----------------|
| Ayesha Khan | `ayesha@demo.campusgigs.local` | `Demo1234` | Client: 2,000 available, 2,000 in escrow |
| Hamza Ali | `hamza@demo.campusgigs.local` | `Demo1234` | Client: 800 available, 2,200 in escrow, one open dispute |
| Bilal Ahmed | `bilal@demo.campusgigs.local` | `Demo1234` | Freelancer: 2,400 available, two reviews, one overdue gig |
| Sara Malik | `sara@demo.campusgigs.local` | `Demo1234` | Freelancer |
| Usman Tariq | `usman@demo.campusgigs.local` | `Demo1234` | Freelancer: the other side of the open dispute |
| Zain Qureshi | `zain@demo.campusgigs.local` | `Demo1234` | Freelancer, suspended |
| Platform Admin | `admin@campusgigs.local` | shared in the group chat | Administrator |

### The gigs

| Gig | Client | Freelancer | Status | Budget |
|-----|--------|------------|--------|--------|
| Logo for the robotics society | Ayesha | applicants: Bilal, Sara | Open | 1,500 |
| Clean up an Excel attendance sheet | Ayesha | applicant: Usman | Open | 600 |
| Proofread a 12-page lab report | Ayesha | Sara | Assigned | 800 |
| Poster for the career fair | Ayesha | Bilal | Submitted | 1,200 |
| Landing page for the bake sale | Ayesha | Bilal | Approved, reviewed 5/5 | 2,000 |
| Java assignment help | Hamza | Bilal | Assigned, overdue | 700 |
| Python tutoring, three sessions | Hamza | Usman | Disputed | 1,500 |
| Edit a 2-minute society video | Hamza | Usman | Approved, reviewed 4/5 | 1,000 |
| Translate a brochure to Urdu | Hamza | Sara | Resolved (refunded) | 900 |
| Set up a society website | Hamza | - | Cancelled | 2,500 |

## 1. Accounts and roles (1 minute)

1. Log in as **Zain**. The login is refused: "This account is suspended. Please contact the
   platform admin." Account rules are checked in the service, not only in the screen.
2. Click **Create account** and point out the two roles: Client (I want to hire) and
   Freelancer (I want to work). Do not create an account; go back to the login.

## 2. Client: hire, approve, review (4 minutes)

Log in as **Ayesha**.

1. **Home**: 2 open gigs, 1 in progress and 1 waiting for your review. The header shows
   **Notifications (3)**.
2. Open **Notifications**: Bilal and Sara applied to the logo gig, and Bilal submitted the
   poster. Click **Mark all as read**.
3. **My Gigs**: one gig in every status a client sees.
4. Select **Logo for the robotics society** and click **Applications**. Each applicant shows
   a rating: Bilal has 5.0 from one review. Use **View proposal**, then **Hire** Bilal.
   - 1,500 tokens move from available to escrow in one transaction, with an `ESCROW_HOLD`
     ledger row.
   - Sara's application is rejected automatically (one freelancer per gig).
5. Select **Poster for the career fair** (Submitted) and click **Approve work**.
   - The 1,200 tokens are released to Bilal. The 5 percent fee (60) is taken, so he receives
     1,140.
6. With the poster still selected, click **Leave review**, give 5 stars and a short comment.
   **Leave review** is now greyed out for this gig: a gig can be reviewed only once, and the
   service refuses a second review even if the screen is bypassed.
7. **Wallet**: available tokens 500 (was 2,000), held in escrow 2,300 (proofreading 800 +
   logo 1,500).
   - Top up **20000**: refused, because the most per top-up is 10,000.
   - Top up **2000**: accepted through the simulated payment gateway. The history shows the
     `SIM-...` reference.

Log out.

## 3. Freelancer: notifications, work, earnings (3 minutes)

Log in as **Bilal**.

1. **Notifications**: hired for the logo, the poster was approved with 1,140 tokens, and
   Ayesha's 5-star review.
2. **My Gigs**: **Java assignment help** is marked **Overdue** (its deadline has passed).
   Select **Logo for the robotics society** and click **Submit work**. Ayesha is notified.
3. **Earnings**:

   | Card | Value | Why |
   |------|-------|-----|
   | Available to withdraw | 3,540 | 2,400 + 1,140 for the poster |
   | Total earned (after fees) | 3,040 | 2,000 + 1,200 paid out, minus 160 in fees |
   | Pending approval | 2,200 | Java help 700 + logo 1,500, hired but not paid yet |
   | Total withdrawn | 500 | |

   Withdraw **100** to show a simulated withdrawal in the history.
4. **Find Gigs**: only open gigs are listed. Change the order to **Best skill match**,
   **Highest budget** and **Deadline soonest** (Strategy pattern). Apply to **Clean up an
   Excel attendance sheet** with a short proposal. Apply again: refused, one application per
   gig.
5. **Reviews**: two reviews, average 5.0.
6. **Skills and Portfolio**: the biography, the portfolio link and the chosen skills.

Log out.

## 4. Administrator: dispute, users, monitoring, reports (4 minutes)

Log in as **Platform Admin**.

1. **Notifications**: dispute on "Python tutoring, three sessions" needs a decision.
2. **Disputes**: the open dispute shows the gig, both parties, the budget and the reason
   (**View reason**). Click **Refund client**.
   - The gig moves from Disputed to Resolved (State pattern; any other move is refused).
   - Hamza gets 1,500 tokens back. Hamza and Usman are both notified.
   - **Resolved disputes** now lists both disputes with the decision "Refunded to client".
3. **Users**: select **Zain Qureshi** (Suspended) and click **Activate**. Zain can now log in.
4. **Monitoring**:
   - **Gigs**: every gig with its status, client and freelancer.
   - **Applications**: every application, including the rejected and pending ones.
   - **Ledger**: every token movement. Filter by today's date to see only the demo's
     movements.
5. **Reports**:
   - **Platform activity** with no dates: new users by role, gigs and applications by status.
   - **Token movements** for the last 30 days: entries and tokens per transaction type.
   - **Disputes**: all disputes with their outcome.
   - Click **Export CSV...** and open the file in Excel.
6. **Settings**: the initial token balance, the platform fee and the application limit are
   read by the services, so a change applies to the next registration, payout or application.

## Talking points

- **Layers**: screens call services only; services hold the rules and use DAO interfaces;
  DAOs hold the HQL. Every role check is in a service.
- **Money**: every token movement updates the wallet and writes a ledger row in one
  transaction, with the wallet rows locked (`SELECT ... FOR UPDATE`). A failure rolls back
  both. The check query at the end of the demo data script recomputes every balance from
  the ledger.
- **Patterns**: State (gig lifecycle), Strategy (Find Gigs order), Factory (one dashboard
  per role), Observer (the EventBus delivers notifications after a change is committed),
  DAO, and a limited Singleton for the configuration.
- **Tests**: `mvn test` runs the unit tests with Mockito and the MySQL tests of every DAO.
