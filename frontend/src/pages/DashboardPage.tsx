import { useCallback, useEffect, useState } from "react";
import { ArrowDownLeft, ArrowLeftRight, ArrowUpRight, Boxes, CircleAlert, Warehouse as WarehouseIcon } from "lucide-react";
import { Link } from "react-router-dom";
import { api, type Dashboard, type WarehouseDashboard } from "../api";
import { EmptyState, ErrorState, formatDate, LoadingState, PageHeading, StatusBadge } from "../components/Shared";
import { useAuth } from "../auth/AuthContext";

const statusNames = ["PENDING", "APPROVED", "IN_TRANSIT"] as const;

export default function DashboardPage() {
  const { user } = useAuth();
  return user?.role === "WAREHOUSE_MANAGER" ? <WarehouseDashboardPage /> : <AdminDashboardPage />;
}

function AdminDashboardPage() {
  const [data, setData] = useState<Dashboard | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      setData(await api.dashboard());
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not load dashboard");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void load(); }, [load]);

  if (loading) return <LoadingState label="Loading your operations…" />;
  if (error || !data) return <ErrorState message={error || "Dashboard data is unavailable"} retry={() => void load()} />;

  const metrics = [
    { label: "Active warehouses", value: data.activeWarehouses, total: `${data.totalWarehouses} total`, icon: WarehouseIcon, tone: "text-teal-700 bg-teal-50" },
    { label: "Product catalog", value: data.totalProducts, total: "Tracked SKUs", icon: Boxes, tone: "text-sky-700 bg-sky-50" },
    { label: "Units on hand", value: data.totalUnitsOnHand.toLocaleString(), total: `${data.totalUnitsReserved.toLocaleString()} reserved`, icon: ArrowLeftRight, tone: "text-violet-700 bg-violet-50" },
    { label: "Units available", value: data.totalUnitsAvailable.toLocaleString(), total: "On hand minus reserved", icon: Boxes, tone: "text-emerald-700 bg-emerald-50" },
  ];

  return (
    <>
      <PageHeading title="Good morning, team" description="Here is the current picture across your warehouse network." />
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {metrics.map(({ label, value, total, icon: Icon, tone }) => (
          <div key={label} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
            <div className="flex items-start justify-between"><div><p className="text-sm font-medium text-slate-500">{label}</p><p className="mt-3 text-3xl font-bold tracking-tight tabular-nums text-slate-900">{value}</p></div><div className={`rounded-xl p-3 ${tone}`}><Icon className="h-5 w-5" /></div></div>
            <p className="mt-3 text-xs text-slate-500">{total}</p>
          </div>
        ))}
      </div>

      <section className="mt-7 grid gap-6 xl:grid-cols-[1.4fr_1fr]">
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
          <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
            <div><h2 className="font-semibold text-slate-900">Recent transfers</h2><p className="mt-0.5 text-xs text-slate-500">Latest stock movements in your network</p></div>
            <Link className="text-sm font-semibold text-teal-700 hover:text-teal-800" to="/transfers">View all</Link>
          </div>
          {data.recentTransfers.length === 0 ? <EmptyState title="No transfers yet" detail="Start by creating your first stock transfer." /> : (
            <div className="divide-y divide-slate-100">
              {data.recentTransfers.map((transfer) => (
                <Link key={transfer.id} to={`/transfers/${transfer.id}`} className="flex flex-wrap items-center justify-between gap-3 px-5 py-4 transition hover:bg-slate-50">
                  <div className="min-w-[180px] flex-1">
                    <p className="text-sm font-semibold text-slate-800">{transfer.transferNumber}</p>
                    <p className="mt-1 text-xs text-slate-500">{transfer.sourceWarehouse.code} <span className="mx-1 text-slate-300">→</span> {transfer.destinationWarehouse.code} · {transfer.totalUnits} units</p>
                  </div>
                  <div className="flex items-center gap-3"><StatusBadge status={transfer.status} /><span className="hidden text-xs text-slate-400 sm:inline">{formatDate(transfer.createdAt)}</span></div>
                </Link>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white shadow-card">
          <div className="border-b border-slate-100 px-5 py-4"><h2 className="font-semibold text-slate-900">Open transfers</h2><p className="mt-0.5 text-xs text-slate-500">Work currently in progress</p></div>
          <div className="divide-y divide-slate-100">
            {statusNames.map((status) => {
              const count = data.transferCountsByStatus[status] ?? 0;
              const Icon = status === "PENDING" ? CircleAlert : status === "APPROVED" ? ArrowUpRight : ArrowDownLeft;
              return <Link key={status} to={`/transfers?status=${status}`} className="flex items-center gap-3 px-5 py-4 hover:bg-slate-50">
                <div className="rounded-lg bg-slate-50 p-2 text-slate-500"><Icon className="h-4 w-4" /></div>
                <span className="flex-1 text-sm font-medium text-slate-700">{status.replace("_", " ")}</span>
                <span className="font-semibold tabular-nums text-slate-900">{count}</span>
              </Link>;
            })}
          </div>
        </div>
      </section>

      <section className="mt-6 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
        <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
          <div><h2 className="font-semibold text-slate-900">Low available stock</h2><p className="mt-0.5 text-xs text-slate-500">Products at or below {data.lowStockThreshold} available units</p></div>
          <Link className="text-sm font-semibold text-teal-700 hover:text-teal-800" to="/warehouses">View warehouses</Link>
        </div>
        {data.lowStockItems.length === 0 ? <EmptyState title="Stock levels look healthy" detail="No items are below the current threshold." /> : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[600px] text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500"><tr><th className="px-5 py-3">Product</th><th className="px-5 py-3">Warehouse</th><th className="px-5 py-3 text-right">On hand</th><th className="px-5 py-3 text-right">Reserved</th><th className="px-5 py-3 text-right">Available</th></tr></thead>
              <tbody className="divide-y divide-slate-100">
                {data.lowStockItems.slice(0, 8).map((item) => <tr key={`${item.warehouseId}-${item.productId}`}>
                  <td className="px-5 py-3"><p className="font-medium text-slate-800">{item.productName}</p><p className="text-xs text-slate-500">{item.sku}</p></td>
                  <td className="px-5 py-3 text-slate-600">{item.warehouseCode}</td>
                  <td className="px-5 py-3 text-right tabular-nums text-slate-600">{item.quantity}</td>
                  <td className="px-5 py-3 text-right tabular-nums text-slate-600">{item.reserved}</td>
                  <td className="px-5 py-3 text-right font-semibold tabular-nums text-amber-700">{item.available} {item.unit}</td>
                </tr>)}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </>
  );
}

function WarehouseDashboardPage() {
  const [data, setData] = useState<WarehouseDashboard | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      setData(await api.warehouseDashboard());
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not load warehouse dashboard");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void load(); }, [load]);

  if (loading) return <LoadingState label="Loading your warehouse…" />;
  if (error || !data) return <ErrorState message={error || "Warehouse dashboard is unavailable"} retry={() => void load()} />;

  const metrics = [
    { label: "Products stocked", value: data.totalProducts.toLocaleString() },
    { label: "Units on hand", value: data.totalUnitsOnHand.toLocaleString() },
    { label: "Units reserved", value: data.totalUnitsReserved.toLocaleString() },
    { label: "Units available", value: data.totalUnitsAvailable.toLocaleString() },
    { label: "Incoming actions", value: data.incomingTransfers.filter((transfer) => transfer.status === "PENDING" || transfer.status === "IN_TRANSIT").length.toLocaleString() },
    { label: "Outgoing dispatches", value: data.outgoingTransfers.filter((transfer) => transfer.status === "APPROVED").length.toLocaleString() },
  ];

  return (
    <>
      <PageHeading title={data.warehouse.name} description={`${data.warehouse.code}${data.warehouse.address ? ` · ${data.warehouse.address}` : ""} · Your assigned warehouse`} />
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {metrics.map((metric) => <article key={metric.label} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card"><p className="text-sm font-medium text-slate-500">{metric.label}</p><p className="mt-3 text-3xl font-bold tabular-nums text-slate-900">{metric.value}</p></article>)}
      </div>
      <section className="mt-6 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
        <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4"><div><h2 className="font-semibold text-slate-900">Low available stock</h2><p className="mt-0.5 text-xs text-slate-500">At or below {data.lowStockThreshold} available units</p></div><Link className="text-sm font-semibold text-teal-700" to="/my-warehouse">View inventory</Link></div>
        {data.lowStockItems.length === 0 ? <EmptyState title="Stock levels look healthy" /> : <div className="overflow-x-auto"><table className="w-full min-w-[560px] text-left text-sm"><thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500"><tr><th className="px-5 py-3">Product</th><th className="px-5 py-3 text-right">On hand</th><th className="px-5 py-3 text-right">Reserved</th><th className="px-5 py-3 text-right">Available</th></tr></thead><tbody className="divide-y divide-slate-100">{data.lowStockItems.map((item) => <tr key={item.productId}><td className="px-5 py-3"><p className="font-medium text-slate-800">{item.productName}</p><p className="text-xs text-slate-500">{item.sku}</p></td><td className="px-5 py-3 text-right">{item.quantity}</td><td className="px-5 py-3 text-right">{item.reserved}</td><td className="px-5 py-3 text-right font-semibold text-amber-700">{item.available} {item.unit}</td></tr>)}</tbody></table></div>}
      </section>
      <div className="mt-6 grid gap-6 xl:grid-cols-2">
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card"><div className="border-b border-slate-100 px-5 py-4"><h2 className="font-semibold text-slate-900">Incoming transfers</h2><p className="mt-0.5 text-xs text-slate-500">Review requests and confirm received stock</p></div>{data.incomingTransfers.length === 0 ? <EmptyState title="No incoming transfers" /> : <div className="divide-y divide-slate-100">{data.incomingTransfers.map((transfer) => <Link key={transfer.id} to={`/transfers/${transfer.id}`} className="flex items-center justify-between gap-3 px-5 py-4 hover:bg-slate-50"><div><p className="font-semibold text-slate-800">{transfer.transferNumber}</p><p className="text-xs text-slate-500">{transfer.sourceWarehouse.code} · {transfer.totalUnits} units</p></div><StatusBadge status={transfer.status} /></Link>)}</div>}</section>
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card"><div className="border-b border-slate-100 px-5 py-4"><h2 className="font-semibold text-slate-900">Outgoing transfers</h2><p className="mt-0.5 text-xs text-slate-500">Track requests from this warehouse</p></div>{data.outgoingTransfers.length === 0 ? <EmptyState title="No outgoing transfers" /> : <div className="divide-y divide-slate-100">{data.outgoingTransfers.map((transfer) => <Link key={transfer.id} to={`/transfers/${transfer.id}`} className="flex items-center justify-between gap-3 px-5 py-4 hover:bg-slate-50"><div><p className="font-semibold text-slate-800">{transfer.transferNumber}</p><p className="text-xs text-slate-500">To {transfer.destinationWarehouse.code} · {transfer.totalUnits} units</p></div><StatusBadge status={transfer.status} /></Link>)}</div>}</section>
      </div>
      <section className="mt-6 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card"><div className="border-b border-slate-100 px-5 py-4"><h2 className="font-semibold text-slate-900">Recent stock movements</h2></div>{data.recentMovements.length === 0 ? <EmptyState title="No movements recorded" /> : <div className="divide-y divide-slate-100">{data.recentMovements.map((movement) => <div key={movement.id} className="flex flex-wrap items-center gap-3 px-5 py-4"><span className="flex-1 text-sm font-medium text-slate-800">{movement.sku} · {movement.productName}</span><span className="text-xs text-slate-500">{movement.type.replace("_", " ")}</span><span className="text-sm font-semibold">{movement.quantityChange > 0 ? "+" : ""}{movement.quantityChange}</span><time className="w-full text-right text-xs text-slate-400 sm:w-auto">{formatDate(movement.createdAt)}</time></div>)}</div>}</section>
    </>
  );
}
