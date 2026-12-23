package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.controller.ProductController;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.service.ProductService;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProductApiTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private SellerProfileRepository sellerProfileRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ProductService service = new ProductService(productRepository, sellerProfileRepository);
        ProductController controller = new ProductController(service);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void createGlazedTeaMugReturns201WithDto() throws Exception {
        SellerProfile owner = profile(1L);
        when(sellerProfileRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            ReflectionTestUtils.setField(product, "id", 10L);
            return product;
        });

        mockMvc.perform(post("/api/listings")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Glazed tea mug",
                      "description": "Handmade blue stoneware mug",
                      "tags": ["drinkware"],
                      "ownerId": 1
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.name").value("Glazed tea mug"))
            .andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
            .andExpect(jsonPath("$.tags", contains("drinkware")))
            .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void createWithUnknownOwnerReturns404() throws Exception {
        when(sellerProfileRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/listings")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Glazed tea mug",
                      "description": "Handmade blue stoneware mug",
                      "tags": ["drinkware"],
                      "ownerId": 99
                    }
                    """))
            .andExpect(status().isNotFound());
    }

    @Test
    void replaceUpdatesAllFields() throws Exception {
        SellerProfile owner = profile(1L);
        SellerProfile newOwner = profile(2L);
        Product existing = product(10L, "Glazed tea mug", "Old desc", Set.of("drinkware"), owner);

        when(productRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(sellerProfileRepository.findById(2L)).thenReturn(Optional.of(newOwner));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(put("/api/listings/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Blue tea mug",
                      "description": "Updated stoneware mug",
                      "tags": ["drinkware", "stoneware"],
                      "ownerId": 2
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.name").value("Blue tea mug"))
            .andExpect(jsonPath("$.description").value("Updated stoneware mug"))
            .andExpect(jsonPath("$.tags", contains("drinkware", "stoneware")))
            .andExpect(jsonPath("$.ownerId").value(2));
    }

    @Test
    void patchSingleFieldPreservesOtherFields() throws Exception {
        SellerProfile owner = profile(1L);
        Product existing = product(10L, "Glazed tea mug", "Handmade blue stoneware mug", Set.of("drinkware"), owner);

        when(productRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(patch("/api/listings/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "description": "Wheel-thrown blue stoneware mug"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.name").value("Glazed tea mug"))
            .andExpect(jsonPath("$.description").value("Wheel-thrown blue stoneware mug"))
            .andExpect(jsonPath("$.tags", contains("drinkware")))
            .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void patchExplicitNullReturns400() throws Exception {
        SellerProfile owner = profile(1L);
        Product existing = product(10L, "Glazed tea mug", "Handmade blue stoneware mug", Set.of("drinkware"), owner);
        when(productRepository.findById(10L)).thenReturn(Optional.of(existing));

        mockMvc.perform(patch("/api/listings/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": null
                    }
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void findByOwnerChecksExistenceFirst() throws Exception {
        SellerProfile owner = profile(1L);
        Product mug = product(10L, "Glazed tea mug", "Handmade blue stoneware mug", Set.of("drinkware"), owner);

        when(sellerProfileRepository.existsById(1L)).thenReturn(true);
        when(productRepository.findByOwner_Id(1L)).thenReturn(List.of(mug));

        mockMvc.perform(get("/api/listings/by-owner/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].name").value("Glazed tea mug"))
            .andExpect(jsonPath("$[0].ownerId").value(1));
    }

    @Test
    void findByUnknownOwnerReturns404WithoutQueryingProducts() throws Exception {
        when(sellerProfileRepository.existsById(99L)).thenReturn(false);

        mockMvc.perform(get("/api/listings/by-owner/99"))
            .andExpect(status().isNotFound());

        verifyNoInteractions(productRepository);
    }

    @Test
    void searchByTagReturnsMatchesAndEmptyArrayWhenNone() throws Exception {
        SellerProfile owner = profile(1L);
        Product mug = product(10L, "Glazed tea mug", "Handmade blue stoneware mug", Set.of("drinkware"), owner);

        when(productRepository.findDistinctByTag("DrInKwArE")).thenReturn(List.of(mug));
        when(productRepository.findDistinctByTag("jewelry")).thenReturn(List.of());

        mockMvc.perform(get("/api/listings/search").param("tag", "DrInKwArE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].name").value("Glazed tea mug"));

        mockMvc.perform(get("/api/listings/search").param("tag", "jewelry"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
    }

    private SellerProfile profile(Long id) {
        SellerProfile profile = new SellerProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", Set.of("ceramics"));
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }

    private Product product(Long id, String name, String description, Set<String> tags, SellerProfile owner) {
        Product product = new Product(name, description, new LinkedHashSet<>(tags), owner);
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }
}
