package com.nimbleways.springboilerplate.services.implementations;

import static com.nimbleways.springboilerplate.utils.TestProducts.expirable;
import static com.nimbleways.springboilerplate.utils.TestProducts.normal;
import static com.nimbleways.springboilerplate.utils.TestProducts.seasonal;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;

@UnitTest
@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2024, 6, 15);

    @Mock
    private ProductRepository productRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ProductServiceImpl productService;

    static Stream<Arguments> productsSold() {
        return Stream.of(
                Arguments.of("NORMAL in stock", normal(10, 5), 4),
                Arguments.of("SEASONAL in season and in stock",
                        seasonal(10, 5, TODAY.minusDays(10), TODAY.plusDays(10)), 4),
                Arguments.of("EXPIRABLE not expired and in stock", expirable(5, 3, TODAY.plusDays(10)), 2));
    }

    @ParameterizedTest(name = "{0} -> stock decremented")
    @MethodSource("productsSold")
    void sells_product(String scenario, Product product, int expectedAvailable) {
        handle(product);

        assertThat(product.getAvailable()).isEqualTo(expectedAvailable);
        verifyNoInteractions(notificationService);
    }

    static Stream<Arguments> productsDelayed() {
        return Stream.of(
                Arguments.of("NORMAL out of stock with lead time", normal(10, 0)),
                Arguments.of("SEASONAL in season, out of stock, restock before season end",
                        seasonal(5, 0, TODAY.minusDays(10), TODAY.plusDays(10))),
                Arguments.of("SEASONAL out of stock, restock exactly on season end day",
                        seasonal(10, 0, TODAY.minusDays(10), TODAY.plusDays(10))),
                Arguments.of("SEASONAL on season start day (excluded from the season)",
                        seasonal(5, 3, TODAY, TODAY.plusDays(30))));
    }

    @ParameterizedTest(name = "{0} -> delay announced, stock kept")
    @MethodSource("productsDelayed")
    void announces_delay(String scenario, Product product) {
        int initialAvailable = product.getAvailable();

        handle(product);

        assertThat(product.getAvailable()).isEqualTo(initialAvailable);
        verify(notificationService).sendDelayNotification(product.getLeadTime(), product.getName());
        verifyNoMoreInteractions(notificationService);
    }

    static Stream<Arguments> seasonalProductsOutOfStock() {
        return Stream.of(
                Arguments.of("in season, out of stock, restock after season end",
                        seasonal(20, 0, TODAY.minusDays(10), TODAY.plusDays(10)), 0),
                Arguments.of("before season, restock before season end (stock kept)",
                        seasonal(5, 3, TODAY.plusDays(10), TODAY.plusDays(30)), 3),
                Arguments.of("before season, restock after season end",
                        seasonal(40, 3, TODAY.plusDays(10), TODAY.plusDays(30)), 0),
                Arguments.of("after season",
                        seasonal(5, 3, TODAY.minusDays(30), TODAY.minusDays(10)), 0),
                Arguments.of("on season end day (excluded from the season)",
                        seasonal(5, 3, TODAY.minusDays(30), TODAY), 0));
    }

    @ParameterizedTest(name = "SEASONAL {0} -> out of stock notified")
    @MethodSource("seasonalProductsOutOfStock")
    void notifies_seasonal_product_out_of_stock(String scenario, Product product, int expectedAvailable) {
        handle(product);

        assertThat(product.getAvailable()).isEqualTo(expectedAvailable);
        verify(notificationService).sendOutOfStockNotification(product.getName());
        verifyNoMoreInteractions(notificationService);
    }

    static Stream<Arguments> expirableProductsUnavailable() {
        return Stream.of(
                Arguments.of("expired", expirable(5, 3, TODAY.minusDays(1))),
                Arguments.of("expiring today", expirable(5, 3, TODAY)),
                Arguments.of("not expired but out of stock", expirable(5, 0, TODAY.plusDays(10))));
    }

    @ParameterizedTest(name = "EXPIRABLE {0} -> expiration notified, stock emptied")
    @MethodSource("expirableProductsUnavailable")
    void notifies_expiration(String scenario, Product product) {
        handle(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendExpirationNotification(product.getName(), product.getExpiryDate());
        verifyNoMoreInteractions(notificationService);
    }

    @Test
    void does_nothing_for_normal_product_out_of_stock_without_lead_time() {
        Product product = normal(0, 0);

        productService.handleNormalProduct(product);

        assertThat(product.getAvailable()).isZero();
        verifyNoInteractions(notificationService);
    }

    private void handle(Product product) {
        switch (product.getType()) {
            case "NORMAL" -> productService.handleNormalProduct(product);
            case "SEASONAL" -> productService.handleSeasonalProduct(product, TODAY);
            case "EXPIRABLE" -> productService.handleExpirableProduct(product, TODAY);
            default -> throw new IllegalArgumentException("Unexpected type " + product.getType());
        }
    }
}
