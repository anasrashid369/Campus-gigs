package com.campusgigs.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.campusgigs.model.Gig;
import com.campusgigs.model.GigApplication;
import com.campusgigs.model.GigStatus;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    private static final long CLIENT_ID = 3;
    private static final long FREELANCER_ID = 4;
    private static final long GIG_ID = 20;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 25, 10, 30);

    @Mock NotificationDao notificationDao;
    @Mock UserDao userDao;
    @Mock GigDao gigDao;
    @Mock ApplicationDao applicationDao;

    private final EventBus bus = new EventBus();
    private NotificationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NotificationServiceImpl(notificationDao, userDao, gigDao, applicationDao);
        service.subscribeTo(bus);
        lenient().when(userDao.findById(FREELANCER_ID)).thenReturn(Optional.of(new User(FREELANCER_ID,
                Role.FREELANCER, "Sara Khan", "sara@uni.edu.pk", "pbkdf2$x", AccountStatus.ACTIVE, NOW)));
        lenient().when(userDao.findById(CLIENT_ID)).thenReturn(Optional.of(user(CLIENT_ID, Role.CLIENT, "Ali Raza",
                AccountStatus.ACTIVE)));
        lenient().when(gigDao.findById(GIG_ID)).thenReturn(Optional.of(gig("Logo design")));
    }

    private static User user(long id, Role role, String name, AccountStatus status) {
        return new User(id, role, name, "u" + id + "@uni.edu.pk", "pbkdf2$x", status, NOW);
    }

    private static GigApplication application(long freelancerId, ApplicationStatus status) {
        return new GigApplication(freelancerId * 10, GIG_ID, freelancerId, "Proposal", status, NOW);
    }

    private static Gig gig(String title) {
        return new Gig(GIG_ID, CLIENT_ID, 1, null, title, "A logo", 300, LocalDate.of(2026, 12, 10),
                GigStatus.OPEN, NOW);
    }

    // ---- event handlers ----

    @Test
    void clientIsToldAboutANewApplication() {
        bus.publish(new ApplicationSubmitted(7, GIG_ID, CLIENT_ID, FREELANCER_ID));

        verify(notificationDao).insert(CLIENT_ID, "Sara Khan applied to your gig \"Logo design\".");
    }

    @Test
    void clientIsToldAboutAWithdrawnApplication() {
        bus.publish(new ApplicationWithdrawn(7, GIG_ID, CLIENT_ID, FREELANCER_ID));

        verify(notificationDao).insert(CLIENT_ID,
                "Sara Khan withdrew their application for your gig \"Logo design\".");
    }

    @Test
    void missingUserOrGigStillGivesAReadableMessage() {
        when(userDao.findById(99)).thenReturn(Optional.empty());
        when(gigDao.findById(55)).thenReturn(Optional.empty());

        bus.publish(new ApplicationSubmitted(7, 55, CLIENT_ID, 99));

        verify(notificationDao).insert(CLIENT_ID, "A freelancer applied to your gig #55.");
    }

    @Test
    void longMessagesAreShortenedToFitTheColumn() {
        when(gigDao.findById(GIG_ID)).thenReturn(Optional.of(gig("x".repeat(600))));

        bus.publish(new ApplicationSubmitted(7, GIG_ID, CLIENT_ID, FREELANCER_ID));

        ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
        verify(notificationDao).insert(eq(CLIENT_ID), message.capture());
        assertEquals(NotificationService.MAX_MESSAGE_LENGTH, message.getValue().length());
        assertTrue(message.getValue().endsWith("..."));
    }

    @Test
    void theHiredFreelancerIsToldAndTheOtherApplicantsLearnTheyWereNotChosen() {
        when(applicationDao.findByGigId(GIG_ID)).thenReturn(List.of(
                application(FREELANCER_ID, ApplicationStatus.ACCEPTED),
                application(8, ApplicationStatus.REJECTED),
                application(9, ApplicationStatus.WITHDRAWN)));

        bus.publish(new FreelancerHired(GIG_ID, CLIENT_ID, FREELANCER_ID, 1500));

        verify(notificationDao).insert(FREELANCER_ID, "You were hired for \"Logo design\". 1,500 tokens are held "
                + "in escrow until the client approves your work.");
        verify(notificationDao).insert(8, "Another freelancer was chosen for \"Logo design\". Thank you for applying.");
        verify(notificationDao, never()).insert(eq(9L), anyString());
        verify(notificationDao, times(2)).insert(anyLong(), anyString());
    }

    @Test
    void theClientIsToldWhenWorkIsSubmitted() {
        bus.publish(new WorkSubmitted(GIG_ID, CLIENT_ID, FREELANCER_ID));

        verify(notificationDao).insert(CLIENT_ID, "Sara Khan submitted the work for your gig \"Logo design\". "
                + "Please approve it or ask for a revision.");
    }

    @Test
    void theFreelancerIsToldAboutApprovalAndPayment() {
        bus.publish(new WorkApproved(GIG_ID, CLIENT_ID, FREELANCER_ID, 1425));

        verify(notificationDao).insert(FREELANCER_ID, "Your work on \"Logo design\" was approved. "
                + "1,425 tokens were added to your wallet.");
    }

    @Test
    void theFreelancerIsToldAboutARevision() {
        bus.publish(new RevisionRequested(GIG_ID, CLIENT_ID, FREELANCER_ID));

        verify(notificationDao).insert(FREELANCER_ID,
                "The client asked for a revision of \"Logo design\". The gig is back in progress.");
    }

    @Test
    void theOwnerIsToldAboutATopUp() {
        bus.publish(new WalletToppedUp(CLIENT_ID, 2500));

        verify(notificationDao).insert(CLIENT_ID, "2,500 tokens were added to your wallet.");
    }

    @Test
    void theFreelancerIsToldAboutANewReview() {
        bus.publish(new ReviewPosted(5, GIG_ID, CLIENT_ID, FREELANCER_ID, 4));

        verify(notificationDao).insert(FREELANCER_ID, "Ali Raza rated your work on \"Logo design\" 4 out of 5 stars.");
    }

    @Test
    void aDisputeReachesTheOtherPartyTheRaiserAndEveryActiveAdmin() {
        when(userDao.findAll()).thenReturn(List.of(
                user(CLIENT_ID, Role.CLIENT, "Ali Raza", AccountStatus.ACTIVE),
                user(90, Role.ADMIN, "Admin One", AccountStatus.ACTIVE),
                user(91, Role.ADMIN, "Admin Two", AccountStatus.SUSPENDED)));

        bus.publish(new DisputeRaised(6, GIG_ID, CLIENT_ID, FREELANCER_ID, CLIENT_ID));

        verify(notificationDao).insert(FREELANCER_ID, "The client raised a dispute on \"Logo design\". "
                + "An administrator will review it and decide.");
        verify(notificationDao).insert(CLIENT_ID, "Your dispute on \"Logo design\" was sent to an administrator.");
        verify(notificationDao).insert(90,
                "Dispute #6 was raised on \"Logo design\" by Ali Raza. It needs a decision.");
        verify(notificationDao, never()).insert(eq(91L), anyString());
    }

    @Test
    void aDisputeRaisedByTheFreelancerIsSentToTheClient() {
        when(userDao.findAll()).thenReturn(List.of());

        bus.publish(new DisputeRaised(6, GIG_ID, CLIENT_ID, FREELANCER_ID, FREELANCER_ID));

        verify(notificationDao).insert(CLIENT_ID, "The freelancer raised a dispute on \"Logo design\". "
                + "An administrator will review it and decide.");
        verify(notificationDao).insert(FREELANCER_ID,
                "Your dispute on \"Logo design\" was sent to an administrator.");
    }

    @Test
    void bothPartiesLearnTheOutcomeOfADispute() {
        bus.publish(new DisputeResolved(6, GIG_ID, CLIENT_ID, FREELANCER_ID, DisputeDecision.REFUND));
        bus.publish(new DisputeResolved(7, GIG_ID, CLIENT_ID, FREELANCER_ID, DisputeDecision.RELEASE));

        String refunded = "The dispute on \"Logo design\" was resolved: the tokens were refunded to the client.";
        String released = "The dispute on \"Logo design\" was resolved: the payment was released to the freelancer.";
        verify(notificationDao).insert(CLIENT_ID, refunded);
        verify(notificationDao).insert(FREELANCER_ID, refunded);
        verify(notificationDao).insert(CLIENT_ID, released);
        verify(notificationDao).insert(FREELANCER_ID, released);
    }

    // ---- reading ----

    @Test
    void listsNotificationsAsDtos() {
        Notification unread = new Notification(2, CLIENT_ID, "New", false, NOW);
        Notification read = new Notification(1, CLIENT_ID, "Old", true, NOW.minusDays(1));
        when(notificationDao.findByUserId(CLIENT_ID)).thenReturn(List.of(unread, read));
        when(notificationDao.findUnreadByUserId(CLIENT_ID)).thenReturn(List.of(unread));
        when(notificationDao.countUnread(CLIENT_ID)).thenReturn(1);

        assertEquals(List.of(new NotificationDto(2, "New", false, NOW),
                new NotificationDto(1, "Old", true, NOW.minusDays(1))), service.getAll(CLIENT_ID));
        assertEquals(List.of(new NotificationDto(2, "New", false, NOW)), service.getUnread(CLIENT_ID));
        assertEquals(1, service.countUnread(CLIENT_ID));
    }

    // ---- marking as read ----

    @Test
    void ownerMarksANotificationAsRead() {
        when(notificationDao.findById(2)).thenReturn(Optional.of(new Notification(2, CLIENT_ID, "New", false, NOW)));

        service.markAsRead(CLIENT_ID, 2);

        verify(notificationDao).markAsRead(2);
    }

    @Test
    void alreadyReadNotificationIsLeftAlone() {
        when(notificationDao.findById(2)).thenReturn(Optional.of(new Notification(2, CLIENT_ID, "New", true, NOW)));

        service.markAsRead(CLIENT_ID, 2);

        verify(notificationDao, never()).markAsRead(anyLong());
    }

    @Test
    void cannotMarkSomeoneElsesNotification() {
        when(notificationDao.findById(2)).thenReturn(Optional.of(new Notification(2, CLIENT_ID, "New", false, NOW)));

        assertThrows(ValidationException.class, () -> service.markAsRead(FREELANCER_ID, 2));
        verify(notificationDao, never()).markAsRead(anyLong());
    }

    @Test
    void unknownNotificationIsReported() {
        when(notificationDao.findById(404)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.markAsRead(CLIENT_ID, 404));
    }

    @Test
    void marksAllOfTheUsersNotificationsAsRead() {
        service.markAllAsRead(CLIENT_ID);

        verify(notificationDao).markAllAsRead(CLIENT_ID);
        verify(notificationDao, never()).insert(anyLong(), anyString());
    }
}
