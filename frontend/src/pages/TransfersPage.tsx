import { type FormEvent, useCallback, useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ArrowDownUp, Download, Plus, Search } from "lucide-react";
import { api, type TransferStatus, type TransferSummary, type Warehouse } from "../api";
import { EmptyState, ErrorState, formatDate, LoadingState, PageHeading, StatusBadge } from "../components/Shared";
import { useToast } from "../components/Toast";

const statuses: TransferStatus[] = ["PENDING", "APPROVED", "IN_TRANSIT", "COMPLETED", "REJECTED", "CANCELLED"];

export default function TransfersPage() {
  const toast = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const [transfers, setTransfers] = useState<TransferSummary[]>([]);
  const [warehouses, setWarehouses] = useState<Warehouse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [query, setQuery] = useState(searchParams.get("q") ?? "");
  const [status, setStatus] = useState(searchParams.get("status") ?? "");
  const [sourceId, setSourceId] = useState("");
  const [destinationId, setDestinationId] = useState("");
  const [from, setFrom] = useState(searchParams.get("from") ?? "");
  const [to, setTo] = useState(searchParams.get("to") ?? "");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const result = await api.transfers({
        status: (status || undefined) as TransferStatus | undefined,
        sourceId: sourceId || undefined,
        destinationId: destinationId || undefined,
        q: query.trim() || undefined,
        from: from ? `${from}T00:00:00Z` : undefined,
        to: to ? `${to}T23:59:59.999Z` : undefined,
        page,
        size: 20,
      });
      setTransfers(result.content);
      setTotalPages(result.totalPages);
    } catch (reason) { setError(reason instanceof Error ? reason.message : "Could not load transfers"); }
    finally { setLoading(false); }
  }, [destinationId, from, page, query, sourceId, status, to]);

  useEffect(() => {
    void api.warehouses().then(setWarehouses).catch(() => setWarehouses([]));
  }, []);
  useEffect(() => { void load(); }, [load]);

  function applyFilters(event: FormEvent) {
    event.preventDefault();
    setPage(0);
    const next = new URLSearchParams();
    if (status) next.set("status", status);
    if (query.trim()) next.set("q", query.trim());
    if (from) next.set("from", from);
    if (to) next.set("to", to);
    setSearchParams(next);
  }

  async function exportCsv() {
    try {
      const blob = await api.downloadTransferExport({
        status: (status || undefined) as TransferStatus | undefined,
        sourceId: sourceId || undefined,
        destinationId: destinationId || undefined,
        q: query.trim() || undefined,
        from: from ? `${from}T00:00:00Z` : undefined,
        to: to ? `${to}T23:59:59.999Z` : undefined,
      });
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = "transfers.csv";
      link.click();
      URL.revokeObjectURL(url);
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : "Could not export transfers");
    }
  }

  return (
    <>
      <PageHeading
        title="Transfers"
        description="Track stock as it moves between warehouses."
        action={<div className="flex flex-wrap gap-2"><button type="button" className="secondary-button" onClick={() => void exportCsv()}><Download className="h-4 w-4" /> Export CSV</button><Link className="primary-button" to="/transfers/new"><Plus className="h-4 w-4" /> New transfer</Link></div>}
      />
      <form onSubmit={applyFilters} className="mb-5 grid gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-card sm:grid-cols-2 xl:grid-cols-[1.4fr_1fr_1fr_1fr_1fr_1fr_auto]">
        <div className="flex items-center gap-2 rounded-lg border border-slate-200 px-3"><Search className="h-4 w-4 text-slate-400" /><input className="w-full py-2 text-sm outline-none placeholder:text-slate-400" placeholder="Search transfer code, notes…" value={query} onChange={(event) => setQuery(event.target.value)} /></div>
        <select className="field" value={status} onChange={(event) => setStatus(event.target.value)}><option value="">All statuses</option>{statuses.map((item) => <option key={item} value={item}>{item.replace("_", " ")}</option>)}</select>
        <select className="field" value={sourceId} onChange={(event) => setSourceId(event.target.value)}><option value="">Any source</option>{warehouses.map((item) => <option key={item.id} value={item.id}>{item.code}</option>)}</select>
        <select className="field" value={destinationId} onChange={(event) => setDestinationId(event.target.value)}><option value="">Any destination</option>{warehouses.map((item) => <option key={item.id} value={item.id}>{item.code}</option>)}</select>
        <input aria-label="From date" className="field" type="date" value={from} onChange={(event) => setFrom(event.target.value)} />
        <input aria-label="To date" className="field" type="date" value={to} onChange={(event) => setTo(event.target.value)} />
        <button className="secondary-button"><Search className="h-4 w-4" /> Filter</button>
      </form>

      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
        {loading ? <LoadingState /> : error ? <div className="p-5"><ErrorState message={error} retry={() => void load()} /></div> : transfers.length === 0 ? <EmptyState title="No transfers match your filters" detail="Try changing the status or search term." /> : (
          <div className="overflow-x-auto"><table className="w-full min-w-[780px] text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500"><tr><th className="px-5 py-3">Transfer</th><th className="px-5 py-3">Route</th><th className="px-5 py-3">Items / units</th><th className="px-5 py-3">Status</th><th className="px-5 py-3">Created</th><th className="px-5 py-3">Updated</th></tr></thead>
            <tbody className="divide-y divide-slate-100">{transfers.map((transfer) => <tr key={transfer.id} className="transition hover:bg-slate-50/70">
              <td className="px-5 py-4"><Link to={`/transfers/${transfer.id}`} className="font-semibold text-teal-700 hover:text-teal-800">{transfer.transferNumber}</Link></td>
              <td className="px-5 py-4"><span className="font-medium text-slate-700">{transfer.sourceWarehouse.code}</span><span className="mx-2 text-slate-300">→</span><span className="font-medium text-slate-700">{transfer.destinationWarehouse.code}</span></td>
              <td className="px-5 py-4 tabular-nums text-slate-600">{transfer.lineCount} lines <span className="text-slate-300">/</span> {transfer.totalUnits} units</td>
              <td className="px-5 py-4"><StatusBadge status={transfer.status} /></td>
              <td className="px-5 py-4 text-xs text-slate-500">{formatDate(transfer.createdAt)}</td>
              <td className="px-5 py-4 text-xs text-slate-500">{formatDate(transfer.updatedAt)}</td>
            </tr>)}</tbody>
          </table></div>
        )}
        {!loading && !error && transfers.length > 0 && <div className="flex items-center justify-between border-t border-slate-100 px-5 py-3 text-sm text-slate-500">
          <span>Page {page + 1} of {Math.max(totalPages, 1)}</span>
          <div className="flex gap-2"><button className="secondary-button px-3 py-1.5" disabled={page === 0} onClick={() => setPage((current) => current - 1)}><ArrowDownUp className="h-3.5 w-3.5 rotate-90" /> Previous</button><button className="secondary-button px-3 py-1.5" disabled={page + 1 >= totalPages} onClick={() => setPage((current) => current + 1)}>Next <ArrowDownUp className="h-3.5 w-3.5 -rotate-90" /></button></div>
        </div>}
      </div>
    </>
  );
}
