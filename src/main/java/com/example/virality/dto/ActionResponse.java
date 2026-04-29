package com.example.virality.dto;

public class ActionResponse {

    private String message;
    private Long postId;
    private Long viralityScore;

    public ActionResponse() {
    }

    public ActionResponse(String message, Long postId, Long viralityScore) {
        this.message = message;
        this.postId = postId;
        this.viralityScore = viralityScore;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Long getPostId() {
        return postId;
    }

    public void setPostId(Long postId) {
        this.postId = postId;
    }

    public Long getViralityScore() {
        return viralityScore;
    }

    public void setViralityScore(Long viralityScore) {
        this.viralityScore = viralityScore;
    }
}
