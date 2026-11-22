package com.Restaurant;

import com.Restaurant.config.DemoDataInitializer;
import com.Restaurant.domain.USER_ROLE;
import com.Restaurant.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"app.demo.bootstrap.enabled=true", "app.demo.password=synthetic-test-password-2026"})
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@Transactional
class DemoDataInitializerTest {
    @Autowired UserRepository users;
    @Autowired foodRepository foods;
    @Autowired OrderRepository orders;
    @Autowired PaymentRepository payments;
    @Autowired DemoDataInitializer initializer;
    @Autowired MockMvc mvc;
    @Test void publicCatalogIsReadableAndAdminWritesRemainProtected() throws Exception {
        Long id=foods.findAll().get(0).getRestaurant().getId();
        for (String path : new String[]{"/api/restaurants/"+id, "/api/food", "/api/category/restaurant/"+id}) {
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        }
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/admin/category")
            .contentType("application/json").content("{\"name\":\"Untrusted\"}"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
    }
    @Test void createsRealRelationsAndRerunDoesNotDuplicateData() {
        assertEquals(4, users.count()); assertEquals(5, foods.count()); assertEquals(14, orders.count());
        assertEquals(USER_ROLE.ROLE_RESTAURANT_OWNER,
                users.findByEmail("propietario@restaurantfast.demo").getRole());
        assertEquals(USER_ROLE.ROLE_ADMIN,
                users.findByEmail("administrador@restaurantfast.demo").getRole());
        assertTrue(foods.findAll().stream().allMatch(f -> f.getImages().get(0).endsWith(".jpg")));
        assertTrue(payments.findAll().stream().allMatch(p -> "DEMO_SYNTHETIC".equals(p.getPaymentMethod())));
        initializer.run(new DefaultApplicationArguments(new String[0]));
        assertEquals(4, users.count()); assertEquals(14, orders.count());
    }
}
