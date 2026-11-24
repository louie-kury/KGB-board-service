package com.louiekury.board.post.application.createpost;

import com.louiekury.board.post.application.model.PostResult;
import com.louiekury.board.post.application.port.out.CreatePostMediaPort;
import com.louiekury.board.post.application.port.out.CreatePostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CreatePostService implements CreatePostUseCase {

    private final CreatePostPort createPostPort;
    private final CreatePostMediaPort createPostMediaPort;
    private final CreatePostTransaction transaction;

    @Override
    public PostResult createPost(CreatePostCommand command, String authorization) {
        validate(command);
        if (!command.getMediaIds().isEmpty()) {
            Optional<PostResult> previous = createPostPort.getPreviousPost(command);
            if (previous.isPresent()) {
                return previous.get();
            }
            createPostMediaPort.createPostAttachments(authorization, command.getMediaIds());
        }
        return transaction.createPost(command);
    }

    private void validate(CreatePostCommand command) {
        List<String> mediaIds = command.getMediaIds();
        if (blank(command.getKey()) || blank(command.getBoardId()) || blank(command.getCategoryId())
                || blank(command.getTitle()) || blank(command.getContent())
                || command.getBoardId().length() > 36 || command.getCategoryId().length() > 36
                || command.getTitle().codePointCount(0, command.getTitle().length()) > 200
                || command.getContent().getBytes(StandardCharsets.UTF_8).length > 65535
                || mediaIds.stream().anyMatch(this::blank) || new HashSet<>(mediaIds).size() != mediaIds.size()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        }
    }

    private boolean blank(String text) {
        return text == null || text.isBlank();
    }
}
