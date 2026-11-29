# Campus Gigs - user guide

Campus Gigs lets students hire other students for small tasks (gigs) and pay them with
**tokens**. Tokens are simulated: no real money is ever charged or paid out.

There are three kinds of account:

- **Client**: posts gigs, hires a freelancer and pays when the work is approved.
- **Freelancer**: applies to gigs, does the work and earns tokens.
- **Administrator**: manages accounts, categories, skills and settings, and decides disputes.

## Getting started

1. On the login screen click **Create account**.
2. Enter your full name, email and a password of at least 8 characters with a letter and a
   digit. Choose **Client (I want to hire)** or **Freelancer (I want to work)**. The role
   cannot be changed later.
3. Log in. Every new account starts with the welcome balance set by the administrator
   (1,000 tokens by default).

The menu on the left changes with your role. **My Profile** (see your email and role, change your name)
and **Notifications** in the header are there for everyone. The number on the
**Notifications** button is the count of unread messages; it updates by itself.

## How a gig works

```
Open --hire--> Assigned --submit work--> Submitted --approve--> Approved
                  ^                          |
                  +------ request revision --+
Submitted --raise dispute--> Disputed --admin decides--> Resolved
Open --cancel--> Cancelled
```

- **Open**: freelancers can apply.
- **Assigned**: the client hired one freelancer. The budget is now held in escrow: it has left
  the client's available tokens but the freelancer is not paid yet.
- **Submitted**: the freelancer says the work is done. The client approves it or asks for a
  revision (back to Assigned).
- **Approved**: the freelancer is paid the budget minus the platform fee (5 percent by
  default).
- **Disputed**: the client or the freelancer disagrees about submitted work. An
  administrator either pays the freelancer or refunds the client, and the gig becomes
  **Resolved**.

## Client

| Screen | What you can do |
|--------|-----------------|
| Home | See how many gigs are open, in progress and waiting for your review. |
| Wallet | See available tokens and tokens held in escrow, top up (1 to 10,000 tokens at a time, simulated payment) and see every movement. |
| Post a Gig | Title, description, category, budget, deadline and the skills needed. |
| My Gigs | All your gigs. Select one and use the buttons below the table. |

On **My Gigs**:

- **Applications**: read each proposal (**View proposal**) and the freelancer's rating, then
  **Hire** one. You need enough available tokens for the budget. The other applicants are
  told that someone else was chosen.
- **Edit** or **Cancel gig**: only while the gig is still open.
- **Approve work** or **Request revision**: when the gig is submitted.
- **Raise dispute**: when the gig is submitted and you cannot agree with the freelancer.
  Explain why; an administrator will decide.
- **Leave review**: once the gig is approved. One review per gig, 1 to 5 stars and an
  optional comment.

## Freelancer

| Screen | What you can do |
|--------|-----------------|
| Find Gigs | Search open gigs by text, category and budget, and sort them (newest, highest budget, deadline soonest, best skill match). Select a gig and click **Apply** with a short proposal. |
| My Applications | Your applications and their status. **Withdraw** one that is still pending. |
| My Gigs | Gigs you were hired for. **Submit work** when you are done, or **Raise dispute**. Gigs past their deadline are marked **Overdue**. |
| Earnings | Tokens available to withdraw, total earned after fees, tokens waiting for approval, total withdrawn, and a simulated **Withdraw**. |
| Skills and Portfolio | Your biography, portfolio link and skills. Skills improve the "best skill match" order. |
| Reviews | Reviews from your clients and your average rating. |

You can apply to a gig only once. The administrator sets how many pending applications you may
have at the same time (5 by default).

## Administrator

| Screen | What you can do |
|--------|-----------------|
| Users | Every account. **Suspend**, **Activate** or **Deactivate** one. A suspended or deactivated user cannot log in. |
| Categories | Add, rename, activate and deactivate gig categories. |
| Skills | Add, rename and delete skills. |
| Disputes | **Open disputes** and **Resolved disputes**. Read the reason, then **Release to freelancer** (paid like an approval, minus the fee) or **Refund client** (the whole budget returns to the client). |
| Monitoring | Read-only tabs for every **Gig**, **Application** and **Ledger** entry. The ledger can be filtered by type and date. |
| Reports | Platform activity, token movements and disputes, with an optional date range. **Export CSV...** saves the report for Excel. |
| Settings | Welcome balance for new accounts, platform fee percent and the pending-application limit. |

## Questions

**Where did my tokens go after hiring?** They are held in escrow (see **Wallet**). They go to
the freelancer when you approve the work, or back to you if a dispute is refunded.

**Why was my top-up refused?** A single top-up must be between 1 and 10,000 tokens.

**Why can't I approve or review?** Approval is possible only while the gig is submitted, and
a review only after it is approved. Each gig can be reviewed once.

**I can't log in.** Check the email and password. If the message says the account is suspended
or deactivated, contact the administrator.
