package pos.com.userservice.service;

import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.common.exception.httpstatus.TemporaryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import pos.com.userservice.constant.UserServiceConstant;
import pos.com.userservice.entity.UserEntity;
import pos.com.userservice.entity.UserVerificationEntity;
import pos.com.userservice.repository.UserRepository;
import pos.com.userservice.repository.UserVerificationRepository;
import pos.com.common.service.BaseService;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class UserVerificationService extends BaseService {

    private static final Logger log = LoggerFactory.getLogger(UserVerificationService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserVerificationRepository userVerificationRepository;
    private final UserRepository userRepository;
    private final UserLookup userLookup;
    private final JavaMailSender mailSender;
    private final String senderAddress;

    public UserVerificationService(
            UserVerificationRepository userVerificationRepository,
            UserRepository userRepository,
            UserLookup userLookup,
            JavaMailSender mailSender,
            @Value("${app.verification.mail-from}") String senderAddress
    ) {
        this.userVerificationRepository = userVerificationRepository;
        this.userRepository = userRepository;
        this.userLookup = userLookup;
        this.mailSender = mailSender;
        this.senderAddress = StringUtils.hasText(senderAddress) ? senderAddress : "no-reply@localhost";
    }

    @Transactional
    public StructureRS requestVerificationCode(String email) {
        UserEntity user = userLookup.requireActiveByEmailForUpdate(email);
        if (user.isVerifyUser()) {
            return response(HttpStatus.OK, MessageConstant.UserVerification.VERIFIED);
        }
        UserVerificationEntity verification = userVerificationRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UserVerificationEntity created = new UserVerificationEntity();
                    created.setUser(user);
                    return created;
                });

        verification.setVerificationCode(generateCode());
        verification.setExpiryTime(LocalDateTime.now().plusMinutes(UserServiceConstant.VERIFICATION_CODE_TTL_MINUTES));
        userVerificationRepository.saveAndFlush(verification);
        sendVerificationCode(user.getEmail(), verification.getVerificationCode());
        return response(HttpStatus.OK, MessageConstant.UserVerification.CODE_SENT, null);
    }

    @Transactional
    public StructureRS confirmVerificationCode(String email, String code) {
        UserEntity user = userLookup.requireActiveByEmailForUpdate(email);
        if (user.isVerifyUser()) {
            return response(HttpStatus.OK, MessageConstant.UserVerification.VERIFIED);
        }
        UserVerificationEntity verification = userVerificationRepository.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException(MessageConstant.UserVerification.CODE_INVALID));

        if (!verification.getExpiryTime().isAfter(LocalDateTime.now())) {
            throw new BadRequestException(MessageConstant.UserVerification.CODE_EXPIRED);
        }
        if (!verification.getVerificationCode().equals(code)) {
            throw new BadRequestException(MessageConstant.UserVerification.CODE_INVALID);
        }

        user.setVerifyUser(true);
        userRepository.save(user);

        return response(HttpStatus.OK, MessageConstant.UserVerification.VERIFIED, null);
    }

    private String generateCode() {
        int code = RANDOM.nextInt((int) Math.pow(10, UserServiceConstant.VERIFICATION_CODE_LENGTH));
        return String.format(Locale.ROOT, "%0" + UserServiceConstant.VERIFICATION_CODE_LENGTH + "d", code);
    }

    private void sendVerificationCode(String email, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderAddress);
        message.setTo(email);
        message.setSubject("Your POS account verification code");
        message.setText("Your verification code is " + code + ". It expires in "
                + UserServiceConstant.VERIFICATION_CODE_TTL_MINUTES + " minutes.");
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            if (ex instanceof MailAuthenticationException) {
                log.warn("Verification email failed because the SMTP server rejected authentication");
            } else {
                log.warn("Verification email delivery failed ({}, cause: {})",
                        ex.getClass().getSimpleName(), ex.getMostSpecificCause().getClass().getSimpleName());
            }
            TemporaryException failure = new TemporaryException("Could not send the verification email");
            failure.initCause(ex);
            throw failure;
        }
    }
}
