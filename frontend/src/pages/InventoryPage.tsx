import { useEffect, useMemo, useState } from "react";
import { Search } from "lucide-react";
import { api, type StockRow, type Warehouse } from "../api";
import { EmptyState, ErrorState, formatDate, LoadingState, PageHeading } from "../components/Shared";

interface InventoryEntry extends StockRow {
  warehouseCode: string;
  warehouseName: string;
}

export default function InventoryPage() {
  const [inventory, setInventory] = useState<InventoryEntry[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [query, setQuery] = useState("");

  useEffect(() => {
    let active = true;
    async function load() {
      try {
        const warehouses = await api.warehouses();
        const rows = await Promise.all(warehouses.map(async (warehouse: Warehouse) =>
          (await api.warehouseStock(warehouse.id)).map((stock) => ({
            ...stock,
            warehouseCode: warehouse.code,
            warehouseName: warehouse.name,
          }))));
        if (active) setInventory(rows.flat());
      } catch (reason) {
        if (active) setError(reason instanceof Error ? reason.message : "Could not load inventory");
      } finally {
        if (active) setLoading(false);
      }
    }
    void load();
    return () => { active = false; };
  }, []);

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    if (!needle) return inventory;
    return inventory.filter((row) => `${row.sku} ${row.productName} ${row.warehouseCode} ${row.warehouseName}`.toLowerCase().includes(needle));
  }, [inventory, query]);

  return (
    <>
      <PageHeading title="Inventory" description="Review stock levels across all warehouses." />
      <div className="mb-4 flex max-w-sm items-center gap-2 rounded-lg border border-slate-200 bg-white px-3"><Search className="h-4 w-4 text-slate-400" /><input className="w-full py-2.5 text-sm outline-none placeholder:text-slate-400" placeholder="Search SKU, product, or warehouse…" value={query} onChange={(event) => setQuery(event.target.value)} /></div>
      <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
        {loading ? <LoadingState /> : error ? <div className="p-5"><ErrorState message={error} /></div> : filtered.length === 0 ? <EmptyState title="No inventory found" detail={query ? "Try another search." : "No stock has been recorded yet."} /> : (
          <div className="overflow-x-auto"><table className="w-full min-w-[820px] text-left text-sm"><thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500"><tr><th className="px-5 py-3">Warehouse</th><th className="px-5 py-3">Product</th><th className="px-5 py-3 text-right">On hand</th><th className="px-5 py-3 text-right">Reserved</th><th className="px-5 py-3 text-right">Available</th><th className="px-5 py-3 text-right">Updated</th></tr></thead><tbody className="divide-y divide-slate-100">{filtered.map((row) => <tr key={`${row.warehouseId}-${row.productId}`}><td className="px-5 py-4"><p className="font-medium text-slate-800">{row.warehouseName}</p><p className="text-xs text-slate-500">{row.warehouseCode}</p></td><td className="px-5 py-4"><p className="font-medium text-slate-800">{row.productName}</p><p className="text-xs text-slate-500">{row.sku}</p></td><td className="px-5 py-4 text-right">{row.quantity} {row.unit}</td><td className="px-5 py-4 text-right">{row.reserved}</td><td className="px-5 py-4 text-right font-semibold">{row.available}</td><td className="px-5 py-4 text-right text-xs text-slate-500">{formatDate(row.updatedAt)}</td></tr>)}</tbody></table></div>
        )}
      </section>
    </>
  );
}
