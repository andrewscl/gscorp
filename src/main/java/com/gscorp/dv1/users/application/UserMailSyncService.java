package com.gscorp.dv1.users.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gscorp.dv1.users.infrastructure.User;
import com.gscorp.dv1.users.infrastructure.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserMailSyncService {

    private final UserRepository userRepository;

    @Transactional
    public boolean syncMail(User user, String employeeMail) {
        if (user == null || employeeMail == null || employeeMail.isEmpty()) return false;

        String mail = employeeMail.trim();
        if (mail.equalsIgnoreCase(user.getMail())) return false;
        if (userRepository.existsByMailIgnoreCaseAndIdNot(mail, user.getId())) {
            throw new IllegalArgumentException("El correo " + mail + " ya está en uso por otro usuario.");
        }
        user.setMail(mail);
        userRepository.save(user);
        return true;
    }
    
}
