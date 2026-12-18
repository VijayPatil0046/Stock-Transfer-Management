import { type FormEvent, useCallback, useEffect, useState } from "react";
import { Plus, UserRoundCog } from "lucide-react";
import { api, type ManagerUser, type Warehouse } from "../api";
import { ErrorState, LoadingState, PageHeading } from "../components/Shared";
import { useToast } from "../components/Toast";

export default function AdminUsersPage() {
  const toast = useToast();
  const [managers, setManagers] = useState<ManagerUser[]>([]);
  const [warehouses, setWarehouses] = useState<Warehouse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState({ name: "", email: "", password: "", warehouseId: "" });

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [managerList, warehouseList] = await Promise.all([api.managers(), api.warehouses()]);
      setManagers(managerList);
      setWarehouses(warehouseList);
      setForm((current) => ({ ...current, warehouseId: current.warehouseId || warehouseList.find((w) => w.active)?.id || "" }));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not load user management data");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void load(); }, [load]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    try {
      await api.createManager({ ...form, name: form.name.trim(), email: form.email.trim() });
      toast.success("Warehouse manager created");
      setForm((current) => ({ ...current, name: "", email: "", password: "" }));
      await load();
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : "Could not create manager");
    } finally {
      setSaving(false);
    }
  }

  return (
    <>
      <PageHeading title="User management" description="Create warehouse manager accounts and assign each to one active warehouse." />
      <section className="mb-6 rounded-2xl border border-slate-200 bg-white p-5 shadow-card sm:p-6">
        <div className="mb-4 flex items-center gap-3"><div className="rounded-xl bg-teal-50 p-3 text-teal-700"><UserRoundCog className="h-5 w-5" /></div><div><h2 className="font-semibold text-slate-900">Add warehouse manager</h2><p className="text-sm text-slate-500">The initial password is entered here; share it with the manager through a secure channel.</p></div></div>
        <form onSubmit={submit} className="grid gap-3 md:grid-cols-2 xl:grid-cols-5">
          <input className="field" placeholder="Full name" required minLength={2} maxLength={100} value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} />
          <input className="field" type="email" placeholder="Email" required maxLength={254} value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} />
          <input className="field" type="password" placeholder="Initial password (12+ characters)" required minLength={12} maxLength={72} autoComplete="new-password" value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} />
          <select className="field" required value={form.warehouseId} onChange={(event) => setForm({ ...form, warehouseId: event.target.value })}>
            <option value="">Assign warehouse</option>
            {warehouses.filter((warehouse) => warehouse.active).map((warehouse) => <option key={warehouse.id} value={warehouse.id}>{warehouse.code} — {warehouse.name}</option>)}
          </select>
          <button className="primary-button justify-center" disabled={saving || !warehouses.some((warehouse) => warehouse.active)}><Plus className="h-4 w-4" />{saving ? "Creating…" : "Create manager"}</button>
        </form>
        <p className="mt-3 text-xs text-slate-500">Passwords are stored as BCrypt hashes and are never returned by the API.</p>
      </section>

      <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
        <div className="border-b border-slate-100 px-5 py-4"><h2 className="font-semibold text-slate-900">Warehouse managers</h2></div>
        {loading ? <LoadingState /> : error ? <div className="p-5"><ErrorState message={error} retry={() => void load()} /></div> : managers.length === 0 ? <p className="p-6 text-sm text-slate-500">No manager accounts yet.</p> : (
          <div className="divide-y divide-slate-100">
            {managers.map((manager) => <ManagerRow key={manager.id} manager={manager} warehouses={warehouses} refresh={load} />)}
          </div>
        )}
      </section>
    </>
  );
}

function ManagerRow({ manager, warehouses, refresh }: { manager: ManagerUser; warehouses: Warehouse[]; refresh: () => Promise<void> }) {
  const toast = useToast();
  const [name, setName] = useState(manager.name);
  const [email, setEmail] = useState(manager.email);
  const [warehouseId, setWarehouseId] = useState(manager.warehouseId ?? "");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    setName(manager.name);
    setEmail(manager.email);
    setWarehouseId(manager.warehouseId ?? "");
  }, [manager]);

  async function save() {
    setSaving(true);
    try {
      await api.updateManager(manager.id, { name: name.trim(), email: email.trim(), warehouseId });
      toast.success("Manager details updated");
      await refresh();
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : "Could not update manager");
    } finally {
      setSaving(false);
    }
  }

  async function toggleActive() {
    setSaving(true);
    try {
      await api.setManagerActive(manager.id, !manager.active);
      toast.success(manager.active ? "Manager deactivated" : "Manager activated");
      await refresh();
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : "Could not change manager status");
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="grid items-center gap-3 p-4 lg:grid-cols-[1fr_1.2fr_1.3fr_auto_auto]">
      <input className="field" aria-label={`${manager.name} name`} value={name} onChange={(event) => setName(event.target.value)} />
      <input className="field" type="email" aria-label={`${manager.name} email`} value={email} onChange={(event) => setEmail(event.target.value)} />
      <select className="field" aria-label={`${manager.name} warehouse`} value={warehouseId} onChange={(event) => setWarehouseId(event.target.value)}>
        {warehouses.map((warehouse) => <option key={warehouse.id} value={warehouse.id} disabled={!warehouse.active}>{warehouse.code} — {warehouse.name}{warehouse.active ? "" : " (inactive)"}</option>)}
      </select>
      <button className="secondary-button justify-center" disabled={saving || !warehouseId} onClick={() => void save()}>{saving ? "Saving…" : "Save"}</button>
      <button className={`secondary-button justify-center ${manager.active ? "text-rose-700" : "text-emerald-700"}`} disabled={saving} onClick={() => void toggleActive()}>{manager.active ? "Deactivate" : "Activate"}</button>
      <p className="text-xs text-slate-500 lg:col-span-5">{manager.active ? "Active" : "Inactive"} · Assigned warehouse: {manager.warehouseCode ?? "—"}</p>
    </div>
  );
}
