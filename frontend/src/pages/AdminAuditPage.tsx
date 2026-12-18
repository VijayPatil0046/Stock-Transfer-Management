import { useCallback, useEffect, useState } from "react";
import { api, type AuditEvent } from "../api";
import { ErrorState, formatDate, LoadingState, PageHeading } from "../components/Shared";

export default function AdminAuditPage() {
  const [events, setEvents] = useState<AuditEvent[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const result = await api.auditEvents(page);
      setEvents(result.content);
      setTotalPages(result.totalPages);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not load audit events");
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => { void load(); }, [load]);

  return (
    <>
      <PageHeading title="Audit log" description="User-attributed changes to warehouses, products, stock, transfers, and accounts." />
      <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
        {loading ? <LoadingState /> : error ? <div className="p-5"><ErrorState message={error} retry={() => void load()} /></div> : events.length === 0 ? <p className="p-6 text-sm text-slate-500">No audit events have been recorded.</p> : (
          <div className="divide-y divide-slate-100">
            {events.map((event) => <article key={event.id} className="grid gap-1 px-5 py-4 md:grid-cols-[180px_1fr_1fr]">
              <time className="text-xs text-slate-400">{formatDate(event.createdAt)}</time>
              <div><p className="text-sm font-semibold text-slate-800">{event.action.replace(/_/g, " ")}</p><p className="text-xs text-slate-500">{event.entityType}{event.entityId ? ` · ${event.entityId}` : ""}</p></div>
              <div className="text-sm text-slate-600"><p>{event.actorName ?? "System"}{event.actorEmail ? ` · ${event.actorEmail}` : ""}</p>{event.details && <p className="mt-1 break-words text-xs text-slate-500">{event.details}</p>}</div>
            </article>)}
          </div>
        )}
        {!loading && !error && events.length > 0 && <div className="flex items-center justify-between border-t border-slate-100 px-5 py-3 text-sm text-slate-500"><span>Page {page + 1} of {Math.max(totalPages, 1)}</span><div className="flex gap-2"><button className="secondary-button px-3 py-1.5" disabled={page === 0} onClick={() => setPage((value) => value - 1)}>Previous</button><button className="secondary-button px-3 py-1.5" disabled={page + 1 >= totalPages} onClick={() => setPage((value) => value + 1)}>Next</button></div></div>}
      </section>
    </>
  );
}
