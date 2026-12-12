package pos.com.userservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import pos.com.common.constant.MessageConstant;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.common.exception.httpstatus.TemporaryException;
import pos.com.userservice.constant.UserServiceConstant;
import pos.com.userservice.entity.UserEntity;
import pos.com.userservice.entity.UserVerificationEntity;
import pos.com.userservice.repository.UserRepository;
import pos.com.userservice.repository.UserVerificationRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserVerificationServiceTests {

    private static final long USER_ID = 42L;
    private static final String EMAIL = "account@example.test";
    private static final String FROM = "verification@example.test";

    @Mock
    private UserVerificationRepository verifications;
    @Mock
    private UserRepository users;
    @Mock
    private UserLookup userLookup;
    @Mock
    private JavaMailSender mailSender;

    private UserVerificationService service;
    private UserEntity user;

    @BeforeEach
    void setUp() {
        service = new UserVerificationService(verifications, users, userLookup, mailSender, FROM);
        user = new UserEntity();
        ReflectionTestUtils.setField(user, "id", USER_ID);
        user.setEmail(EMAIL);
        when(userLookup.requireActiveByEmailForUpdate(EMAIL)).thenReturn(user);
    }

    @Test
    void savesAndEmailsTheSameVerificationCode() {
        LocalDateTime start = LocalDateTime.now();
        when(verifications.findByUserId(USER_ID)).thenReturn(Optional.empty());

        var result = service.requestVerificationCode(EMAIL);

        var saved = ArgumentCaptor.forClass(UserVerificationEntity.class);
        var email = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(verifications).saveAndFlush(saved.capture());
        verify(mailSender).send(email.capture());
        var verification = saved.getValue();
        long ttl = UserServiceConstant.VERIFICATION_CODE_TTL_MINUTES;
        assertThat(result.getMessage()).isEqualTo(MessageConstant.UserVerification.CODE_SENT);
        assertThat(verification.getUser()).isSameAs(user);
        assertThat(verification.getVerificationCode()).matches("\\d{" + UserServiceConstant.VERIFICATION_CODE_LENGTH + "}");
        assertThat(verification.getExpiryTime()).isBetween(start.plusMinutes(ttl), LocalDateTime.now().plusMinutes(ttl));
        assertThat(email.getValue().getFrom()).isEqualTo(FROM);
        assertThat(email.getValue().getTo()).containsExactly(EMAIL);
        assertThat(email.getValue().getText()).contains(verification.getVerificationCode());
    }

    @Test
    void shortCircuitsRequestsForAnAlreadyVerifiedUser() {
        user.setVerifyUser(true);

        assertThat(service.requestVerificationCode(EMAIL).getMessage())
                .isEqualTo(MessageConstant.UserVerification.VERIFIED);
        assertThat(service.confirmVerificationCode(EMAIL, "000000").getMessage())
                .isEqualTo(MessageConstant.UserVerification.VERIFIED);
        verifyNoInteractions(verifications, users, mailSender);
    }

    @Test
    void returnsServiceUnavailableWhenSmtpRejectsAuthentication() {
        when(verifications.findByUserId(USER_ID)).thenReturn(Optional.empty());
        var smtpError = new MailAuthenticationException("provider details");
        doThrow(smtpError).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> service.requestVerificationCode(EMAIL))
                .isInstanceOf(TemporaryException.class)
                .hasMessage("Could not send the verification email")
                .hasCause(smtpError);
    }

    @Test
    void rejectsAConfirmationWithoutASavedCode() {
        when(verifications.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirmVerificationCode(EMAIL, "123456"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage(MessageConstant.UserVerification.CODE_INVALID);
        assertThat(user.isVerifyUser()).isFalse();
        verifyNoInteractions(users);
    }

    @Test
    void rejectsAnExpiredCodeEvenIfItMatches() {
        savedCode(LocalDateTime.now().minusMinutes(1));

        assertThatThrownBy(() -> service.confirmVerificationCode(EMAIL, "123456"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(MessageConstant.UserVerification.CODE_EXPIRED);
        assertThat(user.isVerifyUser()).isFalse();
        verifyNoInteractions(users);
    }

    @Test
    void rejectsTheWrongCodeBeforeExpiry() {
        savedCode(LocalDateTime.now().plusMinutes(1));

        assertThatThrownBy(() -> service.confirmVerificationCode(EMAIL, "654321"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(MessageConstant.UserVerification.CODE_INVALID);
        assertThat(user.isVerifyUser()).isFalse();
        verifyNoInteractions(users);
    }

    @Test
    void verifiesAndSavesTheUserWhenTheCodeMatches() {
        savedCode(LocalDateTime.now().plusMinutes(1));

        assertThat(service.confirmVerificationCode(EMAIL, "123456").getMessage())
                .isEqualTo(MessageConstant.UserVerification.VERIFIED);
        assertThat(user.isVerifyUser()).isTrue();
        verify(users).save(user);
        verifyNoInteractions(mailSender);
    }

    private void savedCode(LocalDateTime expiration) {
        var verification = new UserVerificationEntity();
        verification.setVerificationCode("123456");
        verification.setExpiryTime(expiration);
        when(verifications.findByUserId(USER_ID)).thenReturn(Optional.of(verification));
    }
}
