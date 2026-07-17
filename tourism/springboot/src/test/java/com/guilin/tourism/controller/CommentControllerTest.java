package com.guilin.tourism.controller;

import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.Comment;
import com.guilin.tourism.mapper.CommentMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CommentControllerTest {
    @Test
    void ownerCanEditRejectedReviewAndResubmit() {
        CommentMapper mapper = mock(CommentMapper.class);
        Comment existing = comment(1L, 7L, 2, "旧内容", 2);
        when(mapper.selectById(1L)).thenReturn(existing);
        CommentController controller = controller(mapper);
        MockHttpServletRequest request = request(7L);
        Comment input = comment(1L, null, null, "修改后的评价", 5);

        Result<?> result = controller.updateRejected(input, request);

        assertEquals(200, result.getCode());
        assertEquals(0, existing.getStatus());
        assertEquals("修改后的评价", existing.getContent());
        assertEquals(5, existing.getRating());
        verify(mapper).updateById(existing);
    }

    @Test
    void anotherUserCannotEditRejectedReview() {
        CommentMapper mapper = mock(CommentMapper.class);
        when(mapper.selectById(1L)).thenReturn(comment(1L, 8L, 2, "内容", 3));
        CommentController controller = controller(mapper);

        Result<?> result = controller.updateRejected(
                comment(1L, null, null, "恶意修改", 5), request(7L));

        assertEquals(403, result.getCode());
        verify(mapper, never()).updateById(org.mockito.ArgumentMatchers.any(Comment.class));
    }

    private CommentController controller(CommentMapper mapper) {
        CommentController controller = new CommentController();
        ReflectionTestUtils.setField(controller, "mapper", mapper);
        return controller;
    }

    private MockHttpServletRequest request(Long userId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("userId", userId);
        request.setAttribute("role", "user");
        return request;
    }

    private Comment comment(Long id, Long userId, Integer status, String content, Integer rating) {
        Comment comment = new Comment();
        comment.setId(id);
        comment.setUserId(userId);
        comment.setStatus(status);
        comment.setContent(content);
        comment.setRating(rating);
        return comment;
    }
}
