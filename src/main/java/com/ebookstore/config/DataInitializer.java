package com.ebookstore.config;

import com.ebookstore.model.*;
import com.ebookstore.repository.Repositories.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final AddressRepository addressRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           CategoryRepository categoryRepository,
                           BrandRepository brandRepository,
                           ProductRepository productRepository,
                           AddressRepository addressRepository,
                           OrderRepository orderRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.addressRepository = addressRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (categoryRepository.count() > 0 && productRepository.count() > 0) {
            log.info("Database already seeded. Skipping initial data load.");
            return;
        }

        log.info("Seeding initial e-bookstore data (INR Currency)...");

        // 1. Categories
        Category fiction = categoryRepository.save(new Category("Fiction & Literature"));
        Category sciTech = categoryRepository.save(new Category("Science & Technology"));
        Category business = categoryRepository.save(new Category("Business & Economics"));
        Category history = categoryRepository.save(new Category("History & Biography"));
        Category philosophy = categoryRepository.save(new Category("Philosophy & Thought"));
        Category selfHelp = categoryRepository.save(new Category("Self-Help & Personal Growth"));

        // 2. Brands (Publishers)
        Brand oreilly = brandRepository.save(new Brand("O'Reilly Media"));
        Brand penguin = brandRepository.save(new Brand("Penguin Random House"));
        Brand harper = brandRepository.save(new Brand("HarperCollins"));
        Brand mitPress = brandRepository.save(new Brand("MIT Press"));
        Brand simon = brandRepository.save(new Brand("Simon & Schuster"));
        Brand bloomsbury = brandRepository.save(new Brand("Bloomsbury"));

        // 3. Products with INR pricing
        List<Product> products = new ArrayList<>();

        products.add(createProduct("Designing Data-Intensive Applications", "Martin Kleppmann",
                "The definitive guide to the architecture, scalability, and reliability of modern data systems.",
                new BigDecimal("1499.00"), 35, 3, sciTech, oreilly));

        products.add(createProduct("Clean Architecture: A Craftsman's Guide", "Robert C. Martin",
                "Practical software structure and design rules from universal software architecture principles.",
                new BigDecimal("899.00"), 20, 2, sciTech, oreilly));

        products.add(createProduct("Deep Learning", "Ian Goodfellow, Yoshua Bengio, Aaron Courville",
                "Comprehensive mathematical background and deep learning techniques by leading pioneers.",
                new BigDecimal("1850.00"), 15, 4, sciTech, mitPress));

        products.add(createProduct("Structure and Interpretation of Computer Programs", "Harold Abelson, Gerald Jay Sussman",
                "Iconic foundational computer science text exploring computational models and abstractions.",
                new BigDecimal("1250.00"), 10, 5, sciTech, mitPress));

        products.add(createProduct("To Kill a Mockingbird", "Harper Lee",
                "A timeless masterpiece of American literature exploring justice, compassion, and courage.",
                new BigDecimal("399.00"), 50, 2, fiction, harper));

        products.add(createProduct("1984", "George Orwell",
                "Classic dystopian novel depicting total surveillance, totalitarianism, and truth manipulation.",
                new BigDecimal("299.00"), 60, 2, fiction, penguin));

        products.add(createProduct("The Great Gatsby", "F. Scott Fitzgerald",
                "A critique of the American Dream set in the Roaring Twenties on Long Island.",
                new BigDecimal("349.00"), 40, 3, fiction, simon));

        products.add(createProduct("Harry Potter and the Philosopher's Stone", "J.K. Rowling",
                "The magical beginning of Harry Potter's journey at Hogwarts School of Witchcraft and Wizardry.",
                new BigDecimal("499.00"), 45, 2, fiction, bloomsbury));

        products.add(createProduct("The Lean Startup", "Eric Ries",
                "How today's entrepreneurs use continuous innovation to create radically successful businesses.",
                new BigDecimal("599.00"), 30, 3, business, penguin));

        products.add(createProduct("Zero to One: Notes on Startups", "Peter Thiel, Blake Masters",
                "Perspectives on building companies that create new things and conquer the future.",
                new BigDecimal("549.00"), 25, 2, business, penguin));

        products.add(createProduct("Thinking, Fast and Slow", "Daniel Kahneman",
                "Nobel laureate Kahneman explores the dual systems driving human choices and judgment.",
                new BigDecimal("499.00"), 40, 3, business, penguin));

        products.add(createProduct("Sapiens: A Brief History of Humankind", "Yuval Noah Harari",
                "A groundbreaking narrative of how Homo sapiens came to dominate planet Earth.",
                new BigDecimal("599.00"), 50, 2, history, harper));

        products.add(createProduct("Guns, Germs, and Steel", "Jared Diamond",
                "Pulitzer Prize-winning analysis of the geographic factors shaping human civilizations.",
                new BigDecimal("475.00"), 20, 4, history, penguin));

        products.add(createProduct("Meditations", "Marcus Aurelius",
                "Personal reflections and Stoic wisdom from the Roman Emperor on resilience and virtue.",
                new BigDecimal("299.00"), 45, 2, philosophy, penguin));

        products.add(createProduct("Beyond Good and Evil", "Friedrich Nietzsche",
                "A critique of traditional Western morality, philosophy, and truth.",
                new BigDecimal("349.00"), 30, 3, philosophy, penguin));

        products.add(createProduct("Atomic Habits", "James Clear",
                "An easy and proven way to build good habits, break bad ones, and achieve remarkable results.",
                new BigDecimal("550.00"), 70, 2, selfHelp, penguin));

        productRepository.saveAll(products);

        // 4. Demo User
        User demoUser = new User();
        demoUser.setName("Rahul Sharma");
        demoUser.setEmail("rahul@ebookstore.com");
        demoUser.setPasswordHash(passwordEncoder.encode("password123"));
        demoUser.setGiftPoints(350);
        User savedUser = userRepository.save(demoUser);

        // 5. Demo Address (India)
        Address demoAddress = new Address();
        demoAddress.setUser(savedUser);
        demoAddress.setFullName("Rahul Sharma");
        demoAddress.setLine1("402 Palm Heights, Indiranagar");
        demoAddress.setLine2("Near Metro Station");
        demoAddress.setCity("Bengaluru");
        demoAddress.setState("Karnataka");
        demoAddress.setPostalCode("560038");
        demoAddress.setCountry("India");
        Address savedAddress = addressRepository.save(demoAddress);

        // 6. Sample Past Order for Demo User
        Order pastOrder = new Order();
        pastOrder.setUser(savedUser);
        pastOrder.setAddress(savedAddress);
        pastOrder.setStatus(OrderStatus.PAID);
        pastOrder.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        pastOrder.setSubtotal(new BigDecimal("1499.00"));
        pastOrder.setPointsRedeemed(0);
        pastOrder.setDiscount(BigDecimal.ZERO);
        pastOrder.setTotal(new BigDecimal("1499.00"));
        pastOrder.setPointsEarned(75);
        pastOrder.setCreatedAt(LocalDateTime.now().minusHours(12));
        pastOrder.setPaidAt(LocalDateTime.now().minusHours(12));
        pastOrder.setEstimatedDelivery(LocalDate.now().plusDays(2));

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(pastOrder);
        orderItem.setProduct(products.get(0));
        orderItem.setQuantity(1);
        orderItem.setUnitPrice(new BigDecimal("1499.00"));
        pastOrder.getItems().add(orderItem);

        orderRepository.save(pastOrder);

        log.info("E-bookstore data initialization completed with INR pricing!");
    }

    private Product createProduct(String title, String author, String description,
                                  BigDecimal price, int stock, int deliveryDays,
                                  Category category, Brand brand) {
        Product p = new Product();
        p.setTitle(title);
        p.setAuthor(author);
        p.setDescription(description);
        p.setPrice(price);
        p.setStock(stock);
        p.setDeliveryDays(deliveryDays);
        p.setCategory(category);
        p.setBrand(brand);
        return p;
    }
}
