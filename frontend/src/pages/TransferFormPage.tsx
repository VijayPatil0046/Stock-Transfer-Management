import { type FormEvent, useEffect, useMemo, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ArrowLeft, Plus, Trash2 } from "lucide-react";
import { api, ApiError, type Product, type StockRow, type StockShortage, type Warehouse } from "../api";
import { ErrorState, LoadingState, PageHeading } from "../components/Shared";
import { useToast } from "../components/Toast";
import { validateTransferDraft, type TransferDraftLine } from "./transferValidation";
import { useAuth } from "../auth/AuthContext";

export default function TransferFormPage() {
  const navigate = useNavigate();
  const toast = useToast();
  const { user } = useAuth();
  const [warehouses, setWarehouses] = useState<Array<Pick<Warehouse, "id" | "code" | "name" | "active">>>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [stock, setStock] = useState<StockRow[]>([]);
  const [sourceId, setSourceId] = useState("");
  const [destinationId, setDestinationId] = useState("");
  const [lines, setLines] = useState<TransferDraftLine[]>([{ productId: "", quantity: "1" }]);
  const [notes, setNotes] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [shortages, setShortages] = useState<StockShortage[]>([]);

  useEffect(() => {
    Promise.all([api.transferWarehouseOptions(), api.products()])
      .then(([warehouseList, productList]) => {
        setWarehouses(warehouseList);
        setProducts(productList);
        if (user?.role === "WAREHOUSE_MANAGER" && user.warehouseId) setSourceId(user.warehouseId);
      })
      .catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Could not load transfer options"))
      .finally(() => setLoading(false));
  }, [user]);

  useEffect(() => {
    if (!sourceId) { setStock([]); return; }
    setStock([]);
    api.warehouseStock(sourceId)
      .then(setStock)
      .catch((reason: unknown) => {
        setStock([]);
        toast.error(reason instanceof Error ? reason.message : "Could not load source stock");
      });
  }, [sourceId, toast]);

  const availableByProduct = useMemo(() => new Map(stock.map((row) => [row.productId, row.available])), [stock]);

  function updateLine(index: number, patch: Partial<TransferDraftLine>) {
    setLines((current) => current.map((line, i) => i === index ? { ...line, ...patch } : line));
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    const validation = validateTransferDraft(sourceId, destinationId, lines, stock);
    if (validation) { setError(validation); setShortages([]); return; }
    setError("");
    setShortages([]);
    setSaving(true);
    try {
      const created = await api.createTransfer({
        sourceWarehouseId: sourceId,
        destinationWarehouseId: destinationId,
        lines: lines.map((line) => ({ productId: line.productId, quantity: Number(line.quantity) })),
        notes: notes.trim() || undefined,
      });
      toast.success(`Transfer ${created.transferNumber} created`);
      navigate(`/transfers/${created.id}`);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not create transfer");
      if (reason instanceof ApiError && reason.code === "INSUFFICIENT_STOCK") {
        setShortages(reason.details.filter(isStockShortage));
      }
    } finally { setSaving(false); }
  }

  function isStockShortage(value: unknown): value is StockShortage {
    if (typeof value !== "object" || value === null) return false;
    return "productId" in value
      && typeof value.productId === "string"
      && "sku" in value
      && typeof value.sku === "string"
      && "productName" in value
      && typeof value.productName === "string"
      && "requested" in value
      && typeof value.requested === "number"
      && "available" in value
      && typeof value.available === "number";
  }

  if (loading) return <LoadingState label="Loading warehouses and products…" />;

  return (
    <>
      <Link to="/transfers" className="mb-5 inline-flex items-center gap-2 text-sm font-medium text-slate-500 hover:text-slate-800"><ArrowLeft className="h-4 w-4" /> Transfer history</Link>
      <PageHeading title="Create transfer" description="Reserve available stock at the source warehouse." />
      <form onSubmit={submit} className="space-y-6">
        {error && <div className="space-y-2"><ErrorState message={error} />{shortages.map((shortage) => <div key={shortage.productId} className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900"><span className="font-semibold">{shortage.sku} · {shortage.productName}</span><span className="ml-2">Requested {shortage.requested}, only {shortage.available} available.</span></div>)}</div>}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card sm:p-6">
          <h2 className="font-semibold text-slate-900">Transfer route</h2>
          <div className="mt-4 grid gap-4 md:grid-cols-2">
            <label className="text-sm font-medium text-slate-700">Source warehouse
              <select className="field mt-2" required disabled={user?.role === "WAREHOUSE_MANAGER"} value={sourceId} onChange={(event) => setSourceId(event.target.value)}><option value="">Select source</option>{warehouses.map((warehouse) => <option key={warehouse.id} value={warehouse.id}>{warehouse.code} — {warehouse.name}</option>)}</select>
            </label>
            <label className="text-sm font-medium text-slate-700">Destination warehouse
              <select className="field mt-2" required value={destinationId} onChange={(event) => setDestinationId(event.target.value)}><option value="">Select destination</option>{warehouses.filter((warehouse) => warehouse.id !== sourceId).map((warehouse) => <option key={warehouse.id} value={warehouse.id}>{warehouse.code} — {warehouse.name}</option>)}</select>
            </label>
          </div>
        </section>

        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
          <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4"><div><h2 className="font-semibold text-slate-900">Items to transfer</h2><p className="mt-0.5 text-xs text-slate-500">Available counts refresh when you change the source.</p></div><button type="button" className="secondary-button" disabled={lines.length >= 20} onClick={() => setLines((current) => [...current, { productId: "", quantity: "1" }])}><Plus className="h-4 w-4" /> Add line</button></div>
          <div className="divide-y divide-slate-100">
            {lines.map((line, index) => {
              const row = stock.find((item) => item.productId === line.productId);
              return <div key={index} className="grid items-end gap-3 p-4 sm:grid-cols-[1fr_150px_120px_42px] sm:p-5">
                <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">Product
                  <select className="field mt-2 text-sm normal-case" required value={line.productId} onChange={(event) => updateLine(index, { productId: event.target.value })}><option value="">Select product</option>{products.map((product) => <option key={product.id} value={product.id}>{product.sku} — {product.name}</option>)}</select>
                </label>
                <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">Quantity
                  <input className="field mt-2 text-sm normal-case" type="number" min="1" step="1" required value={line.quantity} onChange={(event) => updateLine(index, { quantity: event.target.value })} />
                </label>
                <div className="pb-2 text-xs text-slate-500 sm:text-right">{row ? `${row.available} available` : sourceId ? `${availableByProduct.get(line.productId) ?? 0} available` : "Select source"}</div>
                <button type="button" className="mb-1 rounded-lg p-2 text-slate-400 hover:bg-rose-50 hover:text-rose-600 disabled:opacity-30" aria-label="Remove line" disabled={lines.length === 1} onClick={() => setLines((current) => current.filter((_, i) => i !== index))}><Trash2 className="h-4 w-4" /></button>
              </div>;
            })}
          </div>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card sm:p-6">
          <h2 className="font-semibold text-slate-900">Additional details</h2>
          <div className="mt-4 grid gap-4 md:grid-cols-2">
            <div className="text-sm font-medium text-slate-700">Requested by<p className="mt-2 text-slate-500">{user?.name}</p></div>
            <label className="text-sm font-medium text-slate-700">Notes <span className="font-normal text-slate-400">(optional)</span><input className="field mt-2" maxLength={250} value={notes} onChange={(event) => setNotes(event.target.value)} placeholder="Add context for the receiving team" /></label>
          </div>
        </section>
        <div className="flex justify-end gap-3"><Link className="secondary-button" to="/transfers">Cancel</Link><button className="primary-button min-w-40" disabled={saving}>{saving ? "Creating…" : "Create transfer"}</button></div>
      </form>
    </>
  );
}
