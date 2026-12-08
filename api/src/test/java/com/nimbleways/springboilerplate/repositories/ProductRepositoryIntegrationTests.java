package com.nimbleways.springboilerplate.repositories;

import static com.nimbleways.springboilerplate.utils.TestProducts.normal;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.nimbleways.springboilerplate.entities.Product;

@SpringBootTest
class ProductRepositoryIntegrationTests {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void rejects_a_stock_update_based_on_a_stale_version() {
        Long id = productRepository.save(normal(5, 3)).getId();
        Product firstOrderCopy = productRepository.findById(id).orElseThrow();
        Product secondOrderCopy = productRepository.findById(id).orElseThrow();

        firstOrderCopy.decrementStock();
        productRepository.save(firstOrderCopy);
        secondOrderCopy.decrementStock();

        assertThatThrownBy(() -> productRepository.save(secondOrderCopy))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(productRepository.findById(id).orElseThrow().getAvailable()).isEqualTo(2);
    }
}
