package com.example.virality.service;

import com.example.virality.dto.ActionResponse;
import com.example.virality.dto.CommentResponse;
import com.example.virality.dto.CreateCommentRequest;
import com.example.virality.dto.CreatePostRequest;
import com.example.virality.dto.LikePostRequest;
import com.example.virality.dto.PostResponse;
import com.example.virality.entity.AuthorType;
import com.example.virality.entity.Comment;
import com.example.virality.entity.Post;
import com.example.virality.exception.GuardrailViolationException;
import com.example.virality.exception.ResourceNotFoundException;
import com.example.virality.exception.TooManyRequestsException;
import com.example.virality.repository.CommentRepository;
import com.example.virality.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostService {

    private static final long BOT_REPLY_POINTS = 1;
    private static final long HUMAN_LIKE_POINTS = 20;
    private static final long HUMAN_COMMENT_POINTS = 50;

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final ActorValidationService actorValidationService;
    private final RedisGuardrailService redisGuardrailService;
    private final NotificationService notificationService;

    public PostService(PostRepository postRepository,
                       CommentRepository commentRepository,
                       ActorValidationService actorValidationService,
                       RedisGuardrailService redisGuardrailService,
                       NotificationService notificationService) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.actorValidationService = actorValidationService;
        this.redisGuardrailService = redisGuardrailService;
        this.notificationService = notificationService;
    }

    @Transactional
    public PostResponse createPost(CreatePostRequest request) {
        actorValidationService.validateAuthor(request.getAuthorId(), request.getAuthorType());

        Post post = new Post();
        post.setAuthorId(request.getAuthorId());
        post.setAuthorType(request.getAuthorType());
        post.setContent(request.getContent());

        Post saved = postRepository.save(post);
        return mapPost(saved);
    }

    @Transactional
    public CommentResponse addComment(Long postId, CreateCommentRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post with id " + postId + " not found"));

        actorValidationService.validateAuthor(request.getAuthorId(), request.getAuthorType());

        if (!redisGuardrailService.isDepthAllowed(request.getDepthLevel())) {
            throw new GuardrailViolationException("depthLevel cannot be more than 20");
        }

        if (request.getAuthorType() == AuthorType.BOT) {
            if (!redisGuardrailService.tryIncrementBotCount(postId)) {
                throw new TooManyRequestsException("Maximum 100 bot replies allowed per post");
            }

            // Cooldown blocks repeated bot->human interaction for 10 minutes.
            Long targetHumanId = post.getAuthorType() == AuthorType.USER ? post.getAuthorId() : null;
            if (targetHumanId != null && !redisGuardrailService.tryAcquireBotHumanCooldown(request.getAuthorId(), targetHumanId)) {
                throw new TooManyRequestsException("Cooldown active for bot-human interaction");
            }
        }

        Comment comment = new Comment();
        comment.setPost(post);
        comment.setAuthorId(request.getAuthorId());
        comment.setAuthorType(request.getAuthorType());
        comment.setContent(request.getContent());
        comment.setDepthLevel(request.getDepthLevel());

        Comment saved = commentRepository.save(comment);

        long score = request.getAuthorType() == AuthorType.BOT
                ? redisGuardrailService.incrementViralityScore(postId, BOT_REPLY_POINTS)
                : redisGuardrailService.incrementViralityScore(postId, HUMAN_COMMENT_POINTS);

        if (request.getAuthorType() == AuthorType.BOT && post.getAuthorType() == AuthorType.USER) {
            notificationService.notifyUser(post.getAuthorId(), "Bot " + request.getAuthorId() + " interacted on your post");
        }

        CommentResponse response = mapComment(saved);
        response.setViralityScore(score);
        return response;
    }

    @Transactional
    public ActionResponse likePost(Long postId, LikePostRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post with id " + postId + " not found"));
        actorValidationService.validateUser(request.getUserId());

        long score = redisGuardrailService.incrementViralityScore(postId, HUMAN_LIKE_POINTS);

        if (post.getAuthorType() == AuthorType.USER && !post.getAuthorId().equals(request.getUserId())) {
            notificationService.notifyUser(post.getAuthorId(), "User " + request.getUserId() + " liked your post");
        }

        return new ActionResponse("Post liked successfully", postId, score);
    }

    private PostResponse mapPost(Post post) {
        PostResponse response = new PostResponse();
        response.setId(post.getId());
        response.setAuthorId(post.getAuthorId());
        response.setAuthorType(post.getAuthorType().name());
        response.setContent(post.getContent());
        response.setCreatedAt(post.getCreatedAt());
        return response;
    }

    private CommentResponse mapComment(Comment comment) {
        CommentResponse response = new CommentResponse();
        response.setId(comment.getId());
        response.setPostId(comment.getPost().getId());
        response.setAuthorId(comment.getAuthorId());
        response.setAuthorType(comment.getAuthorType().name());
        response.setContent(comment.getContent());
        response.setDepthLevel(comment.getDepthLevel());
        response.setCreatedAt(comment.getCreatedAt());
        return response;
    }
}
