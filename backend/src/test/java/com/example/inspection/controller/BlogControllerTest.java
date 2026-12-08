package com.example.inspection.controller;

import com.example.inspection.mapper.BlogPostMapper;
import com.example.inspection.model.BlogPost;
import com.example.inspection.service.LocalImageStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BlogControllerTest {
    private BlogPostMapper postMapper;
    private LocalImageStorage imageStorage;
    private BlogController controller;

    @BeforeEach
    void setUp() {
        postMapper = mock(BlogPostMapper.class);
        imageStorage = mock(LocalImageStorage.class);
        controller = new BlogController(postMapper, imageStorage);
    }

    @Test
    void authenticatedOperatorCanPublish() throws Exception {
        assertEquals(HttpStatus.OK,
                controller.create("title", "summary", "content", null, operator("alice")).getStatusCode());
        verify(postMapper).insert(any(BlogPost.class));
    }

    @Test
    void operatorCannotEditAnotherAuthorsPost() throws Exception {
        when(postMapper.findById(1L)).thenReturn(Optional.of(postBy("bob")));

        assertEquals(HttpStatus.FORBIDDEN,
                controller.update(1L, "title", "", "content", false, null, operator("alice")).getStatusCode());
        verify(postMapper, never()).update(any(BlogPost.class));
    }

    @Test
    void operatorCanEditAndDeleteOwnPost() throws Exception {
        when(postMapper.findById(1L)).thenReturn(Optional.of(postBy("alice")));

        assertEquals(HttpStatus.OK,
                controller.update(1L, "title", "", "content", false, null, operator("alice")).getStatusCode());
        assertEquals(HttpStatus.OK, controller.delete(1L, operator("alice")).getStatusCode());
        verify(postMapper).update(any(BlogPost.class));
        verify(postMapper).deleteById(1L);
    }

    @Test
    void operatorCannotDeleteAnotherAuthorsPost() {
        when(postMapper.findById(1L)).thenReturn(Optional.of(postBy("bob")));

        assertEquals(HttpStatus.FORBIDDEN, controller.delete(1L, operator("alice")).getStatusCode());
        verify(postMapper, never()).deleteById(1L);
    }

    @Test
    void adminCanEditAndDeleteAnyPost() throws Exception {
        when(postMapper.findById(1L)).thenReturn(Optional.of(postBy("alice")));
        Authentication admin = authentication("admin", "ROLE_ADMIN");

        assertEquals(HttpStatus.OK,
                controller.update(1L, "title", "", "content", false, null, admin).getStatusCode());
        assertEquals(HttpStatus.OK, controller.delete(1L, admin).getStatusCode());
        verify(postMapper).deleteById(1L);
    }

    @Test
    void returnsPaginatedSummariesWhenPageParametersProvided() {
        BlogPost summary = postBy("alice");
        when(postMapper.findPageSummaries(10, 10)).thenReturn(List.of(summary));
        when(postMapper.count()).thenReturn(25L);

        Object response = controller.list(2, 10);
        java.util.Map<?, ?> body = (java.util.Map<?, ?>) response;

        assertEquals(List.of(summary), body.get("items"));
        assertEquals(2, body.get("page"));
        assertEquals(10, body.get("size"));
        assertEquals(25L, body.get("total"));
        assertEquals(true, body.get("hasMore"));
    }

    @Test
    void multipartPostAndPutCanBothUpdateAPost() throws Exception {
        when(postMapper.findById(1L)).thenReturn(Optional.of(postBy("alice")));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(multipart("/api/blog-posts/1")
                        .param("title", "title")
                        .param("content", "content")
                        .principal(operator("alice")))
                .andExpect(status().isOk());

        MockMultipartHttpServletRequestBuilder put = multipart("/api/blog-posts/1");
        put.with(request -> {
            request.setMethod("PUT");
            return request;
        });
        mockMvc.perform(put
                        .param("title", "title")
                        .param("content", "content")
                        .principal(operator("alice")))
                .andExpect(status().isOk());
    }

    private BlogPost postBy(String author) {
        BlogPost post = new BlogPost();
        post.setId(1L);
        post.setAuthor(author);
        return post;
    }

    private Authentication operator(String username) {
        return authentication(username, "ROLE_USER");
    }

    private Authentication authentication(String username, String role) {
        return new UsernamePasswordAuthenticationToken(
                username, null, List.of(new SimpleGrantedAuthority(role)));
    }
}
