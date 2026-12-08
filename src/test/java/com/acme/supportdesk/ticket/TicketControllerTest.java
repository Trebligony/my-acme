package com.acme.supportdesk.ticket;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.acme.supportdesk.support.MutableClock;
import com.acme.supportdesk.support.TestClockConfig;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
@Transactional
class TicketControllerTest {

    @Autowired MockMvc mvc;
    @Autowired MutableClock clock;

    /** The clock bean is shared by every test in the run, so put it back to START each time. */
    @BeforeEach
    void resetClock() {
        clock.setInstant(TestClockConfig.START);
    }

    private static final String NEW_TICKET = """
            {"title": "Export is slow", "description": "Takes 10 minutes.",
             "customerEmail": "ops@customer.example", "priority": "P1"}
            """;

    @Test
    void createReturns201WithLocationAndSlaDeadline() throws Exception {
        mvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content(NEW_TICKET))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-02T09:00:00Z"))
                .andExpect(jsonPath("$.slaDeadline").value("2026-11-02T13:00:00Z"));
    }

    @Test
    void createRejectsMissingFields() throws Exception {
        mvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.length()").value(4));
    }

    @Test
    void unknownTicketReturns404() throws Exception {
        mvc.perform(get("/api/tickets/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.details[0]").value("Ticket 9999 not found"));
    }

    @Test
    void listCanFilterByStatus() throws Exception {
        mvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content(NEW_TICKET));

        mvc.perform(get("/api/tickets").param("status", "OPEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/tickets").param("status", "CLOSED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void overdueReturns200WithAnEmptyListWhenNothingIsOverdue() throws Exception {
        mvc.perform(get("/api/tickets/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void overdueListsABreachedTicketWithExactlyTheSevenFields() throws Exception {
        mvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content(NEW_TICKET));
        clock.advance(Duration.ofHours(5));

        mvc.perform(get("/api/tickets/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].length()").value(7))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].title").value("Export is slow"))
                .andExpect(jsonPath("$[0].priority").value("P1"))
                .andExpect(jsonPath("$[0].status").value("OPEN"))
                .andExpect(jsonPath("$[0].assigneeName").value(nullValue()))
                .andExpect(jsonPath("$[0].slaDeadline").value("2026-11-02T13:00:00Z"))
                .andExpect(jsonPath("$[0].hoursOverdue").value(1));
    }
}
