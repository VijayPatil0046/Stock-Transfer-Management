import { type FormEvent, useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ArrowUpRight, Plus, Search, Warehouse as WarehouseIcon } from "lucide-react";
import { api, type Warehouse } from "../api";
import { EmptyState, ErrorState, LoadingState, PageHeading } from "../components/Shared";
import { useToast } from "../components/Toast";

export default function WarehousesPage() {
  const toast = useToast();
  const [warehouses, setWarehouses] = useState<Warehouse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [query, setQuery] = useState("");
  const [showForm, setShowForm] = useState(false);
  const [saving, setSaving] = useState(false);
  const [editing, setEditing] = useState<Warehouse | null>(null);
  const [form, setForm] = useState({ code: "", name: "", address: "" });

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try { setWarehouses(await api.warehouses()); }
    catch (reason) { setError(reason instanceof Error ? reason.message : "Could not load warehouses"); }
    finally { setLoading(false); }
  }, []);

  useEffect(() => { void load(); }, [load]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    try {
      if (editing) {
        await api.updateWarehouse(editing.id, form);
        toast.success("Warehouse updated");
      } else {
        await api.createWarehouse(form);
        toast.success("Warehouse created");
      }
      setForm({ code: "", name: "", address: "" });
      setEditing(null);
      setShowForm(false);
      await load();
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : "Could not create warehouse");
    } finally { setSaving(false); }
  }

  async function toggleActive(warehouse: Warehouse) {
    try {
      await api.setWarehouseActive(warehouse.id, !warehouse.active);
      toast.success(warehouse.active ? "Warehouse deactivated" : "Warehouse activated");
      await load();
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : "Could not update warehouse"); }
  }

  const filtered = warehouses.filter((warehouse) =>
    `${warehouse.code} ${warehouse.name} ${warehouse.address ?? ""}`.toLowerCase().includes(query.toLowerCase()));
  function editWarehouse(warehouse: Warehouse) {
    setEditing(warehouse);
    setForm({ code: warehouse.code, name: warehouse.name, address: warehouse.address ?? "" });
    setShowForm(true);
  }

  return (
    <>
      <PageHeading
        title="Warehouses"
        description="Manage locations and keep an eye on stock across your network."
        action={<button className="primary-button" onClick={() => { setEditing(null); setForm({ code: "", name: "", address: "" }); setShowForm((open) => !open); }}><Plus className="h-4 w-4" /> Add warehouse</button>}
      />
      {showForm && <form onSubmit={submit} className="mb-6 grid gap-3 rounded-2xl border border-teal-100 bg-teal-50/50 p-5 md:grid-cols-4">
        <input className="field" placeholder="Code (e.g. BLR01)" value={form.code} required minLength={2} maxLength={10} onChange={(event) => setForm({ ...form, code: event.target.value.toUpperCase() })} />
        <input className="field" placeholder="Warehouse name" value={form.name} required minLength={2} maxLength={100} onChange={(event) => setForm({ ...form, name: event.target.value })} />
        <input className="field" placeholder="Address (optional)" value={form.address} maxLength={255} onChange={(event) => setForm({ ...form, address: event.target.value })} />
        <button className="primary-button" disabled={saving}>{saving ? "Saving…" : editing ? "Save changes" : "Create warehouse"}</button>
        {editing && <button type="button" className="secondary-button md:col-span-4 md:justify-self-end" onClick={() => { setEditing(null); setShowForm(false); }}>Cancel edit</button>}
      </form>}
      <div className="mb-4 flex max-w-sm items-center gap-2 rounded-lg border border-slate-200 bg-white px-3">
        <Search className="h-4 w-4 text-slate-400" /><input className="w-full py-2.5 text-sm outline-none placeholder:text-slate-400" placeholder="Search warehouses…" value={query} onChange={(event) => setQuery(event.target.value)} />
      </div>
      {loading ? <LoadingState /> : error ? <ErrorState message={error} retry={() => void load()} /> : filtered.length === 0 ? <div className="rounded-2xl border border-slate-200 bg-white"><EmptyState title="No warehouses found" detail={query ? "Try a different search term." : "Create a warehouse to get started."} /></div> : (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
          {filtered.map((warehouse) => <article key={warehouse.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
            <div className="flex items-start justify-between">
              <div className="flex items-center gap-3"><div className="rounded-xl bg-teal-50 p-3 text-teal-700"><WarehouseIcon className="h-5 w-5" /></div><div><h2 className="font-semibold text-slate-900">{warehouse.name}</h2><p className="text-sm font-medium text-slate-500">{warehouse.code}</p></div></div>
              <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${warehouse.active ? "bg-emerald-50 text-emerald-700" : "bg-slate-100 text-slate-500"}`}>{warehouse.active ? "Active" : "Inactive"}</span>
            </div>
            <p className="mt-4 min-h-5 text-sm text-slate-500">{warehouse.address || "No address added"}</p>
            <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4">
              <div className="flex items-center gap-4"><button className="text-sm font-medium text-slate-500 hover:text-slate-800" onClick={() => editWarehouse(warehouse)}>Edit</button><button className="text-sm font-medium text-slate-500 hover:text-slate-800" onClick={() => void toggleActive(warehouse)}>{warehouse.active ? "Deactivate" : "Activate"}</button></div>
              <Link to={`/warehouses/${warehouse.id}`} className="inline-flex items-center gap-1 text-sm font-semibold text-teal-700 hover:text-teal-800">View stock <ArrowUpRight className="h-4 w-4" /></Link>
            </div>
          </article>)}
        </div>
      )}
    </>
  );
}
