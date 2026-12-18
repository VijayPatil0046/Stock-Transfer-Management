package com.zetwerk.stm.controller;

import com.zetwerk.stm.domain.TransferAction;
import com.zetwerk.stm.domain.TransferStatus;
import com.zetwerk.stm.dto.TransferDtos.CreateTransferRequest;
import com.zetwerk.stm.dto.TransferDtos.TransitionRequest;
import com.zetwerk.stm.dto.TransferDtos.TransferDetailResponse;
import com.zetwerk.stm.dto.TransferDtos.TransferSummaryResponse;
import com.zetwerk.stm.service.TransferService;
import jakarta.validation.Valid;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<TransferDetailResponse> createTransfer(@Valid @RequestBody CreateTransferRequest request) {
        TransferDetailResponse created = transferService.createTransfer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public Page<TransferSummaryResponse> listTransfers(
            @RequestParam(required = false) TransferStatus status,
            @RequestParam(required = false) UUID sourceId,
            @RequestParam(required = false) UUID destinationId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "createdAt", direction = Direction.DESC) Pageable pageable) {
        return transferService.listTransfers(status, sourceId, destinationId, from, to, q, pageable);
    }

    @GetMapping("/export")
    public ResponseEntity<String> exportTransfers(
            @RequestParam(required = false) TransferStatus status,
            @RequestParam(required = false) UUID sourceId,
            @RequestParam(required = false) UUID destinationId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) String q) {
        StringBuilder csv = new StringBuilder(
                "transferNumber,sourceWarehouse,destinationWarehouse,status,lineCount,totalUnits,createdAt,updatedAt,notes,requestedBy\r\n");
        for (TransferSummaryResponse transfer : transferService.listAllMatchingForExport(
                status, sourceId, destinationId, from, to, q)) {
            appendCsvRow(csv,
                    transfer.transferNumber(),
                    transfer.sourceWarehouse().code(),
                    transfer.destinationWarehouse().code(),
                    transfer.status().name(),
                    Integer.toString(transfer.lineCount()),
                    Integer.toString(transfer.totalUnits()),
                    transfer.createdAt() != null ? transfer.createdAt().toString() : "",
                    transfer.updatedAt() != null ? transfer.updatedAt().toString() : "",
                    transfer.notes(),
                    transfer.requestedBy());
        }
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"transfers.csv\"")
                .body(csv.toString());
    }

    @GetMapping("/{id}")
    public TransferDetailResponse getTransfer(@PathVariable UUID id) {
        return transferService.getTransfer(id);
    }

    @PostMapping("/{id}/approve")
    public TransferDetailResponse approve(@PathVariable UUID id, @Valid @RequestBody(required = false) TransitionRequest request) {
        return transition(id, TransferAction.APPROVE, request);
    }

    @PostMapping("/{id}/reject")
    public TransferDetailResponse reject(@PathVariable UUID id, @Valid @RequestBody(required = false) TransitionRequest request) {
        return transition(id, TransferAction.REJECT, request);
    }

    @PostMapping("/{id}/dispatch")
    public TransferDetailResponse dispatch(@PathVariable UUID id, @Valid @RequestBody(required = false) TransitionRequest request) {
        return transition(id, TransferAction.DISPATCH, request);
    }

    @PostMapping("/{id}/complete")
    public TransferDetailResponse complete(@PathVariable UUID id, @Valid @RequestBody(required = false) TransitionRequest request) {
        return transition(id, TransferAction.COMPLETE, request);
    }

    @PostMapping("/{id}/cancel")
    public TransferDetailResponse cancel(@PathVariable UUID id, @Valid @RequestBody(required = false) TransitionRequest request) {
        return transition(id, TransferAction.CANCEL, request);
    }

    private TransferDetailResponse transition(UUID id, TransferAction action, TransitionRequest request) {
        return transferService.transitionTransfer(id, action, request != null ? request.comment() : null);
    }

    private void appendCsvRow(StringBuilder csv, String... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                csv.append(',');
            }
            csv.append(escapeCsv(values[i]));
        }
        csv.append("\r\n");
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String safeValue = value;
        if (!safeValue.isEmpty() && "=+-@\t\r\n".indexOf(safeValue.charAt(0)) >= 0) {
            safeValue = "'" + safeValue;
        }
        return "\"" + safeValue.replace("\"", "\"\"") + "\"";
    }
}
