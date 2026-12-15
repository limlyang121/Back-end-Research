package com.myapp.restapi.researchconference.Security;

import com.myapp.restapi.researchconference.DAO.Interface.BidDAO;
import com.myapp.restapi.researchconference.DAO.Interface.BlacklistDAO;
import com.myapp.restapi.researchconference.DAO.Interface.PaperDAO;
import com.myapp.restapi.researchconference.DAO.Interface.ReviewDAO;
import com.myapp.restapi.researchconference.DAO.Interface.ReviewerDAO;
import com.myapp.restapi.researchconference.DAO.Interface.UserRepo;
import com.myapp.restapi.researchconference.Restservice.Google.GoogleDriveService;
import com.myapp.restapi.researchconference.Util.JwtUtil;
import com.myapp.restapi.researchconference.entity.Admin.Role;
import com.myapp.restapi.researchconference.entity.Admin.User;
import com.myapp.restapi.researchconference.entity.Admin.Userdetails;
import com.myapp.restapi.researchconference.entity.Bid.Bid;
import com.myapp.restapi.researchconference.entity.CustomUserDetails;
import com.myapp.restapi.researchconference.entity.Paper.Paper;
import com.myapp.restapi.researchconference.entity.Review.BlacklistPaper;
import com.myapp.restapi.researchconference.entity.Review.Review;
import com.myapp.restapi.researchconference.entity.Review.Reviewer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Role and ownership checks: a wrong role gets 403, a non-owner gets 403, the right user still works.
 * The DAOs are mocked (no database). The caller's ID comes from a real test JWT, read by the
 * controllers through GetDataFromJWT exactly as in production.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthorizationTest {

    // Same IDs as the demo seed data
    private static final int ADMIN = 1;
    private static final int AUTHOR = 2;
    private static final int REVIEWER = 3;
    private static final int CONFERENCE = 4;
    private static final int OTHER_REVIEWER = 5;
    private static final int OTHER_AUTHOR = 7;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtUtil jwtUtil;

    @MockBean
    private GoogleDriveService googleDriveService;
    @MockBean
    private UserRepo userRepo;
    @MockBean
    private PaperDAO paperDAO;
    @MockBean
    private BidDAO bidDAO;
    @MockBean
    private ReviewDAO reviewDAO;
    @MockBean
    private ReviewerDAO reviewerDAO;
    @MockBean
    private BlacklistDAO blacklistDAO;

    // ---------- Wrong role (items 1-8) ----------

    @ParameterizedTest(name = "{0} {1} as {2} -> 403")
    @CsvSource({
            "DELETE, /api/users/10,          AUTHOR",
            "PATCH,  /api/publish/ready/1,   ADMIN",
            "PATCH,  /api/publish/accept/1,  AUTHOR",
            "PATCH,  /api/publish/reject/1,  REVIEWER",
            "POST,   /api/reviews,           AUTHOR",
            "POST,   /api/reviews,           CONFERENCE",
            "PUT,    /api/reviews,           AUTHOR",
            "PUT,    /api/reviews,           CONFERENCE",
            "PATCH,  /api/bids/accept/12,    REVIEWER",
            "PATCH,  /api/bids/reject/12,    REVIEWER",
            "PATCH,  /api/bids/cancel/12,    REVIEWER",
            "PUT,    /api/papers/1,          REVIEWER",
            "PUT,    /api/papers/1,          CONFERENCE",
            "DELETE, /api/bids/12,           AUTHOR",
            "POST,   /api/bids,              AUTHOR",
            "POST,   /api/blacklist,         CONFERENCE",
            "DELETE, /api/blacklist,         AUTHOR",
            "GET,    /api/papers/1/review,   AUTHOR",
            "GET,    /api/papers/1/review,   REVIEWER",
            "GET,    /api/reviews/ready/1,   AUTHOR",
            "GET,    /api/reviews/ready/1,   REVIEWER",
    })
    void wrongRoleIsForbidden(String method, String path, String role) throws Exception {
        mvc.perform(as(request(HttpMethod.valueOf(method), path).content("{}"), role, 99))
                .andExpect(status().isForbidden());
    }

    // ---------- 1. DELETE /api/users/{userID} ----------

    @Test
    void demoUsersCannotBeDeleted() throws Exception {
        mvc.perform(as(delete("/api/users/3"), "ADMIN", ADMIN)).andExpect(status().isForbidden());
        verify(userRepo, never()).delete(anyInt());
    }

    @Test
    void adminCanStillDeleteOtherUsers() throws Exception {
        mvc.perform(as(delete("/api/users/10"), "ADMIN", ADMIN)).andExpect(status().isOk());
        verify(userRepo).delete(10);
    }

    // ---------- 2. /api/publish/** needs at least 5 reviews ----------

    @ParameterizedTest
    @ValueSource(strings = {"ready", "accept", "reject"})
    void paperWithFewerThanFiveReviewsIsForbidden(String action) throws Exception {
        when(paperDAO.findPaperByID(1)).thenReturn(Optional.of(paper(1, AUTHOR, 4)));

        mvc.perform(as(patch("/api/publish/" + action + "/1"), "CONFERENCE", CONFERENCE))
                .andExpect(status().isForbidden());
        verify(paperDAO, never()).readyPaper(anyInt());
        verify(paperDAO, never()).acceptPaper(anyInt());
        verify(paperDAO, never()).rejectPaper(anyInt());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ready", "accept", "reject"})
    void paperWithFiveReviewsCanBePublished(String action) throws Exception {
        when(paperDAO.findPaperByID(1)).thenReturn(Optional.of(paper(1, AUTHOR, 5)));
        when(paperDAO.readyPaper(1)).thenReturn(true);
        when(paperDAO.acceptPaper(1)).thenReturn(true);
        when(paperDAO.rejectPaper(1)).thenReturn(true);
        when(blacklistDAO.deleteBlackListAssociatedWithSpecifiedPaperID(1)).thenReturn(true);
        when(bidDAO.deleteRejectedBidOncePaperPublish(1)).thenReturn(true);

        mvc.perform(as(patch("/api/publish/" + action + "/1"), "CONFERENCE", CONFERENCE))
                .andExpect(status().isOk());
    }

    @Test
    void unknownPaperCannotBePublished() throws Exception {
        when(paperDAO.findPaperByID(1)).thenReturn(Optional.empty());

        mvc.perform(as(patch("/api/publish/accept/1"), "CONFERENCE", CONFERENCE))
                .andExpect(status().isNotFound());
    }

    // ---------- 3. POST and PUT /api/reviews ----------

    private static final String NEW_REVIEW = "{\"bid\":{\"bidID\":12},\"rate\":4,\"comment\":\"Good\"}";
    private static final String CHANGED_REVIEW = "{\"reviewID\":7,\"rate\":5,\"comment\":\"Changed\"}";

    @Test
    void reviewerCannotReviewAnotherReviewersBid() throws Exception {
        when(bidDAO.findBidByID(12)).thenReturn(Optional.of(bid(12, OTHER_REVIEWER, "Accept")));

        mvc.perform(as(post("/api/reviews").content(NEW_REVIEW), "REVIEWER", REVIEWER))
                .andExpect(status().isForbidden());
        verify(reviewDAO, never()).addReview(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Pending", "Reject", "Complete"})
    void reviewerCannotReviewABidThatIsNotAccepted(String bidStatus) throws Exception {
        when(bidDAO.findBidByID(12)).thenReturn(Optional.of(bid(12, REVIEWER, bidStatus)));

        mvc.perform(as(post("/api/reviews").content(NEW_REVIEW), "REVIEWER", REVIEWER))
                .andExpect(status().isForbidden());
        verify(reviewDAO, never()).addReview(any());
    }

    @Test
    void reviewerCanReviewTheirOwnAcceptedBid() throws Exception {
        when(bidDAO.findBidByID(12)).thenReturn(Optional.of(bid(12, REVIEWER, "Accept")));
        when(reviewDAO.addReview(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(bidDAO.completeBid(12)).thenReturn(true);

        mvc.perform(as(post("/api/reviews").content(NEW_REVIEW), "REVIEWER", REVIEWER))
                .andExpect(status().isOk());
        verify(paperDAO).increaseReviewTimes(1);
    }

    @Test
    void reviewerCannotUpdateAnotherReviewersReview() throws Exception {
        when(reviewDAO.findReviewByID(7)).thenReturn(Optional.of(review(7, bid(12, OTHER_REVIEWER, "Complete"))));

        mvc.perform(as(put("/api/reviews").content(CHANGED_REVIEW), "REVIEWER", REVIEWER))
                .andExpect(status().isForbidden());
        verify(reviewDAO, never()).updateReview(any());
    }

    @Test
    void reviewerCanUpdateTheirOwnReview() throws Exception {
        when(reviewDAO.findReviewByID(7)).thenReturn(Optional.of(review(7, bid(12, REVIEWER, "Complete"))));
        when(reviewDAO.updateReview(any())).thenAnswer(invocation -> invocation.getArgument(0));

        mvc.perform(as(put("/api/reviews").content(CHANGED_REVIEW), "REVIEWER", REVIEWER))
                .andExpect(status().isOk());
    }

    // ---------- 4. PATCH /api/bids/accept|reject|cancel/{bidID} ----------

    @ParameterizedTest
    @ValueSource(strings = {"accept", "reject", "cancel"})
    void conferenceCanStillAllocateBids(String action) throws Exception {
        when(bidDAO.acceptBid(12)).thenReturn(true);
        when(bidDAO.rejectBid(12)).thenReturn(true);
        when(bidDAO.cancelBid(12)).thenReturn(true);

        mvc.perform(as(patch("/api/bids/" + action + "/12"), "CONFERENCE", CONFERENCE))
                .andExpect(status().isOk());
    }

    @Test
    void reviewerCannotAcceptTheirOwnBid() throws Exception {
        mvc.perform(as(patch("/api/bids/accept/12"), "REVIEWER", REVIEWER))
                .andExpect(status().isForbidden());
        verify(bidDAO, never()).acceptBid(anyInt());
    }

    // ---------- 5. PUT /api/papers/{paperID} ----------

    // Tries to move the paper to another author and another paper_info row
    private static final String PAPER_UPDATE =
            "{\"paperID\":1,\"paperInfo\":{\"paperID\":99,\"title\":\"New title\",\"description\":\"New\",\"authorID\":{\"id\":7}}}";

    @Test
    void authorCannotUpdateAnotherAuthorsPaper() throws Exception {
        when(paperDAO.findPaperByID(1)).thenReturn(Optional.of(paper(1, AUTHOR, 0)));

        mvc.perform(as(put("/api/papers/1").content(PAPER_UPDATE), "AUTHOR", OTHER_AUTHOR))
                .andExpect(status().isForbidden());
        verify(paperDAO, never()).updatePaper(any());
    }

    @Test
    void ownerCanUpdatePaperButNotItsAuthorOrInfoID() throws Exception {
        when(paperDAO.findPaperByID(1)).thenReturn(Optional.of(paper(1, AUTHOR, 0)));
        when(paperDAO.updatePaper(any())).thenAnswer(invocation -> invocation.getArgument(0));

        mvc.perform(as(put("/api/papers/1").content(PAPER_UPDATE), "AUTHOR", AUTHOR))
                .andExpect(status().isOk());

        ArgumentCaptor<Paper> saved = ArgumentCaptor.forClass(Paper.class);
        verify(paperDAO).updatePaper(saved.capture());
        assertThat(saved.getValue().getPaperInfo().getTitle()).isEqualTo("New title");
        assertThat(saved.getValue().getPaperInfo().getPaperID()).isEqualTo(1);
        assertThat(saved.getValue().getPaperInfo().getAuthorID().getId()).isEqualTo(AUTHOR);
    }

    // ---------- 6. DELETE /api/bids/{bidID} ----------

    @Test
    void reviewerCannotDeleteAnotherReviewersBid() throws Exception {
        when(bidDAO.findBidByID(12)).thenReturn(Optional.of(bid(12, REVIEWER, "Pending")));

        mvc.perform(as(delete("/api/bids/12"), "REVIEWER", OTHER_REVIEWER))
                .andExpect(status().isForbidden());
        verify(bidDAO, never()).deleteBid(anyInt());
    }

    @Test
    void reviewerCanDeleteTheirOwnBid() throws Exception {
        when(bidDAO.findBidByID(12)).thenReturn(Optional.of(bid(12, REVIEWER, "Pending")));
        when(bidDAO.deleteBid(12)).thenReturn(true);

        mvc.perform(as(delete("/api/bids/12"), "REVIEWER", REVIEWER))
                .andExpect(status().isOk());
    }

    @Test
    void conferenceCanDeleteAnyBid() throws Exception {
        when(bidDAO.findBidByID(12)).thenReturn(Optional.of(bid(12, REVIEWER, "Accept")));
        when(bidDAO.deleteBid(12)).thenReturn(true);

        mvc.perform(as(delete("/api/bids/12"), "CONFERENCE", CONFERENCE))
                .andExpect(status().isOk());
        verify(bidDAO).deleteBid(12);
    }

    // ---------- 7. Reviewer ID comes from the JWT, not the body ----------

    @Test
    void bidUsesTheCallersReviewerID() throws Exception {
        when(paperDAO.findPaperByID(4)).thenReturn(Optional.of(paper(4, AUTHOR, 0)));
        when(reviewerDAO.findByID(REVIEWER)).thenReturn(Optional.of(reviewer(REVIEWER)));
        when(reviewerDAO.findByID(OTHER_REVIEWER)).thenReturn(Optional.of(reviewer(OTHER_REVIEWER)));
        when(bidDAO.addBid(any())).thenAnswer(invocation -> invocation.getArgument(0));
        String body = "{\"bidID\":12,\"paper\":{\"paperID\":4},\"reviewer\":{\"reviewerID\":5},\"status\":\"Accept\"}";

        mvc.perform(as(post("/api/bids").content(body), "REVIEWER", REVIEWER))
                .andExpect(status().isOk());

        ArgumentCaptor<Bid> saved = ArgumentCaptor.forClass(Bid.class);
        verify(bidDAO).addBid(saved.capture());
        assertThat(saved.getValue().getReviewer().getReviewerID()).isEqualTo(REVIEWER);
        assertThat(saved.getValue().getBidID()).isZero();
        assertThat(saved.getValue().getStatus()).isEqualTo("Pending");
    }

    @Test
    void blacklistUsesTheCallersReviewerID() throws Exception {
        when(paperDAO.findPaperByID(4)).thenReturn(Optional.of(paper(4, AUTHOR, 0)));
        when(reviewerDAO.findByID(REVIEWER)).thenReturn(Optional.of(reviewer(REVIEWER)));
        when(reviewerDAO.findByID(OTHER_REVIEWER)).thenReturn(Optional.of(reviewer(OTHER_REVIEWER)));
        when(blacklistDAO.addBlackList(any())).thenReturn(true);
        when(blacklistDAO.deleteBlackList(any())).thenReturn(true);
        String body = "{\"paper\":{\"paperID\":4},\"reviewer\":{\"reviewerID\":5}}";

        mvc.perform(as(post("/api/blacklist").content(body), "REVIEWER", REVIEWER))
                .andExpect(status().isOk());
        mvc.perform(as(delete("/api/blacklist").content(body), "REVIEWER", REVIEWER))
                .andExpect(status().isOk());

        ArgumentCaptor<BlacklistPaper> added = ArgumentCaptor.forClass(BlacklistPaper.class);
        verify(blacklistDAO).addBlackList(added.capture());
        assertThat(added.getValue().getReviewer().getReviewerID()).isEqualTo(REVIEWER);
        assertThat(added.getValue().getId().getReviewerId()).isEqualTo(REVIEWER);

        ArgumentCaptor<BlacklistPaper> removed = ArgumentCaptor.forClass(BlacklistPaper.class);
        verify(blacklistDAO).deleteBlackList(removed.capture());
        assertThat(removed.getValue().getId().getReviewerId()).isEqualTo(REVIEWER);
    }

    // ---------- 8. Reviews of a paper ----------

    @Test
    void conferenceCanStillReadAllReviewsOfAPaper() throws Exception {
        when(reviewDAO.findReviewsByPaperID(1)).thenReturn(List.of());
        when(reviewDAO.findCompletedReviewsByPaperID(1)).thenReturn(List.of());

        mvc.perform(as(get("/api/papers/1/review"), "CONFERENCE", CONFERENCE)).andExpect(status().isOk());
        mvc.perform(as(get("/api/reviews/ready/1"), "CONFERENCE", CONFERENCE)).andExpect(status().isOk());
    }

    @Test
    void authorCanStillReadReviewsOfTheirOwnPaper() throws Exception {
        when(paperDAO.findPaperByID(1)).thenReturn(Optional.of(paper(1, AUTHOR, 5)));
        when(reviewDAO.findReviewsByPaperID(1)).thenReturn(List.of());

        mvc.perform(as(get("/api/reviews/1/show"), "AUTHOR", AUTHOR)).andExpect(status().isOk());
        mvc.perform(as(get("/api/reviews/1/show"), "AUTHOR", OTHER_AUTHOR)).andExpect(status().isForbidden());
    }

    // ---------- 9-11 ----------

    @ParameterizedTest
    @ValueSource(strings = {"/api/users/AUTHOR", "/api/users/username/someone",
            "/api/users/search/someone", "/api/users/search/AUTHOR/someone"})
    void userEndpointsNeverReturnThePassword(String path) throws Exception {
        User stored = new User();
        stored.setId(10);
        stored.setUserName("someone");
        stored.setPassword("$2a$10$storedHash");
        when(userRepo.findUserByRole("AUTHOR")).thenReturn(List.of(stored));
        when(userRepo.findByUserName("someone")).thenReturn(stored);
        when(userRepo.searchByUsername("someone")).thenReturn(List.of(stored));
        when(userRepo.searchByUsernameAndRole("someone", "AUTHOR")).thenReturn(List.of(stored));

        String json = mvc.perform(as(get(path), "ADMIN", ADMIN))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(json).contains("someone").doesNotContain("password").doesNotContain("$2a$");
    }

    @Test
    void userUpdateKeepsTheStoredPassword() throws Exception {
        Role author = new Role();
        author.setRole("AUTHOR");
        User stored = new User();
        stored.setId(10);
        stored.setUserName("someone");
        stored.setPassword("$2a$10$storedHash");
        stored.setRole(author);
        stored.setActive(1);
        when(userRepo.findByUserName("someone")).thenReturn(stored);
        when(userRepo.findRoleByName("AUTHOR")).thenReturn(author);
        when(userRepo.findByID(10)).thenReturn(stored);
        when(userRepo.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        String body = "{\"id\":10,\"userName\":\"someone\",\"password\":\"plain-text\",\"role\":{\"role\":\"AUTHOR\"},\"active\":1,"
                + "\"userdetails\":{\"firstName\":\"Some\",\"lastName\":\"One\",\"email\":\"some@one.test\",\"height\":170,\"weight\":60}}";

        mvc.perform(as(put("/api/users/10").content(body), "ADMIN", ADMIN)).andExpect(status().isOk());

        assertThat(stored.getPassword()).isEqualTo("$2a$10$storedHash");
    }

    @Test
    void completedBidsUseTheCompletedQueryWithPaging() throws Exception {
        when(bidDAO.findMyCompletedBid(REVIEWER, 2)).thenReturn(List.of());

        mvc.perform(as(get("/api/bids/completed").param("pageNumber", "2"), "REVIEWER", REVIEWER))
                .andExpect(status().isOk());
        verify(bidDAO).findMyCompletedBid(REVIEWER, 2);
        verify(bidDAO, never()).findMyAcceptedBid(anyInt(), anyInt());
    }

    // ---------- Helpers ----------

    /** Logged in with this role, and a JWT carrying this user ID (what GetDataFromJWT reads). */
    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, String role, int userID) {
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(role));
        String token = jwtUtil.generateToken(new CustomUserDetails(userID, "user" + userID, "x", authorities));
        return request
                .with(user("user" + userID).authorities(authorities))
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON);
    }

    private static Paper paper(int paperID, int authorID, int reviewedTimes) {
        Userdetails author = new Userdetails();
        author.setId(authorID);
        Paper paper = new Paper();
        paper.setPaperID(paperID);
        paper.setStatus("Pending");
        paper.setReviewedTimes(reviewedTimes);
        paper.getPaperInfo().setPaperID(paperID);
        paper.getPaperInfo().setAuthorID(author);
        return paper;
    }

    private static Reviewer reviewer(int reviewerID) {
        Reviewer reviewer = new Reviewer();
        reviewer.setReviewerID(reviewerID);
        return reviewer;
    }

    private static Bid bid(int bidID, int reviewerID, String status) {
        Bid bid = new Bid();
        bid.setBidID(bidID);
        bid.setPaper(paper(1, AUTHOR, 0));
        bid.setReviewer(reviewer(reviewerID));
        bid.setStatus(status);
        return bid;
    }

    private static Review review(int reviewID, Bid bid) {
        Review review = new Review();
        review.setReviewID(reviewID);
        review.setBid(bid);
        return review;
    }
}
