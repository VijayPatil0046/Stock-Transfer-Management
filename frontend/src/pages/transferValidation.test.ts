import { describe, expect, it } from "vitest";
import type { StockRow } from "../api";
import { validateTransferDraft } from "./transferValidation";

const sourceId = "warehouse-a";
const destinationId = "warehouse-b";
const productId = "product-a";
const stock = [{ productId, available: 8 } as StockRow];

describe("validateTransferDraft", () => {
  it("rejects the same source and destination", () => {
    expect(validateTransferDraft(sourceId, sourceId, [{ productId, quantity: "1" }], stock))
      .toBe("Source and destination warehouses must be different.");
  });

  it("rejects duplicate products and quantities above available stock", () => {
    expect(validateTransferDraft(sourceId, destinationId, [
      { productId, quantity: "3" },
      { productId, quantity: "2" },
    ], stock)).toBe("A product can only appear once in a transfer.");

    expect(validateTransferDraft(sourceId, destinationId, [{ productId, quantity: "9" }], stock))
      .toBe("A line quantity exceeds the available stock at the source.");
  });

  it("accepts unique whole-unit lines within available stock", () => {
    expect(validateTransferDraft(sourceId, destinationId, [{ productId, quantity: "8" }], stock)).toBeNull();
  });
});
