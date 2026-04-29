package com.example.virality.service;

import com.example.virality.entity.AuthorType;
import com.example.virality.exception.ResourceNotFoundException;
import com.example.virality.repository.BotRepository;
import com.example.virality.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class ActorValidationService {

    private final UserRepository userRepository;
    private final BotRepository botRepository;

    public ActorValidationService(UserRepository userRepository, BotRepository botRepository) {
        this.userRepository = userRepository;
        this.botRepository = botRepository;
    }

    public void validateAuthor(Long authorId, AuthorType authorType) {
        boolean exists = switch (authorType) {
            case USER -> userRepository.existsById(authorId);
            case BOT -> botRepository.existsById(authorId);
        };
        if (!exists) {
            throw new ResourceNotFoundException(authorType + " with id " + authorId + " not found");
        }
    }

    public void validateUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User with id " + userId + " not found");
        }
    }
}
