package com.example.hrms.modules.communication;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/communication/feed")
public class FeedPostController extends CrudController<FeedPost> {

    private final FeedPostRepository repository;

    public FeedPostController(FeedPostRepository repository, ObjectMapper objectMapper) {
        super(FeedPost.class, repository, objectMapper);
        this.repository = repository;
    }

    @PostMapping("/{id}/like")
    public FeedPost like(@PathVariable Long id) {
        FeedPost post = require(id);
        post.setLikeCount((post.getLikeCount() == null ? 0 : post.getLikeCount()) + 1);
        return repository.save(post);
    }
}
