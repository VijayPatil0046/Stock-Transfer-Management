import type { StockRow } from "../api";

export interface TransferDraftLine {
  productId: string;
  quantity: string;
}

export function validateTransferDraft(
  sourceId: string,
  destinationId: string,
  lines: TransferDraftLine[],
  stock: StockRow[],
): string | null {
  if (!sourceId || !destinationId) return "Choose both source and destination warehouses.";
  if (sourceId === destinationId) return "Source and destination warehouses must be different.";
  if (lines.length < 1 || lines.length > 20) return "A transfer must have between 1 and 20 line items.";
  const seen = new Set<string>();
  const availableByProduct = new Map(stock.map((row) => [row.productId, row.available]));
  for (const line of lines) {
    const quantity = Number(line.quantity);
    if (!line.productId || !Number.isInteger(quantity) || quantity < 1) return "Each line needs a product and a whole quantity of at least 1.";
    if (seen.has(line.productId)) return "A product can only appear once in a transfer.";
    seen.add(line.productId);
    if (quantity > (availableByProduct.get(line.productId) ?? 0)) return "A line quantity exceeds the available stock at the source.";
  }
  return null;
}
