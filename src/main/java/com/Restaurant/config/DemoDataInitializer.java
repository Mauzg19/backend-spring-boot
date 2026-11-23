package com.Restaurant.config;

import com.Restaurant.domain.USER_ROLE;
import com.Restaurant.model.*;
import com.Restaurant.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Explicit opt-in, synthetic demonstration only; never resets existing data. */
@Component
@Profile("demo")
@ConditionalOnProperty(name = "app.demo.bootstrap.enabled", havingValue = "true")
public class DemoDataInitializer implements ApplicationRunner {
    private final UserRepository users;
    private final AddressRepository addresses;
    private final RestaurantRepository restaurants;
    private final CategoryRepository categories;
    private final foodRepository foods;
    private final CartRepository carts;
    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final PaymentRepository payments;
    private final PasswordEncoder encoder;
    private final String password;

    public DemoDataInitializer(UserRepository users, AddressRepository addresses,
            RestaurantRepository restaurants, CategoryRepository categories, foodRepository foods,
            CartRepository carts, OrderRepository orders, OrderItemRepository items,
            PaymentRepository payments, PasswordEncoder encoder,
            @Value("${app.demo.password:}") String password) {
        this.users=users; this.addresses=addresses; this.restaurants=restaurants;
        this.categories=categories; this.foods=foods; this.carts=carts;
        this.orders=orders; this.items=items; this.payments=payments;
        this.encoder=encoder; this.password=password;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (users.findByEmail("propietario@restaurantfast.demo") != null) return;
        if (users.count() != 0) throw new IllegalStateException("La semilla requiere una base vacía.");
        if (password.length() < 12) throw new IllegalStateException("Configure APP_DEMO_PASSWORD (mínimo 12 caracteres).");
        User owner = account("propietario", "Propietario", USER_ROLE.ROLE_RESTAURANT_OWNER);
        User customer = account("cliente", "Cliente", USER_ROLE.ROLE_CUSTOMER);
        account("administrador", "Administrador", USER_ROLE.ROLE_ADMIN);
        account("gerente", "Gerente", USER_ROLE.ROLE_RESTAURANT_MANAGER);
        Address address = new Address(); address.setFullName("Cliente");
        address.setStreetAddress("Cartagena, Bolívar"); address.setCity("Cartagena");
        address.setState("Bolívar"); address.setPostalCode("130001"); address.setCountry("Colombia");
        address=addresses.save(address); customer.setAddresses(new ArrayList<>(List.of(address))); users.save(customer);
        Restaurant restaurant = new Restaurant(); restaurant.setOwner(owner); restaurant.setAddress(address);
        restaurant.setName("Restaurant Fast"); restaurant.setDescription("Hamburguesas, pizzas, sándwiches y bebidas.");
        restaurant.setCuisineType("Comida rápida"); restaurant.setOpen(true);
        restaurant.setImages(new ArrayList<>(List.of("/uploads/product-images/burger.jpg")));
        restaurant=restaurants.save(restaurant);
        Category category=new Category(); category.setName("Menú"); category.setRestaurant(restaurant);
        category=categories.save(category);
        String[] names={"Hamburguesa", "Pizza", "Sándwich", "Arroz", "Jugo de naranja"};
        String[] descriptions={"Hamburguesa con queso y vegetales.", "Pizza horneada.",
                "Sándwich con queso y vegetales.", "Arroz salteado.", "Jugo de naranja."};
        String[] photos={"burger.jpg", "pizza.jpg", "sandwich.jpg", "rice.jpg", "oranges.jpg"};
        long[] prices={18000,24000,14000,16000,7000};
        List<Food> catalog=new ArrayList<>();
        for (int i=0;i<names.length;i++) {
            Food food=new Food(); food.setName(names[i]); food.setDescription(descriptions[i]);
            food.setPrice(prices[i]); food.setAvailable(true); food.setRestaurant(restaurant);
            food.setFoodCategory(category); food.setVegetarian(i==4);
            food.setImages(new ArrayList<>(List.of("/uploads/product-images/"+photos[i]))); catalog.add(foods.save(food));
        }
        LocalDate today=LocalDate.now(ZoneId.of("America/Bogota"));
        for (int i=0;i<14;i++) {
            Food food=catalog.get(i%catalog.size()); int quantity=2+i%5;
            OrderItem item=new OrderItem(); item.setFood(food); item.setQuantity(quantity);
            item.setTotalPrice(food.getPrice()*quantity); item.setIngredients(new ArrayList<>()); item=items.save(item);
            Order order=new Order(); order.setCustomer(customer); order.setRestaurant(restaurant);
            order.setDeliveryAddress(address); order.setItems(new ArrayList<>(List.of(item)));
            order.setOrderStatus(i<11 ? "DELIVERED" : List.of("PENDING","PREPARING","READY").get(i-11));
            order.setTotalAmount(item.getTotalPrice()); order.setSubtotalAmount(item.getTotalPrice());
            order.setTotalPrice(item.getTotalPrice().intValue()); order.setTotalItem(quantity);
            order.setClientRequestId("demo-inicial-20261122-"+i);
            order.setCreatedAt(Date.from(today.minusDays(13-i).atTime(12,0).atZone(ZoneId.of("America/Bogota")).toInstant()));
            order=orders.save(order);
            Payment payment=new Payment(); payment.setOrderId(order.getId()); payment.setPaymentMethod("DEMO_SYNTHETIC");
            payment.setPaymentStatus("PAID"); payment.setTotalAmount(order.getTotalAmount()); payment.setCreatedAt(order.getCreatedAt());
            order.setPayment(payments.save(payment)); orders.save(order);
        }
    }
    private User account(String name, String fullName, USER_ROLE role) {
        User user=new User(); user.setEmail(name+"@restaurantfast.demo"); user.setFullName(fullName);
        user.setRole(role); user.setPassword(encoder.encode(password)); user=users.save(user);
        Cart cart=new Cart(); cart.setCustomer(user); carts.save(cart); return user;
    }
}
