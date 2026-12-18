import { type FormEvent, useCallback, useEffect, useState } from "react";
import { Search, Plus, Boxes, Pencil } from "lucide-react";
import { api, type Product } from "../api";
import { EmptyState, ErrorState, LoadingState, PageHeading } from "../components/Shared";
import { useToast } from "../components/Toast";
import { useAuth } from "../auth/AuthContext";

export default function ProductsPage() {
  const toast = useToast();
  const { user } = useAuth();
  const canManageProducts = user?.role === "ADMIN";
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [query, setQuery] = useState("");
  const [showForm, setShowForm] = useState(false);
  const [saving, setSaving] = useState(false);
  const [editing, setEditing] = useState<Product | null>(null);
  const [form, setForm] = useState({ sku: "", name: "", unit: "pcs" });

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try { setProducts(await api.products(query || undefined)); }
    catch (reason) { setError(reason instanceof Error ? reason.message : "Could not load products"); }
    finally { setLoading(false); }
  }, [query]);

  useEffect(() => { void load(); }, [load]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    try {
      if (editing) {
        await api.updateProduct(editing.id, form);
        toast.success("Product updated");
      } else {
        await api.createProduct(form);
        toast.success("Product added to catalog");
      }
      setForm({ sku: "", name: "", unit: "pcs" });
      setEditing(null);
      setShowForm(false);
      await load();
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : "Could not create product");
    } finally { setSaving(false); }
  }

  function editProduct(product: Product) {
    setEditing(product);
    setForm({ sku: product.sku, name: product.name, unit: product.unit });
    setShowForm(true);
  }

  return (
    <>
      <PageHeading
        title="Products"
        description="A single catalog for every SKU tracked in your warehouses."
        action={canManageProducts ? <button className="primary-button" onClick={() => { setEditing(null); setForm({ sku: "", name: "", unit: "pcs" }); setShowForm((open) => !open); }}><Plus className="h-4 w-4" /> Add product</button> : undefined}
      />
      {canManageProducts && showForm && <form onSubmit={submit} className="mb-6 grid gap-3 rounded-2xl border border-teal-100 bg-teal-50/50 p-5 md:grid-cols-4">
        <input className="field" placeholder="SKU" value={form.sku} required minLength={2} maxLength={40} onChange={(event) => setForm({ ...form, sku: event.target.value.toUpperCase() })} />
        <input className="field" placeholder="Product name" value={form.name} required minLength={2} maxLength={150} onChange={(event) => setForm({ ...form, name: event.target.value })} />
        <input className="field" placeholder="Unit" value={form.unit} maxLength={20} onChange={(event) => setForm({ ...form, unit: event.target.value })} />
        <button className="primary-button" disabled={saving}>{saving ? "Saving…" : editing ? "Save changes" : "Create product"}</button>
        {editing && <button type="button" className="secondary-button md:col-span-4 md:justify-self-end" onClick={() => { setEditing(null); setShowForm(false); }}>Cancel edit</button>}
      </form>}
      <div className="mb-4 flex max-w-sm items-center gap-2 rounded-lg border border-slate-200 bg-white px-3">
        <Search className="h-4 w-4 text-slate-400" /><input className="w-full py-2.5 text-sm outline-none placeholder:text-slate-400" placeholder="Search SKU or product…" value={query} onChange={(event) => setQuery(event.target.value)} />
      </div>
      {loading ? <LoadingState /> : error ? <ErrorState message={error} retry={() => void load()} /> : products.length === 0 ? <div className="rounded-2xl border border-slate-200 bg-white"><EmptyState title="No products found" detail={query ? "Try a different search term." : "Add a product to get started."} /></div> : (
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
          <div className="overflow-x-auto">
            <table className="w-full min-w-[560px] text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500"><tr><th className="px-5 py-3">SKU</th><th className="px-5 py-3">Product</th><th className="px-5 py-3">Unit</th><th className="px-5 py-3 text-right">Actions</th></tr></thead>
              <tbody className="divide-y divide-slate-100">
                {products.map((product) => <tr key={product.id} className="hover:bg-slate-50/70">
                  <td className="px-5 py-4"><span className="inline-flex items-center gap-2 font-semibold text-slate-800"><Boxes className="h-4 w-4 text-teal-600" />{product.sku}</span></td>
                  <td className="px-5 py-4 text-slate-700">{product.name}</td>
                  <td className="px-5 py-4 text-slate-500">{product.unit}</td>
                  <td className="px-5 py-4 text-right">{canManageProducts && <button className="secondary-button px-2.5 py-1.5" onClick={() => editProduct(product)}><Pencil className="h-3.5 w-3.5" /> Edit</button>}</td>
                </tr>)}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </>
  );
}
