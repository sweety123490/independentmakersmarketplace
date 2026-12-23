package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.controller.SellerProfileController;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SellerProfileApiTest {

    @Mock
    private SellerProfileRepository sellerProfileRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SellerProfileService service = new SellerProfileService(sellerProfileRepository);
        SellerProfileController controller = new SellerProfileController(service);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void createClayStudioReturns201WithDto() throws Exception {
        when(sellerProfileRepository.findByEmailIgnoreCase("clay@example.test")).thenReturn(Optional.empty());
        when(sellerProfileRepository.save(any(SellerProfile.class))).thenAnswer(invocation -> {
            SellerProfile profile = invocation.getArgument(0);
            ReflectionTestUtils.setField(profile, "id", 1L);
            return profile;
        });

        mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "Clay Studio",
                      "email": "clay@example.test",
                      "description": "Makes ceramic kitchenware",
                      "tags": ["ceramics"]
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.shopName").value("Clay Studio"))
            .andExpect(jsonPath("$.email").value("clay@example.test"))
            .andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
            .andExpect(jsonPath("$.tags", contains("ceramics")));
    }

    @Test
    void createWithDuplicateEmailReturns409() throws Exception {
        SellerProfile existing = profile(1L, "Clay Studio", "clay@example.test", "Makes ceramic kitchenware", Set.of("ceramics"));
        when(sellerProfileRepository.findByEmailIgnoreCase("clay@example.test")).thenReturn(Optional.of(existing));

        mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "Another Studio",
                      "email": "CLAY@example.test",
                      "description": "Duplicate email test",
                      "tags": ["ceramics"]
                    }
                    """))
            .andExpect(status().isConflict());
    }

    @Test
    void createWithInvalidInputReturns400() throws Exception {
        mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": " ",
                      "email": "invalid-email",
                      "description": "desc",
                      "tags": ["ceramics"]
                    }
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void findByIdMissingReturns404() throws Exception {
        when(sellerProfileRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/profiles/99"))
            .andExpect(status().isNotFound());
    }

    @Test
    void replaceUpdatesFullStateAndAllowsKeepingSameEmail() throws Exception {
        SellerProfile existing = profile(1L, "Clay Studio", "clay@example.test", "Old description", Set.of("ceramics"));
        when(sellerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sellerProfileRepository.findByEmailIgnoreCase("clay@example.test")).thenReturn(Optional.of(existing));
        when(sellerProfileRepository.save(any(SellerProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(put("/api/profiles/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "Clay Studio Co",
                      "email": "CLAY@example.test",
                      "description": "New description",
                      "tags": ["ceramics", "stoneware"]
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.shopName").value("Clay Studio Co"))
            .andExpect(jsonPath("$.email").value("clay@example.test"))
            .andExpect(jsonPath("$.description").value("New description"))
            .andExpect(jsonPath("$.tags", contains("ceramics", "stoneware")));
    }

    @Test
    void patchSingleFieldPreservesOtherFields() throws Exception {
        SellerProfile existing = profile(1L, "Clay Studio", "clay@example.test", "Makes ceramic kitchenware", Set.of("ceramics"));
        when(sellerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sellerProfileRepository.save(any(SellerProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(patch("/api/profiles/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "description": "Updated description only"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.shopName").value("Clay Studio"))
            .andExpect(jsonPath("$.email").value("clay@example.test"))
            .andExpect(jsonPath("$.description").value("Updated description only"))
            .andExpect(jsonPath("$.tags", contains("ceramics")));
    }

    @Test
    void patchExplicitNullReturns400() throws Exception {
        SellerProfile existing = profile(1L, "Clay Studio", "clay@example.test", "Makes ceramic kitchenware", Set.of("ceramics"));
        when(sellerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));

        mockMvc.perform(patch("/api/profiles/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": null
                    }
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void searchByTagReturnsMatchesAndEmptyArrayWhenNone() throws Exception {
        SellerProfile clay = profile(1L, "Clay Studio", "clay@example.test", "Makes ceramic kitchenware", Set.of("ceramics"));
        when(sellerProfileRepository.findDistinctByTag("CeRaMiCs")).thenReturn(List.of(clay));
        when(sellerProfileRepository.findDistinctByTag("woodwork")).thenReturn(List.of());

        mockMvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].shopName").value("Clay Studio"));

        mockMvc.perform(get("/api/profiles/search").param("tag", "woodwork"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/profiles/search").param("tag", "  "))
            .andExpect(status().isBadRequest());
    }

    private SellerProfile profile(Long id, String shopName, String email, String description, Set<String> tags) {
        SellerProfile profile = new SellerProfile(shopName, email, description, new LinkedHashSet<>(tags));
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }
}
