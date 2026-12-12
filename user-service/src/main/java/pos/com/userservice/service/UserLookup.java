package pos.com.userservice.service;

import org.springframework.stereotype.Component;
import pos.com.common.constant.MessageConstant;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.userservice.entity.UserEntity;
import pos.com.userservice.repository.UserRepository;

@Component
class UserLookup {

    private final UserRepository userRepository;

    UserLookup(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    UserEntity requireActive(Long id) {
        return userRepository.findById(id)
                .filter(user -> !user.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.User.NOT_FOUND));
    }

    UserEntity requireActiveForUpdate(Long id) {
        return userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException(MessageConstant.User.NOT_FOUND));
    }

    UserEntity requireActiveByEmailForUpdate(String email) {
        return userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .orElseThrow(() -> new NotFoundException(MessageConstant.User.NOT_FOUND));
    }
}
