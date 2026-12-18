import { afterEach, describe, expect, it, vi } from "vitest";
import { cleanup, render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { api, type TransferDetail } from "../api";
import { ToastProvider } from "../components/Toast";
import TransferDetailPage from "./TransferDetailPage";

vi.mock("../api", async (importOriginal) => {
  const actual = await importOriginal<typeof import("../api")>();
  return { ...actual, api: { ...actual.api, transfer: vi.fn() } };
});

const transfer: TransferDetail = {
  id: "transfer-1",
  transferNumber: "TRF-20261218-0001",
  sourceWarehouse: { id: "source", code: "BLR01", name: "Bengaluru", active: true },
  destinationWarehouse: { id: "destination", code: "MUM01", name: "Mumbai", active: true },
  status: "PENDING",
  lineCount: 1,
  totalUnits: 3,
  notes: null,
  requestedBy: null,
  createdAt: "2026-12-18T00:00:00Z",
  updatedAt: "2026-12-18T00:00:00Z",
  completedAt: null,
  version: 0,
  lines: [],
  history: [],
  movements: [],
  allowedActions: ["APPROVE", "REJECT", "CANCEL"],
};

describe("TransferDetailPage actions", () => {
  afterEach(() => cleanup());

  it("shows only the actions allowed for the current transfer status", async () => {
    vi.mocked(api.transfer).mockResolvedValue(transfer);
    render(
      <MemoryRouter initialEntries={["/transfers/transfer-1"]}>
        <ToastProvider>
          <Routes><Route path="/transfers/:id" element={<TransferDetailPage />} /></Routes>
        </ToastProvider>
      </MemoryRouter>,
    );

    expect(await screen.findByRole("button", { name: "Approve" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Reject" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Cancel" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Dispatch" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Complete" })).not.toBeInTheDocument();
  });
});
