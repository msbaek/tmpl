package pe.msbaek.tmpl.member;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
        return getMember(id, HttpStatus.OK);
    }

    String getMemberExpectingNotFound(Long id) throws Exception {
        return getMember(id, HttpStatus.NOT_FOUND);
    }

    /// The raw id goes into the path variable as is, so a value that is not a number reaches the server.
    String getMemberExpectingBadRequest(String rawId) throws Exception {
        return getMember(rawId, HttpStatus.BAD_REQUEST);
    }

    private String getMember(Object id, HttpStatus expected) throws Exception {
        return mockMvc.perform(get("/members/{id}", id))
                .andExpect(status().is(expected.value()))
                .andReturn().getResponse().getContentAsString();
    }
}
