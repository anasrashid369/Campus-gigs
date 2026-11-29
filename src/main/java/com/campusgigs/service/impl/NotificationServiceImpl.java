package com.campusgigs.service.impl;

import com.campusgigs.dao.ApplicationDao;
import com.campusgigs.dao.GigDao;
import com.campusgigs.dao.NotificationDao;
import com.campusgigs.dao.UserDao;
import com.campusgigs.dto.NotificationDto;
import com.campusgigs.exception.ResourceNotFoundException;
import com.campusgigs.exception.ValidationException;
import com.campusgigs.model.AccountStatus;
import com.campusgigs.model.ApplicationStatus;
import com.campusgigs.model.DisputeDecision;
import com.campusgigs.model.GigApplication;
import com.campusgigs.model.Notification;
import com.campusgigs.model.Role;
import com.campusgigs.model.User;
import com.campusgigs.pattern.observer.ApplicationSubmitted;
import com.campusgigs.pattern.observer.ApplicationWithdrawn;
import com.campusgigs.pattern.observer.DisputeRaised;
import com.campusgigs.pattern.observer.DisputeResolved;
import com.campusgigs.pattern.observer.EventBus;
import com.campusgigs.pattern.observer.FreelancerHired;
import com.campusgigs.pattern.observer.ReviewPosted;
import com.campusgigs.pattern.observer.RevisionRequested;
import com.campusgigs.pattern.observer.WalletToppedUp;
import com.campusgigs.pattern.observer.WorkApproved;
import com.campusgigs.pattern.observer.WorkSubmitted;
import com.campusgigs.service.NotificationService;

import java.util.List;
import java.util.Locale;

/**
 * Observer side of the notifications: {@link #subscribeTo(EventBus)} registers one handler
 * per event, and each handler saves a readable message for every user who should know:
 * applications and submitted work go to the client; hiring, approval, revisions and reviews to the
 * freelancer; top-ups to the wallet owner; disputes to the other party and the administrators, and
 * their outcome to both parties. Handlers run on the publisher's thread once the change is saved.
 */
public class NotificationServiceImpl implements NotificationService {

    private final NotificationDao notificationDao;
    private final UserDao userDao;
    private final GigDao gigDao;
    private final ApplicationDao applicationDao;

    public NotificationServiceImpl(NotificationDao notificationDao, UserDao userDao, GigDao gigDao,
                                   ApplicationDao applicationDao) {
        this.notificationDao = notificationDao;
        this.userDao = userDao;
        this.gigDao = gigDao;
        this.applicationDao = applicationDao;
    }

    /** Registers the notification handlers. Call once at startup with the shared bus. */
    public void subscribeTo(EventBus bus) {
        bus.subscribe(ApplicationSubmitted.class, this::onApplicationSubmitted);
        bus.subscribe(ApplicationWithdrawn.class, this::onApplicationWithdrawn);
        bus.subscribe(FreelancerHired.class, this::onFreelancerHired);
        bus.subscribe(WorkSubmitted.class, this::onWorkSubmitted);
        bus.subscribe(WorkApproved.class, this::onWorkApproved);
        bus.subscribe(RevisionRequested.class, this::onRevisionRequested);
        bus.subscribe(WalletToppedUp.class, this::onWalletToppedUp);
        bus.subscribe(ReviewPosted.class, this::onReviewPosted);
        bus.subscribe(DisputeRaised.class, this::onDisputeRaised);
        bus.subscribe(DisputeResolved.class, this::onDisputeResolved);
    }

    void onApplicationSubmitted(ApplicationSubmitted event) {
        send(event.clientId(), freelancerName(event.freelancerId()) + " applied to your gig "
                + gigTitle(event.gigId()) + ".");
    }

    void onApplicationWithdrawn(ApplicationWithdrawn event) {
        send(event.clientId(), freelancerName(event.freelancerId()) + " withdrew their application for your gig "
                + gigTitle(event.gigId()) + ".");
    }

    /** The hired freelancer hears the good news; the other applicants learn they were not chosen. */
    void onFreelancerHired(FreelancerHired event) {
        String gig = gigTitle(event.gigId());
        send(event.freelancerId(), "You were hired for " + gig + ". " + tokens(event.escrowAmount())
                + " tokens are held in escrow until the client approves your work.");
        for (GigApplication application : applicationDao.findByGigId(event.gigId())) {
            if (application.status() == ApplicationStatus.REJECTED
                    && application.freelancerId() != event.freelancerId()) {
                send(application.freelancerId(), "Another freelancer was chosen for " + gig
                        + ". Thank you for applying.");
            }
        }
    }

    void onWorkSubmitted(WorkSubmitted event) {
        send(event.clientId(), userName(event.freelancerId(), "The freelancer") + " submitted the work for your gig "
                + gigTitle(event.gigId()) + ". Please approve it or ask for a revision.");
    }

    void onWorkApproved(WorkApproved event) {
        send(event.freelancerId(), "Your work on " + gigTitle(event.gigId()) + " was approved. "
                + tokens(event.payoutAmount()) + " tokens were added to your wallet.");
    }

    void onRevisionRequested(RevisionRequested event) {
        send(event.freelancerId(), "The client asked for a revision of " + gigTitle(event.gigId())
                + ". The gig is back in progress.");
    }

    void onWalletToppedUp(WalletToppedUp event) {
        send(event.userId(), tokens(event.amount()) + " tokens were added to your wallet.");
    }

    void onReviewPosted(ReviewPosted event) {
        send(event.freelancerId(), userName(event.clientId(), "A client") + " rated your work on "
                + gigTitle(event.gigId()) + " " + event.rating() + " out of 5 stars.");
    }

    /** The other party and every active administrator are told; the one who raised it gets a receipt. */
    void onDisputeRaised(DisputeRaised event) {
        String gig = gigTitle(event.gigId());
        boolean byClient = event.raisedBy() == event.clientId();
        long otherParty = byClient ? event.freelancerId() : event.clientId();
        send(otherParty, (byClient ? "The client" : "The freelancer") + " raised a dispute on " + gig
                + ". An administrator will review it and decide.");
        send(event.raisedBy(), "Your dispute on " + gig + " was sent to an administrator.");
        String forAdmins = "Dispute #" + event.disputeId() + " was raised on " + gig + " by "
                + userName(event.raisedBy(), byClient ? "the client" : "the freelancer") + ". It needs a decision.";
        for (User user : userDao.findAll()) {
            if (user.role() == Role.ADMIN && user.accountStatus() == AccountStatus.ACTIVE) {
                send(user.userId(), forAdmins);
            }
        }
    }

    void onDisputeResolved(DisputeResolved event) {
        String outcome = event.decision() == DisputeDecision.RELEASE
                ? "the payment was released to the freelancer"
                : "the tokens were refunded to the client";
        String message = "The dispute on " + gigTitle(event.gigId()) + " was resolved: " + outcome + ".";
        send(event.clientId(), message);
        send(event.freelancerId(), message);
    }

    @Override
    public List<NotificationDto> getAll(long userId) {
        return notificationDao.findByUserId(userId).stream().map(NotificationServiceImpl::toDto).toList();
    }

    @Override
    public List<NotificationDto> getUnread(long userId) {
        return notificationDao.findUnreadByUserId(userId).stream().map(NotificationServiceImpl::toDto).toList();
    }

    @Override
    public int countUnread(long userId) {
        return notificationDao.countUnread(userId);
    }

    @Override
    public void markAsRead(long actingUserId, long notificationId) {
        Notification notification = notificationDao.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (notification.userId() != actingUserId) {
            throw new ValidationException("You can only mark your own notifications as read");
        }
        if (!notification.read()) {
            notificationDao.markAsRead(notificationId);
        }
    }

    @Override
    public void markAllAsRead(long userId) {
        notificationDao.markAllAsRead(userId);
    }

    private void send(long userId, String message) {
        String text = message.length() <= MAX_MESSAGE_LENGTH
                ? message
                : message.substring(0, MAX_MESSAGE_LENGTH - 3) + "...";
        notificationDao.insert(userId, text);
    }

    private String freelancerName(long userId) {
        return userName(userId, "A freelancer");
    }

    private String userName(long userId, String fallback) {
        return userDao.findById(userId).map(User::fullName).orElse(fallback);
    }

    private static String tokens(long amount) {
        return String.format(Locale.ROOT, "%,d", amount);
    }

    private String gigTitle(long gigId) {
        return gigDao.findById(gigId).map(gig -> "\"" + gig.title() + "\"").orElse("#" + gigId);
    }

    private static NotificationDto toDto(Notification notification) {
        return new NotificationDto(notification.notificationId(), notification.message(), notification.read(),
                notification.createdAt());
    }
}
