package com.louiekury.board.post.application.updatepost;

import com.louiekury.board.post.application.model.PostDetailResult;
import com.louiekury.board.post.application.PostOwnership;
import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.port.out.CreatePostMediaPort;
import com.louiekury.board.post.application.port.out.ManagePostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class UpdatePostService implements UpdatePostUseCase {
    private final ManagePostPort posts;
    private final CreatePostMediaPort media;

    private final TransactionTemplate transaction;

    @Override
    public PostDetailResult updatePost(String id, AuthorResult author, String authorization, UpdatePostCommand command) {
        if (!posts.getOwner(id).equals(author.getMemberId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (!command.isValid()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        }
        if (command.isEmpty()) {
            throw new BusinessException(ErrorCode.EMPTY_UPDATE);
        }
        String title = command.getTitle();
        String content = command.getContent();
        if (title != null && (title.isBlank() || title.codePointCount(0, title.length()) > 200) ||
                content != null && (content.isBlank() || content.getBytes(StandardCharsets.UTF_8).length > 65535)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        }
        List<String> mediaIds = command.getMediaIds();
        if (mediaIds.stream().anyMatch(String::isBlank) || new HashSet<>(mediaIds).size() != mediaIds.size()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        }
        if (!mediaIds.isEmpty()) {
            media.createPostAttachments(authorization, mediaIds);
        }
        // 미디어 응답을 기다리는 동안에는 글을 잠그지 않는다. 그사이 글이 삭제됐을 수 있으므로 잠금 후 다시 확인한다.
        return transaction.execute(status -> {
            PostOwnership.checkOwner(posts, id, author);
            posts.updatePost(id, title, content);
            return posts.getPost(id, author);
        });
    }
}
