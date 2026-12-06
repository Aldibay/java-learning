
package org.example;

import java.util.*;

public class ShopService {

    public record Statistics(
            int totalProducts,
            int lowStock,
            Set<String> categories,
            Map<String, Integer> productsByCategory
    ) {
    }

    public Statistics calculate(
            List<ProductDAO.Product> products
    ) {
        Set<String> categories = new TreeSet<>();
        Map<String, Integer> counts = new TreeMap<>();

        int low = 0;

        for (ProductDAO.Product product : products) {
            categories.add(product.category());

            counts.merge(
                    product.category(),
                    1,
                    Integer::sum
            );

            if (product.stock() < 5) {
                low++;
            }
        }

        return new Statistics(
                products.size(),
                low,
                categories,
                counts
        );
    }
}
