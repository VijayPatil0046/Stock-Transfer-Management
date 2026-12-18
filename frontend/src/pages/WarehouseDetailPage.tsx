import { type FormEvent, useCallback, useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ArrowLeft, ArrowDown, ArrowUp, ClipboardList, Package } from "lucide-react";
import { api, type Page, type Product, type StockMovement, type StockRow, type Warehouse } from "../api";
import { EmptyState, ErrorState, formatDate, LoadingState, PageHeading } from "../components/Shared";
import { useToast } from "../components/Toast";

export default function WarehouseDetailPage() {
  const { id = "" } = useParams();
  const toast = useToast();
  const [warehouse, setWarehouse] = useState<Warehouse | null>(null);
  const [stock, setStock] = useState<StockRow[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [movements, setMovements] = useState<Page<StockMovement> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);
  const [showAdjustment, setShowAdjustment] = useState(false);
  const [form, setForm] = useState({ productId: "", delta: "", reason: "" });

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [warehouseData, stockData, movementData, productList] = await Promise.all([
        api.warehouse(id), api.warehouseStock(id), api.warehouseMovements(id), api.products(),
      ]);
      setWarehouse(warehouseData);
      setStock(stockData);
      setMovements(movementData);
      setProducts(productList);
    } catch (reason) { setError(reason instanceof Error ? reason.message : "Could not load warehouse"); }
    finally { setLoading(false); }
  }, [id]);

  useEffect(() => { void load(); }, [load]);

  async function adjust(event: FormEvent) {
    event.preventDefault();
    if (!form.productId || form.delta === "" || Number(form.delta) === 0 || !form.reason.trim()) return;
    setSaving(true);
    try {
      await api.adjustStock(id, { productId: form.productId, delta: Number(form.delta), reason: form.reason.trim() });
      toast.success("Stock adjusted and ledger updated");
      setForm({ productId: "", delta: "", reason: "" });
      setShowAdjustment(false);
      await load();
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : "Could not adjust stock"); }
    finally { setSaving(false); }
  }

  if (loading) return <LoadingState />;
  if (error || !warehouse) return <ErrorState message={error || "Warehouse not found"} retry={() => void load()} />;

  return (
    <>
      <Link to="/warehouses" className="mb-5 inline-flex items-center gap-2 text-sm font-medium text-slate-500 hover:text-slate-800"><ArrowLeft className="h-4 w-4" /> Warehouses</Link>
      <PageHeading
        title={warehouse.name}
        description={`${warehouse.code}${warehouse.address ? ` · ${warehouse.address}` : ""}`}
        action={<button className="primary-button" onClick={() => setShowAdjustment((open) => !open)}><ClipboardList className="h-4 w-4" /> Adjust stock</button>}
      />

      {showAdjustment && <form onSubmit={adjust} className="mb-6 grid gap-3 rounded-2xl border border-teal-100 bg-teal-50/50 p-5 md:grid-cols-4">
        <select className="field" value={form.productId} required onChange={(event) => setForm({ ...form, productId: event.target.value })}>
          <option value="">Select product</option>
          {products.map((product) => <option key={product.id} value={product.id}>{product.sku} — {product.name}</option>)}
        </select>
        <input className="field" type="number" step="1" placeholder="Quantity change (+/-)" value={form.delta} required onChange={(event) => setForm({ ...form, delta: event.target.value })} />
        <input className="field" placeholder="Adjustment reason" value={form.reason} maxLength={250} required onChange={(event) => setForm({ ...form, reason: event.target.value })} />
        <button className="primary-button" disabled={saving}>{saving ? "Saving…" : "Apply adjustment"}</button>
      </form>}

      <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
        <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4"><div><h2 className="font-semibold text-slate-900">Inventory</h2><p className="mt-0.5 text-xs text-slate-500">Available stock excludes units reserved by open transfers</p></div><span className="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-semibold text-slate-600">{stock.length} SKUs</span></div>
        {stock.length === 0 ? <EmptyState title="No inventory in this warehouse" detail="Adjust stock to add the first product balance." /> : (
          <div className="overflow-x-auto"><table className="w-full min-w-[650px] text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500"><tr><th className="px-5 py-3">Product</th><th className="px-5 py-3 text-right">On hand</th><th className="px-5 py-3 text-right">Reserved</th><th className="px-5 py-3 text-right">Available</th><th className="px-5 py-3 text-right">Updated</th></tr></thead>
            <tbody className="divide-y divide-slate-100">{stock.map((row) => <tr key={row.productId}>
              <td className="px-5 py-4"><div className="flex items-center gap-3"><div className="rounded-lg bg-slate-100 p-2 text-slate-500"><Package className="h-4 w-4" /></div><div><p className="font-medium text-slate-800">{row.productName}</p><p className="text-xs text-slate-500">{row.sku}</p></div></div></td>
              <td className="px-5 py-4 text-right tabular-nums text-slate-700">{row.quantity} {row.unit}</td>
              <td className="px-5 py-4 text-right tabular-nums text-slate-500">{row.reserved}</td>
              <td className={`px-5 py-4 text-right font-semibold tabular-nums ${row.available <= 10 ? "text-amber-700" : "text-slate-900"}`}>{row.available}</td>
              <td className="px-5 py-4 text-right text-xs text-slate-500">{formatDate(row.updatedAt)}</td>
            </tr>)}</tbody>
          </table></div>
        )}
      </section>

      <section id="stock-movements" className="mt-6 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
        <div className="border-b border-slate-100 px-5 py-4"><h2 className="font-semibold text-slate-900">Movement ledger</h2><p className="mt-0.5 text-xs text-slate-500">A complete record of adjustments and transfers</p></div>
        {!movements?.content.length ? <EmptyState title="No movements recorded" detail="Stock changes will appear here." /> : (
          <div className="divide-y divide-slate-100">{movements.content.map((movement) => <div key={movement.id} className="flex flex-wrap items-center gap-3 px-5 py-4">
            <div className={`rounded-lg p-2 ${movement.quantityChange >= 0 ? "bg-emerald-50 text-emerald-700" : "bg-rose-50 text-rose-700"}`}>{movement.quantityChange >= 0 ? <ArrowDown className="h-4 w-4" /> : <ArrowUp className="h-4 w-4" />}</div>
            <div className="min-w-[180px] flex-1"><p className="text-sm font-medium text-slate-800">{movement.sku} · {movement.productName}</p><p className="text-xs text-slate-500">{movement.type.replace("_", " ")}{movement.reason ? ` · ${movement.reason}` : ""}</p></div>
            <span className={`text-sm font-semibold tabular-nums ${movement.quantityChange >= 0 ? "text-emerald-700" : "text-rose-700"}`}>{movement.quantityChange > 0 ? "+" : ""}{movement.quantityChange}</span>
            <span className="w-32 text-right text-xs text-slate-400">{formatDate(movement.createdAt)}</span>
          </div>)}</div>
        )}
      </section>
    </>
  );
}
