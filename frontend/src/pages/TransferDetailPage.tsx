import { useCallback, useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ArrowLeft, ArrowLeftRight, Check, Clock3, PackageCheck, Send, XCircle } from "lucide-react";
import { api, type TransferAction, type TransferDetail } from "../api";
import { EmptyState, ErrorState, formatDate, LoadingState, PageHeading, StatusBadge } from "../components/Shared";
import { useToast } from "../components/Toast";

const actionLabels: Record<TransferAction, string> = {
  APPROVE: "Approve",
  REJECT: "Reject",
  DISPATCH: "Dispatch",
  COMPLETE: "Complete",
  CANCEL: "Cancel",
};

const actionIcons: Record<TransferAction, typeof Check> = {
  APPROVE: Check,
  REJECT: XCircle,
  DISPATCH: Send,
  COMPLETE: PackageCheck,
  CANCEL: XCircle,
};

export default function TransferDetailPage() {
  const { id = "" } = useParams();
  const toast = useToast();
  const [transfer, setTransfer] = useState<TransferDetail | null>(null);
  const [comment, setComment] = useState("");
  const [loading, setLoading] = useState(true);
  const [savingAction, setSavingAction] = useState<TransferAction | null>(null);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try { setTransfer(await api.transfer(id)); }
    catch (reason) { setError(reason instanceof Error ? reason.message : "Could not load transfer"); }
    finally { setLoading(false); }
  }, [id]);

  useEffect(() => { void load(); }, [load]);

  async function act(action: TransferAction) {
    if (action === "REJECT" || action === "CANCEL") {
      if (!window.confirm(`${actionLabels[action]} this transfer?`)) return;
    }
    setSavingAction(action);
    try {
      const updated = await api.transitionTransfer(id, action, comment.trim());
      setTransfer(updated);
      setComment("");
      toast.success(`Transfer ${actionLabels[action].toLowerCase()}d`);
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : `Could not ${actionLabels[action].toLowerCase()} transfer`);
    } finally { setSavingAction(null); }
  }

  if (loading) return <LoadingState />;
  if (error || !transfer) return <ErrorState message={error || "Transfer not found"} retry={() => void load()} />;

  return (
    <>
      <Link to="/transfers" className="mb-5 inline-flex items-center gap-2 text-sm font-medium text-slate-500 hover:text-slate-800"><ArrowLeft className="h-4 w-4" /> Transfer history</Link>
      <PageHeading
        title={transfer.transferNumber}
        description={`Created ${formatDate(transfer.createdAt)}${transfer.requestedBy ? ` by ${transfer.requestedBy}` : ""}`}
        action={<StatusBadge status={transfer.status} />}
      />

      <div className="grid gap-6 xl:grid-cols-[minmax(0,1.5fr)_minmax(300px,0.8fr)]">
        <div className="space-y-6">
          <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card sm:p-6">
            <div className="flex items-center gap-3"><div className="rounded-xl bg-teal-50 p-3 text-teal-700"><ArrowLeftRight className="h-5 w-5" /></div><div><p className="text-xs font-semibold uppercase tracking-wide text-slate-400">Transfer route</p><p className="mt-1 text-lg font-semibold text-slate-900">{transfer.sourceWarehouse.name}<span className="mx-3 text-slate-300">→</span>{transfer.destinationWarehouse.name}</p></div></div>
            <div className="mt-5 grid grid-cols-2 gap-4 border-t border-slate-100 pt-4">
              <div><p className="text-xs text-slate-500">Source</p><p className="mt-1 font-semibold text-slate-800">{transfer.sourceWarehouse.code}</p></div>
              <div><p className="text-xs text-slate-500">Destination</p><p className="mt-1 font-semibold text-slate-800">{transfer.destinationWarehouse.code}</p></div>
              <div><p className="text-xs text-slate-500">Line items</p><p className="mt-1 font-semibold tabular-nums text-slate-800">{transfer.lineCount}</p></div>
              <div><p className="text-xs text-slate-500">Total units</p><p className="mt-1 font-semibold tabular-nums text-slate-800">{transfer.totalUnits}</p></div>
            </div>
            {transfer.notes && <p className="mt-4 rounded-lg bg-slate-50 p-3 text-sm text-slate-600">{transfer.notes}</p>}
          </section>

          <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
            <div className="border-b border-slate-100 px-5 py-4"><h2 className="font-semibold text-slate-900">Items</h2></div>
            <div className="overflow-x-auto"><table className="w-full min-w-[480px] text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500"><tr><th className="px-5 py-3">Product</th><th className="px-5 py-3 text-right">Quantity</th></tr></thead>
              <tbody className="divide-y divide-slate-100">{transfer.lines.map((line) => <tr key={line.id}><td className="px-5 py-4"><p className="font-medium text-slate-800">{line.productName}</p><p className="text-xs text-slate-500">{line.sku}</p></td><td className="px-5 py-4 text-right font-semibold tabular-nums text-slate-800">{line.quantity} {line.unit}</td></tr>)}</tbody>
            </table></div>
          </section>

          <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card sm:p-6">
            <div className="mb-5 flex items-center gap-2"><Clock3 className="h-4 w-4 text-slate-400" /><h2 className="font-semibold text-slate-900">Status timeline</h2></div>
            {transfer.history.length === 0 ? <EmptyState title="No status history" /> : <ol className="space-y-5">
              {transfer.history.map((entry, index) => <li key={entry.id} className="relative flex gap-3">
                {index < transfer.history.length - 1 && <span className="absolute left-[9px] top-6 h-[calc(100%+0.5rem)] w-px bg-slate-200" />}
                <span className="relative mt-1 h-[19px] w-[19px] shrink-0 rounded-full border-[5px] border-teal-100 bg-teal-600" />
                <div className="min-w-0 flex-1"><div className="flex flex-wrap items-center gap-2"><span className="text-sm font-semibold text-slate-800">{entry.toStatus.replace("_", " ")}</span>{entry.fromStatus && <span className="text-xs text-slate-400">from {entry.fromStatus.replace("_", " ")}</span>}<time className="ml-auto text-xs text-slate-400">{formatDate(entry.changedAt)}</time></div>{entry.comment && <p className="mt-1 text-sm text-slate-500">{entry.comment}</p>}</div>
              </li>)}
            </ol>}
          </section>

          <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
            <div className="border-b border-slate-100 px-5 py-4"><h2 className="font-semibold text-slate-900">Stock movements</h2><p className="mt-0.5 text-xs text-slate-500">Ledger entries created when the transfer is completed</p></div>
            {transfer.movements.length === 0 ? <EmptyState title="No movements yet" /> : <div className="divide-y divide-slate-100">{transfer.movements.map((movement) => <div key={movement.id} className="flex flex-wrap items-center gap-3 px-5 py-4">
              <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${movement.type === "TRANSFER_IN" ? "bg-emerald-50 text-emerald-700" : "bg-violet-50 text-violet-700"}`}>{movement.type.replace("_", " ")}</span>
              <span className="flex-1 text-sm text-slate-700">{movement.warehouseCode} · {movement.sku}</span>
              <span className="text-sm font-semibold tabular-nums text-slate-800">{movement.quantityBefore} <span className="text-slate-300">→</span> {movement.quantityAfter}</span>
              <time className="w-full text-right text-xs text-slate-400 sm:w-auto">{formatDate(movement.createdAt)}</time>
            </div>)}</div>}
          </section>
        </div>

        <aside className="space-y-5">
          {transfer.allowedActions.length > 0 ? <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
            <h2 className="font-semibold text-slate-900">Next action</h2>
            <p className="mt-1 text-sm text-slate-500">Available steps for this transfer.</p>
            <label className="mt-4 block text-xs font-semibold uppercase tracking-wide text-slate-500">Comment <span className="font-normal normal-case">(optional)</span><textarea className="field mt-2 min-h-20 resize-y" maxLength={250} value={comment} onChange={(event) => setComment(event.target.value)} placeholder="Add a note to the audit history" /></label>
            <div className="mt-4 grid gap-2">
              {transfer.allowedActions.map((action) => {
                const Icon = actionIcons[action];
                const destructive = action === "REJECT" || action === "CANCEL";
                return <button key={action} className={destructive ? "secondary-button border-rose-200 text-rose-700 hover:bg-rose-50" : "primary-button"} disabled={savingAction !== null} onClick={() => void act(action)}>
                  <Icon className="h-4 w-4" />{savingAction === action ? "Working…" : actionLabels[action]}
                </button>;
              })}
            </div>
          </section> : <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card"><h2 className="font-semibold text-slate-900">Transfer closed</h2><p className="mt-1 text-sm text-slate-500">This status does not allow further actions.</p></section>}
          <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
            <h2 className="font-semibold text-slate-900">Transfer details</h2>
            <dl className="mt-4 space-y-3 text-sm">
              <div className="flex justify-between gap-3"><dt className="text-slate-500">Requested by</dt><dd className="text-right font-medium text-slate-700">{transfer.requestedBy || "—"}</dd></div>
              <div className="flex justify-between gap-3"><dt className="text-slate-500">Created</dt><dd className="text-right text-slate-700">{formatDate(transfer.createdAt)}</dd></div>
              <div className="flex justify-between gap-3"><dt className="text-slate-500">Last updated</dt><dd className="text-right text-slate-700">{formatDate(transfer.updatedAt)}</dd></div>
              {transfer.completedAt && <div className="flex justify-between gap-3"><dt className="text-slate-500">Completed</dt><dd className="text-right text-slate-700">{formatDate(transfer.completedAt)}</dd></div>}
            </dl>
          </section>
        </aside>
      </div>
    </>
  );
}
