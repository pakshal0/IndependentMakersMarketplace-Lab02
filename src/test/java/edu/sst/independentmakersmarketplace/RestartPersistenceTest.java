package edu.sst.independentmakersmarketplace;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.service.ProductService;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

class RestartPersistenceTest {

    @TempDir
    Path folder;

    private ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(IndependentMakersMarketplaceApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=jdbc:h2:file:" + folder.resolve("restart").toAbsolutePath());
    }

    @Test
    void recordsSurviveARestart() {
        long ownerId;
        try (ConfigurableApplicationContext app = start()) {
            ownerId = app.getBean(SellerProfileService.class).create(new SellerProfileCreateRequest(
                    "Clay Studio", "clay@example.test", "Makes ceramic kitchenware", List.of("ceramics"))).id();
            app.getBean(ProductService.class).create(new ProductCreateRequest(
                    "Glazed tea mug", "Handmade blue stoneware mug", List.of("drinkware"), ownerId));
        }
        try (ConfigurableApplicationContext app = start()) {
            assertEquals("Clay Studio", app.getBean(SellerProfileService.class).findById(ownerId).shopName());
            assertEquals(1, app.getBean(ProductService.class).findByOwnerId(ownerId).size());
        }
    }
}
