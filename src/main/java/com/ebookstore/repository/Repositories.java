package com.ebookstore.repository;

import com.ebookstore.model.*;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repositories (nested; enabled via considerNestedRepositories). */
public final class Repositories {
    private Repositories() {}

    public interface UserRepository extends JpaRepository<User, Long> {
        Optional<User> findByEmailIgnoreCase(String email);
    }

    public interface CategoryRepository extends JpaRepository<Category, Long> {
        Optional<Category> findByName(String name);
    }

    public interface BrandRepository extends JpaRepository<Brand, Long> {
        Optional<Brand> findByName(String name);
    }

    public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
        @Query("select p from Product p where p.category.id = :categoryId and p.id <> :id order by p.title")
        List<Product> findRelated(@Param("categoryId") Long categoryId, @Param("id") Long id, Pageable pageable);

        @Query("select p from Product p where p.category.id in :categoryIds and p.id not in :excludeIds and p.stock > 0 order by p.title")
        List<Product> findByCategoriesExcluding(@Param("categoryIds") Collection<Long> categoryIds,
                                                @Param("excludeIds") Collection<Long> excludeIds,
                                                Pageable pageable);
    }

    public interface AddressRepository extends JpaRepository<Address, Long> {
        List<Address> findByUserId(Long userId);
    }

    public interface CartItemRepository extends JpaRepository<CartItem, Long> {
        List<CartItem> findByUserIdOrderById(Long userId);
        Optional<CartItem> findByUserIdAndProductId(Long userId, Long productId);
        void deleteByUserId(Long userId);
    }

    public interface OrderRepository extends JpaRepository<Order, Long> {
        List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);
        Optional<Order> findByIdAndUserId(Long id, Long userId);
    }

    public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
        /** Distinct product ids from the user's PAID orders, most recently purchased first. */
        @Query("""
                select oi.product.id from OrderItem oi join oi.order o
                where o.user.id = :userId and o.status = com.ebookstore.model.OrderStatus.PAID
                group by oi.product.id order by max(o.createdAt) desc
                """)
        List<Long> findPurchasedProductIds(@Param("userId") Long userId);
    }
}
