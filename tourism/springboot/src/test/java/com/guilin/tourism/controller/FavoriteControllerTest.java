package com.guilin.tourism.controller;

import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.Favorite;
import com.guilin.tourism.mapper.FavoriteMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FavoriteControllerTest {
    @Test
    void statusReturnsCurrentGuideFavoriteCount() {
        FavoriteMapper mapper = mock(FavoriteMapper.class);
        when(mapper.selectOne(any())).thenReturn(null);
        when(mapper.selectCount(any())).thenReturn(6L);
        FavoriteController controller = controller(mapper);

        Result<?> result = controller.status(12L, "guide", request(7L));
        Map<?, ?> state = (Map<?, ?>) result.getData();

        assertFalse((Boolean) state.get("favorited"));
        assertEquals(6L, state.get("count"));
    }

    @Test
    void userCannotDeleteAnotherUsersFavorite() {
        FavoriteMapper mapper = mock(FavoriteMapper.class);
        Favorite favorite = new Favorite();
        favorite.setId(2L);
        favorite.setUserId(8L);
        when(mapper.selectById(2L)).thenReturn(favorite);
        FavoriteController controller = controller(mapper);

        Result<?> result = controller.delete(2L, request(7L));

        assertEquals(403, result.getCode());
        verify(mapper, never()).deleteById(2L);
    }

    private FavoriteController controller(FavoriteMapper mapper) {
        FavoriteController controller = new FavoriteController();
        ReflectionTestUtils.setField(controller, "mapper", mapper);
        return controller;
    }

    private MockHttpServletRequest request(Long userId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("userId", userId);
        request.setAttribute("role", "user");
        return request;
    }
}
