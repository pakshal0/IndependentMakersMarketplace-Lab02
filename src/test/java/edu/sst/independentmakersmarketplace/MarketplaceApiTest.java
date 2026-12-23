package edu.sst.independentmakersmarketplace;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.service.ProductService;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:apitest")
@AutoConfigureMockMvc
class MarketplaceApiTest {

    private static final long MISSING = 999_999L;

    @Autowired MockMvc mvc;
    @Autowired SellerProfileService profiles;
    @Autowired ProductService products;
    @Autowired SellerProfileRepository profileRepository;
    @Autowired ProductRepository productRepository;

    private long clayId;
    private long mugId;

    @BeforeEach
    void createSample() {
        productRepository.deleteAll();
        profileRepository.deleteAll();
        clayId = profiles.create(new SellerProfileCreateRequest("Clay Studio", "clay@example.test",
                "Makes ceramic kitchenware", List.of("ceramics"))).id();
        mugId = products.create(new ProductCreateRequest("Glazed tea mug", "Handmade blue stoneware mug",
                List.of("drinkware"), clayId)).id();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void createReturns201AndDtoFields() throws Exception {
        send(post("/api/profiles"), """
                {"shopName":"Wood Shed","email":"Wood@Example.test","description":"Carves spoons","tags":["Wood","wood "]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("wood@example.test"))
                .andExpect(jsonPath("$.tags.length()").value(1));
        send(post("/api/listings"), """
                {"name":"Bowl","description":"Deep bowl","tags":["tableware"],"ownerId":%d}
                """.formatted(clayId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(clayId))
                .andExpect(jsonPath("$.owner").doesNotExist());
    }

    @Test
    void listAndRetrieve() throws Exception {
        mvc.perform(get("/api/profiles")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/listings")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/profiles/" + clayId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"));
        mvc.perform(get("/api/listings/" + mugId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Glazed tea mug"));
    }

    @Test
    void putReplacesEverythingButTheId() throws Exception {
        send(put("/api/profiles/" + clayId), """
                {"shopName":"Clay House","email":"house@example.test","description":"New text","tags":["pottery"]}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(clayId))
                .andExpect(jsonPath("$.shopName").value("Clay House"))
                .andExpect(jsonPath("$.tags[0]").value("pottery"));
        send(put("/api/listings/" + mugId), """
                {"name":"Cup","description":"Small cup","tags":[],"ownerId":%d}
                """.formatted(clayId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(mugId))
                .andExpect(jsonPath("$.tags.length()").value(0));
        send(put("/api/listings/" + mugId), "{\"name\":\"Only a name\"}").andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOnlySuppliedFields() throws Exception {
        send(patch("/api/profiles/" + clayId), "{\"shopName\":\"Clay Corner\",\"description\":null}")
                .andExpect(status().isOk());
        mvc.perform(get("/api/profiles/" + clayId))
                .andExpect(jsonPath("$.shopName").value("Clay Corner"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.tags[0]").value("ceramics"));
        send(patch("/api/listings/" + mugId), "{\"description\":\"Green mug\"}").andExpect(status().isOk());
        mvc.perform(get("/api/listings/" + mugId))
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Green mug"))
                .andExpect(jsonPath("$.tags[0]").value("drinkware"))
                .andExpect(jsonPath("$.ownerId").value(clayId));
        send(patch("/api/listings/" + mugId), "{\"name\":\"   \"}").andExpect(status().isBadRequest());
    }

    @Test
    void searchIgnoresCaseAndMatchesTheWholeTag() throws Exception {
        mvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/listings/search").param("tag", "DrinkWARE")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/profiles/search").param("tag", "ceram")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/listings/search").param("tag", " ")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/search")).andExpect(status().isBadRequest());
    }

    @Test
    void listingsByOwner() throws Exception {
        mvc.perform(get("/api/listings/by-owner/" + clayId)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(mugId));
        mvc.perform(get("/api/listings/by-owner/" + MISSING)).andExpect(status().isNotFound());
    }

    @Test
    void invalidInputReturns400() throws Exception {
        send(post("/api/profiles"), """
                {"shopName":" ","email":"not-an-email","description":"x","tags":[]}
                """).andExpect(status().isBadRequest());
        send(post("/api/profiles"), "{broken").andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void missingRecordOrOwnerReturns404() throws Exception {
        mvc.perform(get("/api/profiles/" + MISSING)).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/" + MISSING)).andExpect(status().isNotFound());
        send(post("/api/listings"), """
                {"name":"Bowl","description":"Deep bowl","tags":[],"ownerId":%d}
                """.formatted(MISSING)).andExpect(status().isNotFound());
        send(patch("/api/listings/" + mugId), "{\"ownerId\":" + MISSING + "}").andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        send(post("/api/profiles"), """
                {"shopName":"Copy","email":"CLAY@example.test","description":"x","tags":[]}
                """).andExpect(status().isConflict());
        long otherId = profiles.create(new SellerProfileCreateRequest("Other", "other@example.test",
                "x", List.of())).id();
        send(patch("/api/profiles/" + otherId), "{\"email\":\"clay@example.test\"}")
                .andExpect(status().isConflict());
        // Keeping your own email is not a conflict
        send(patch("/api/profiles/" + clayId), "{\"email\":\"clay@example.test\"}").andExpect(status().isOk());
    }
}
