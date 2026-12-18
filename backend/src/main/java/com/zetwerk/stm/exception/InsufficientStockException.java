package com.zetwerk.stm.exception;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;

public class InsufficientStockException extends ApiException {

    public record ShortageDetail(UUID productId, String sku, String productName, int requested, int available) {
    }

    public InsufficientStockException(List<ShortageDetail> shortages) {
        super(
                HttpStatus.UNPROCESSABLE_ENTITY,
                ErrorCode.INSUFFICIENT_STOCK,
                "Insufficient available stock for " + shortages.size() + " item(s)",
                shortages);
    }
}
