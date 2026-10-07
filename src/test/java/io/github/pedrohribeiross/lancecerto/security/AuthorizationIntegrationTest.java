package io.github.pedrohribeiross.lancecerto.security;

import io.github.pedrohribeiross.lancecerto.auction.Auction;
import io.github.pedrohribeiross.lancecerto.auction.AuctionRepository;
import io.github.pedrohribeiross.lancecerto.category.Category;
import io.github.pedrohribeiross.lancecerto.category.CategoryRepository;
import io.github.pedrohribeiross.lancecerto.lot.Lot;
import io.github.pedrohribeiross.lancecerto.lot.LotRepository;
import io.github.pedrohribeiross.lancecerto.support.IntegrationTest;
import io.github.pedrohribeiross.lancecerto.support.fixtures.*;
import io.github.pedrohribeiross.lancecerto.support.security.Tokens;
import io.github.pedrohribeiross.lancecerto.user.User;
import io.github.pedrohribeiross.lancecerto.user.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static io.github.pedrohribeiross.lancecerto.support.web.ErrorResponseMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
public class AuthorizationIntegrationTest extends IntegrationTest {

        @Autowired
        private AuctionRepository auctionRepository;
        @Autowired
        private LotRepository lotRepository;
        @Autowired
        private CategoryRepository categoryRepository;
        @Autowired
        private UserRepository userRepository;

        @Test
        @DisplayName("Should return a 403 response when a bidder changes the auction status")
        public void shouldReturnForbiddenWhenBidderChangesAuctionStatus() throws Exception {
            Auction auction = auctionRepository.save(Auctions.scheduled());
            var statusBefore = auction.getStatus();
            String json = """
                { "status": "CANCELLED" }
                """;

            String token = Tokens.bidder().build();

            mockMvc.perform(withToken(patch("/auctions/{id}/status", auction.getId()), token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(forbiddenErrorResponse());

            Auction persisted = auctionRepository.findById(auction.getId()).orElseThrow();
            assertThat(persisted.getStatus()).isEqualTo(statusBefore);
        }

        @Test
        @DisplayName("Should return a 403 response when a bidder changes the lot status")
        public void shouldReturnForbiddenWhenBidderChangesLotStatus() throws Exception {
            Auction auction = auctionRepository.save(Auctions.active());
            Category category = categoryRepository.save(Categories.any());
            Lot lot = lotRepository.save(Lots.openFor(
                    auction, category, new BigDecimal("1000.00"), new BigDecimal("100.00")));
            var statusBefore = lot.getStatus();
            String json = """
                { "status": "SUSPENDED" }
                """;

            String token = Tokens.bidder().build();

            mockMvc.perform(withToken(patch("/lots/{id}/status", lot.getId()), token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(forbiddenErrorResponse());

            Lot persisted = lotRepository.findById(lot.getId()).orElseThrow();
            assertThat(persisted.getStatus()).isEqualTo(statusBefore);
        }

        @Test
        @DisplayName("Should return a 404 response when an admin deletes a nonexistent auction")
        public void shouldReturnNotFoundWhenAdminDeletesNonexistentAuction() throws Exception {
            String token = Tokens.admin().build();

            mockMvc.perform(withToken(delete("/auctions/{id}", UUID.randomUUID()), token))
                    .andExpect(errorResponse(HttpStatus.NOT_FOUND))
                    .andExpect(hasOnlyErrorResponseFields());

        }

        @Test
        @DisplayName("Should return a 403 response when a bidder requests an auction with a nonexistent path variable")
        public void shouldReturnForbiddenWhenBidderRequestsAuctionWithNonexistentPathVariable() throws Exception {
            String token = Tokens.bidder().build();

            mockMvc.perform(withToken(delete("/auctions/{id}", UUID.randomUUID()), token))
                    .andExpect(forbiddenErrorResponse());
        }

    @Test
    @DisplayName("Should return a 201 response when a bidder places a bid")
    void shouldReturnCreatedWhenBidderPlacesBid() throws Exception {
        Auction auction = auctionRepository.save(Auctions.active());
        Category category = categoryRepository.save(Categories.any());
        Lot lot = lotRepository.save(Lots.openFor(
                auction, category, new BigDecimal("1000.00"), new BigDecimal("100.00")));
        User user = userRepository.save(Users.bidder("john.doe@email.com"));

        String json = """
                { "value": 10000.00, "userId": "%s" }
                """.formatted(user.getId());

        String token = Tokens.bidder().build();
        mockMvc.perform(withToken(post("/lots/{lotId}/bids", lot.getId()), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Should return a 403 response when a bidder requests an auction with an invalid field")
    void shouldReturnForbiddenWhenBidderRequestsAuctionWithInvalidField() throws Exception {
        String token = Tokens.bidder().build();
        mockMvc.perform(withToken(post("/auctions"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(AuctionRequests.withTitle(""))))
                .andExpect(forbiddenErrorResponse());
    }
}
