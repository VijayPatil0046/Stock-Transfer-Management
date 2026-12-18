package com.zetwerk.stm.service;

import com.zetwerk.stm.domain.MovementType;
import com.zetwerk.stm.domain.Product;
import com.zetwerk.stm.domain.StockMovement;
import com.zetwerk.stm.domain.StockTransfer;
import com.zetwerk.stm.domain.StockTransferItem;
import com.zetwerk.stm.domain.TransferAction;
import com.zetwerk.stm.domain.TransferStateMachine;
import com.zetwerk.stm.domain.TransferStatus;
import com.zetwerk.stm.domain.TransferStatusHistory;
import com.zetwerk.stm.domain.Warehouse;
import com.zetwerk.stm.domain.WarehouseStock;
import com.zetwerk.stm.domain.WarehouseStockId;
import com.zetwerk.stm.dto.TransferDtos.CreateTransferRequest;
import com.zetwerk.stm.dto.TransferDtos.StatusHistoryResponse;
import com.zetwerk.stm.dto.TransferDtos.TransferDetailResponse;
import com.zetwerk.stm.dto.TransferDtos.TransferLineRequest;
import com.zetwerk.stm.dto.TransferDtos.TransferLineResponse;
import com.zetwerk.stm.dto.TransferDtos.TransferSummaryResponse;
import com.zetwerk.stm.dto.TransferDtos.WarehouseSummary;
import com.zetwerk.stm.dto.WarehouseDtos.StockMovementResponse;
import com.zetwerk.stm.exception.ApiException;
import com.zetwerk.stm.exception.ErrorCode;
import com.zetwerk.stm.exception.InsufficientStockException;
import com.zetwerk.stm.exception.InsufficientStockException.ShortageDetail;
import com.zetwerk.stm.repository.ProductRepository;
import com.zetwerk.stm.repository.StockMovementRepository;
import com.zetwerk.stm.repository.StockTransferItemRepository;
import com.zetwerk.stm.repository.StockTransferRepository;
import com.zetwerk.stm.repository.TransferStatusHistoryRepository;
import com.zetwerk.stm.repository.WarehouseStockRepository;
import com.zetwerk.stm.security.AuthenticatedUser;
import com.zetwerk.stm.security.CurrentUserService;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private final WarehouseService warehouseService;
    private final ProductRepository productRepository;
    private final WarehouseStockRepository stockRepository;
    private final StockTransferRepository transferRepository;
    private final StockTransferItemRepository itemRepository;
    private final TransferStatusHistoryRepository historyRepository;
    private final StockMovementRepository movementRepository;
    private final TransferStateMachine stateMachine;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;

    public TransferService(
            WarehouseService warehouseService,
            ProductRepository productRepository,
            WarehouseStockRepository stockRepository,
            StockTransferRepository transferRepository,
            StockTransferItemRepository itemRepository,
            TransferStatusHistoryRepository historyRepository,
            StockMovementRepository movementRepository,
            TransferStateMachine stateMachine,
            CurrentUserService currentUserService,
            AuditService auditService) {
        this.warehouseService = warehouseService;
        this.productRepository = productRepository;
        this.stockRepository = stockRepository;
        this.transferRepository = transferRepository;
        this.itemRepository = itemRepository;
        this.historyRepository = historyRepository;
        this.movementRepository = movementRepository;
        this.stateMachine = stateMachine;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
    }

    @Transactional
    public TransferDetailResponse createTransfer(CreateTransferRequest req) {
        AuthenticatedUser actor = currentUserService.requireUser();
        currentUserService.requireWarehouseAccess(req.sourceWarehouseId());
        if (req.sourceWarehouseId().equals(req.destinationWarehouseId())) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    ErrorCode.SAME_WAREHOUSE,
                    "Source and destination warehouses must be different");
        }

        Warehouse source = warehouseService.requireWarehouse(req.sourceWarehouseId());
        Warehouse destination = warehouseService.requireWarehouse(req.destinationWarehouseId());

        if (!source.isActive()) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    ErrorCode.WAREHOUSE_INACTIVE,
                    "Source warehouse is inactive: " + source.getCode());
        }
        if (!destination.isActive()) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    ErrorCode.WAREHOUSE_INACTIVE,
                    "Destination warehouse is inactive: " + destination.getCode());
        }

        Set<UUID> seenProducts = new HashSet<>();
        for (TransferLineRequest line : req.lines()) {
            if (!seenProducts.add(line.productId())) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        ErrorCode.VALIDATION_ERROR,
                        "Duplicate productId in transfer lines: " + line.productId());
            }
        }

        List<TransferLineRequest> sortedLines = req.lines().stream()
                .sorted(Comparator.comparing(line -> line.productId().toString()))
                .toList();

        Map<UUID, Product> productsById = new HashMap<>();
        for (TransferLineRequest line : sortedLines) {
            Product product = productRepository.findById(line.productId())
                    .orElseThrow(() -> new ApiException(
                            HttpStatus.NOT_FOUND,
                            ErrorCode.PRODUCT_NOT_FOUND,
                            "Product not found: " + line.productId()));
            productsById.put(product.getId(), product);
        }

        // Lock source stock rows in deterministic (warehouseId, productId) order
        Map<UUID, WarehouseStock> lockedSourceStock = new HashMap<>();
        List<ShortageDetail> shortages = new ArrayList<>();

        for (TransferLineRequest line : sortedLines) {
            Product product = productsById.get(line.productId());
            WarehouseStock stock = stockRepository.findByIdForUpdate(source.getId(), product.getId()).orElse(null);
            int available = stock != null ? stock.getAvailable() : 0;
            if (available < line.quantity()) {
                shortages.add(new ShortageDetail(
                        product.getId(),
                        product.getSku(),
                        product.getName(),
                        line.quantity(),
                        available));
            } else {
                lockedSourceStock.put(product.getId(), stock);
            }
        }

        if (!shortages.isEmpty()) {
            throw new InsufficientStockException(shortages);
        }

        for (TransferLineRequest line : sortedLines) {
            WarehouseStock stock = lockedSourceStock.get(line.productId());
            stock.setReserved(stock.getReserved() + line.quantity());
            stockRepository.save(stock);
        }

        StockTransfer transfer = new StockTransfer();
        transfer.setTransferNumber(generateTransferNumber());
        transfer.setSourceWarehouse(source);
        transfer.setDestinationWarehouse(destination);
        transfer.setStatus(TransferStatus.PENDING);
        transfer.setNotes(trimOrNull(req.notes()));
        transfer.setRequestedBy(actor.name());
        transfer = transferRepository.save(transfer);

        List<StockTransferItem> items = new ArrayList<>();
        for (TransferLineRequest line : sortedLines) {
            items.add(new StockTransferItem(transfer, productsById.get(line.productId()), line.quantity()));
        }
        itemRepository.saveAll(items);

        String initialComment = transfer.getNotes() != null ? transfer.getNotes() : "Transfer submitted";
        historyRepository.save(new TransferStatusHistory(transfer, null, TransferStatus.PENDING, initialComment));
        auditService.record(
                actor,
                "TRANSFER_CREATED",
                "TRANSFER",
                transfer.getId(),
                transfer.getTransferNumber() + " from " + source.getCode() + " to " + destination.getCode());

        transferRepository.flush();
        return getTransfer(transfer.getId());
    }

    @Transactional
    public TransferDetailResponse transitionTransfer(UUID transferId, TransferAction action, String comment) {
        AuthenticatedUser actor = currentUserService.requireUser();
        StockTransfer transfer = transferRepository.findByIdForUpdate(transferId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.TRANSFER_NOT_FOUND,
                        "Transfer not found: " + transferId));
        currentUserService.requireTransferAccess(
                transfer.getSourceWarehouse().getId(),
                transfer.getDestinationWarehouse().getId());
        if (!currentUserService.canPerformTransferAction(
                actor,
                transfer.getSourceWarehouse().getId(),
                transfer.getDestinationWarehouse().getId(),
                action)) {
            throw new ApiException(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, "You are not allowed to perform this transfer action");
        }

        TransferStatus fromStatus = transfer.getStatus();
        TransferStatus toStatus = stateMachine.transition(fromStatus, action);
        List<StockTransferItem> items = itemRepository.findAllByTransferIdWithProduct(transferId);

        if (stateMachine.releasesReservation(toStatus)) {
            releaseSourceReservations(transfer.getSourceWarehouse().getId(), items);
        } else if (stateMachine.commitsStock(toStatus)) {
            commitStockTransfer(transfer, items);
            transfer.setCompletedAt(Instant.now());
        }

        transfer.setStatus(toStatus);
        transferRepository.save(transfer);
        historyRepository.save(new TransferStatusHistory(transfer, fromStatus, toStatus, trimOrNull(comment)));
        auditService.record(
                actor,
                "TRANSFER_" + toStatus.name(),
                "TRANSFER",
                transfer.getId(),
                transfer.getTransferNumber() + (comment == null || comment.isBlank() ? "" : ": " + trimOrNull(comment)));
        transferRepository.flush();

        return getTransfer(transferId);
    }

    @Transactional(readOnly = true)
    public Page<TransferSummaryResponse> listTransfers(
            TransferStatus status,
            UUID sourceId,
            UUID destinationId,
            Instant from,
            Instant to,
            String q,
            Pageable pageable) {
        AuthenticatedUser actor = currentUserService.requireUser();
        Specification<StockTransfer> spec = buildSpec(
                status, sourceId, destinationId, from, to, q, actor.warehouseId());
        Page<StockTransfer> page = transferRepository.findAll(spec, pageable);
        return mapTransferSummaryPage(page);
    }

    @Transactional(readOnly = true)
    public List<TransferSummaryResponse> listAllMatchingForExport(
            TransferStatus status,
            UUID sourceId,
            UUID destinationId,
            Instant from,
            Instant to,
            String q) {
        AuthenticatedUser actor = currentUserService.requireUser();
        Specification<StockTransfer> spec = buildSpec(
                status, sourceId, destinationId, from, to, q, actor.warehouseId());
        List<StockTransfer> transfers = transferRepository.findAll(
                spec,
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
        return mapTransferSummaryList(transfers);
    }

    @Transactional(readOnly = true)
    public TransferDetailResponse getTransfer(UUID transferId) {
        AuthenticatedUser actor = currentUserService.requireUser();
        StockTransfer transfer = transferRepository.findByIdWithWarehouses(transferId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.TRANSFER_NOT_FOUND,
                        "Transfer not found: " + transferId));
        currentUserService.requireTransferAccess(
                transfer.getSourceWarehouse().getId(),
                transfer.getDestinationWarehouse().getId());

        List<TransferLineResponse> lines = itemRepository.findAllByTransferIdWithProduct(transferId).stream()
                .map(i -> new TransferLineResponse(
                        i.getId(),
                        i.getProduct().getId(),
                        i.getProduct().getSku(),
                        i.getProduct().getName(),
                        i.getProduct().getUnit(),
                        i.getQuantity()))
                .toList();

        List<StatusHistoryResponse> history = historyRepository.findAllByTransferIdOrderByChangedAtAsc(transferId).stream()
                .map(h -> new StatusHistoryResponse(
                        h.getId(),
                        h.getFromStatus(),
                        h.getToStatus(),
                        h.getComment(),
                        h.getChangedAt()))
                .toList();

        List<StockMovementResponse> movements = movementRepository.findAllByTransferIdWithDetails(transferId).stream()
                .map(m -> new StockMovementResponse(
                        m.getId(),
                        m.getWarehouse().getId(),
                        m.getWarehouse().getCode(),
                        m.getProduct().getId(),
                        m.getProduct().getSku(),
                        m.getProduct().getName(),
                        m.getProduct().getUnit(),
                        m.getType().name(),
                        m.getQuantityChange(),
                        m.getQuantityBefore(),
                        m.getQuantityAfter(),
                        transfer.getId(),
                        transfer.getTransferNumber(),
                        m.getReason(),
                        m.getCreatedAt()))
                .toList();

        return new TransferDetailResponse(
                transfer.getId(),
                transfer.getTransferNumber(),
                toWarehouseSummary(transfer.getSourceWarehouse()),
                toWarehouseSummary(transfer.getDestinationWarehouse()),
                transfer.getStatus(),
                transfer.getNotes(),
                transfer.getRequestedBy(),
                transfer.getVersion(),
                transfer.getCreatedAt(),
                transfer.getUpdatedAt(),
                transfer.getCompletedAt(),
                lines,
                history,
                movements,
                stateMachine.allowedActions(transfer.getStatus()).stream()
                        .filter(action -> currentUserService.canPerformTransferAction(
                                actor,
                                transfer.getSourceWarehouse().getId(),
                                transfer.getDestinationWarehouse().getId(),
                                action))
                        .toList());
    }

    public Page<TransferSummaryResponse> mapTransferSummaryPage(Page<StockTransfer> page) {
        Map<UUID, List<StockTransferItem>> itemsByTransfer = batchFetchItems(
                page.getContent().stream().map(StockTransfer::getId).toList());
        return page.map(t -> toSummaryResponse(t, itemsByTransfer.getOrDefault(t.getId(), List.of())));
    }

    public List<TransferSummaryResponse> mapTransferSummaryList(List<StockTransfer> transfers) {
        Map<UUID, List<StockTransferItem>> itemsByTransfer = batchFetchItems(
                transfers.stream().map(StockTransfer::getId).toList());
        return transfers.stream()
                .map(t -> toSummaryResponse(t, itemsByTransfer.getOrDefault(t.getId(), List.of())))
                .toList();
    }

    private void releaseSourceReservations(UUID sourceWarehouseId, List<StockTransferItem> items) {
        List<StockTransferItem> sorted = items.stream()
                .sorted(Comparator.comparing(i -> i.getProduct().getId().toString()))
                .toList();
        for (StockTransferItem item : sorted) {
            WarehouseStock stock = stockRepository.findByIdForUpdate(sourceWarehouseId, item.getProduct().getId())
                    .orElseThrow(() -> new IllegalStateException("Source stock row missing for reservation release"));
            int updatedReserved = stock.getReserved() - item.getQuantity();
            if (updatedReserved < 0) {
                throw new IllegalStateException("Reserved balance underflow for product " + item.getProduct().getSku());
            }
            stock.setReserved(updatedReserved);
            stockRepository.save(stock);
        }
    }

    private void commitStockTransfer(StockTransfer transfer, List<StockTransferItem> items) {
        UUID srcId = transfer.getSourceWarehouse().getId();
        UUID dstId = transfer.getDestinationWarehouse().getId();

        // Ensure destination stock rows exist before locking in global deterministic order
        for (StockTransferItem item : items) {
            stockRepository.ensureStockRowExists(dstId, item.getProduct().getId());
        }

        // Lock ALL involved (warehouseId, productId) rows in strict deterministic order to prevent deadlocks
        TreeSet<WarehouseStockId> lockKeys = new TreeSet<>(
                Comparator.comparing((WarehouseStockId k) -> k.getWarehouseId().toString())
                        .thenComparing(k -> k.getProductId().toString()));

        for (StockTransferItem item : items) {
            UUID prodId = item.getProduct().getId();
            lockKeys.add(new WarehouseStockId(srcId, prodId));
            lockKeys.add(new WarehouseStockId(dstId, prodId));
        }

        Map<WarehouseStockId, WarehouseStock> locked = new HashMap<>();
        for (WarehouseStockId key : lockKeys) {
            WarehouseStock stock = stockRepository.findByIdForUpdate(key.getWarehouseId(), key.getProductId())
                    .orElseThrow(() -> new IllegalStateException("Stock row missing for " + key));
            locked.put(key, stock);
        }

        String reason = "Transfer " + transfer.getTransferNumber() + " completed";
        List<StockTransferItem> sortedItems = items.stream()
                .sorted(Comparator.comparing(i -> i.getProduct().getId().toString()))
                .toList();

        for (StockTransferItem item : sortedItems) {
            int qty = item.getQuantity();
            Product product = item.getProduct();

            WarehouseStock srcStock = locked.get(new WarehouseStockId(srcId, product.getId()));
            int srcBefore = srcStock.getQuantity();
            int srcAfter = srcBefore - qty;
            int srcReservedAfter = srcStock.getReserved() - qty;
            if (srcAfter < 0 || srcReservedAfter < 0) {
                throw new IllegalStateException("Invalid source balance while completing transfer " + transfer.getTransferNumber());
            }
            srcStock.setQuantity(srcAfter);
            srcStock.setReserved(srcReservedAfter);
            stockRepository.save(srcStock);

            WarehouseStock dstStock = locked.get(new WarehouseStockId(dstId, product.getId()));
            int dstBefore = dstStock.getQuantity();
            int dstAfter = dstBefore + qty;
            dstStock.setQuantity(dstAfter);
            stockRepository.save(dstStock);

            movementRepository.save(new StockMovement(
                    transfer.getSourceWarehouse(),
                    product,
                    MovementType.TRANSFER_OUT,
                    -qty,
                    srcBefore,
                    srcAfter,
                    transfer,
                    reason));

            movementRepository.save(new StockMovement(
                    transfer.getDestinationWarehouse(),
                    product,
                    MovementType.TRANSFER_IN,
                    qty,
                    dstBefore,
                    dstAfter,
                    transfer,
                    reason));
        }
    }

    private Specification<StockTransfer> buildSpec(
            TransferStatus status,
            UUID sourceId,
            UUID destinationId,
            Instant from,
            Instant to,
            String q,
            UUID managerWarehouseId) {
        return (root, query, cb) -> {
            if (query != null && Long.class != query.getResultType() && long.class != query.getResultType()) {
                root.fetch("sourceWarehouse");
                root.fetch("destinationWarehouse");
            }
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (sourceId != null) {
                predicates.add(cb.equal(root.get("sourceWarehouse").get("id"), sourceId));
            }
            if (destinationId != null) {
                predicates.add(cb.equal(root.get("destinationWarehouse").get("id"), destinationId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("transferNumber")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("notes"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("requestedBy"), "")), pattern)));
            }
            if (managerWarehouseId != null) {
                predicates.add(cb.or(
                        cb.equal(root.get("sourceWarehouse").get("id"), managerWarehouseId),
                        cb.equal(root.get("destinationWarehouse").get("id"), managerWarehouseId)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Map<UUID, List<StockTransferItem>> batchFetchItems(List<UUID> transferIds) {
        if (transferIds.isEmpty()) {
            return Map.of();
        }
        return itemRepository.findAllByTransferIdInWithProduct(transferIds).stream()
                .collect(Collectors.groupingBy(i -> i.getTransfer().getId()));
    }

    private TransferSummaryResponse toSummaryResponse(StockTransfer t, List<StockTransferItem> items) {
        int totalUnits = items.stream().mapToInt(StockTransferItem::getQuantity).sum();
        return new TransferSummaryResponse(
                t.getId(),
                t.getTransferNumber(),
                toWarehouseSummary(t.getSourceWarehouse()),
                toWarehouseSummary(t.getDestinationWarehouse()),
                t.getStatus(),
                items.size(),
                totalUnits,
                t.getNotes(),
                t.getRequestedBy(),
                t.getCreatedAt(),
                t.getUpdatedAt(),
                t.getCompletedAt());
    }

    private WarehouseSummary toWarehouseSummary(Warehouse w) {
        return new WarehouseSummary(w.getId(), w.getCode(), w.getName(), w.isActive());
    }

    private String generateTransferNumber() {
        long seq = transferRepository.nextTransferSequence();
        String datePart = LocalDate.now(ZoneOffset.UTC).format(DATE_FORMAT);
        return String.format("TRF-%s-%04d", datePart, seq);
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
