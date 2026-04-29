package com.example.virality.controller;

import com.example.virality.dto.ActionResponse;
import com.example.virality.dto.CommentResponse;
import com.example.virality.dto.CreateCommentRequest;
import com.example.virality.dto.CreatePostRequest;
import com.example.virality.dto.LikePostRequest;
import com.example.virality.dto.PostResponse;
import com.example.virality.service.PostService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    public ResponseEntity<PostResponse> createPost(@Valid @RequestBody CreatePostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.createPost(request));
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<CommentResponse> addComment(@PathVariable Long postId,
                                                      @Valid @RequestBody CreateCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.addComment(postId, request));
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<ActionResponse> likePost(@PathVariable Long postId,
                                                   @Valid @RequestBody LikePostRequest request) {
        return ResponseEntity.ok(postService.likePost(postId, request));
    }
}
