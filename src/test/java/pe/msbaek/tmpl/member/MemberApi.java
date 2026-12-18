package pe.msbaek.tmpl.member;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/// Protocol Driver (Dave Farley's Four Layer): the only place tests touch HTTP.
/// Tests say what they do in domain terms ("get member 1"); how it is done over the wire
/// (paths, MockMvc, status codes) lives here. Cucumber Steps, when added, delegate here too.
class MemberApi {

    private final MockMvc mockMvc;

    MemberApi(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    String getMember(Long id) throws Exception {
        return bodyOf(getMember(id, HttpStatus.OK));
    }

    String getMemberExpectingNotFound(Long id) throws Exception {
        return getProblem(id, HttpStatus.NOT_FOUND);
    }

    /// The raw id is expanded into the URI template and encoded, so a value that is not a number reaches the server.
    String getMemberExpectingBadRequest(String rawId) throws Exception {
        return getProblem(rawId, HttpStatus.BAD_REQUEST);
    }

    /// The 404 and 400 these helpers request are ProblemDetail (RFC 9457), so their content type is pinned here.
    private String getProblem(Object id, HttpStatus expected) throws Exception {
        return bodyOf(getMember(id, expected)
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)));
    }

    private ResultActions getMember(Object id, HttpStatus expected) throws Exception {
        return mockMvc.perform(get("/members/{id}", id))
                .andExpect(status().is(expected.value()));
    }

    private static String bodyOf(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
